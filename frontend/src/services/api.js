// =====================================================================
// Comunicação com o back-end (Spring Boot)
// Todas as chamadas passam pela função "requisicao", que coloca o token
// do login (JWT) no cabeçalho Authorization.
// =====================================================================

import { corpoDaExclusao } from '../utils/perfil'
import { CHAVE_SESSAO, recusaDaSessao, SessaoVencida } from '../utils/sessao'

// A regra da sessão fica em utils/sessao (pura, com teste); as telas importam daqui
export { CHAVE_SESSAO, ehEquipe, ehSessaoVencida, enderecoDeEntrada, SessaoVencida } from '../utils/sessao'

const URL_BASE = '/api'
export const PREFIXO_CONTRATO = 'alugacar.contrato.'

// ===================== SESSÃO =====================
// Guardamos { token, nome, perfil, slug } no navegador.
// perfil: CLIENTE | DONO | ATENDENTE

export function sessaoSalva() {
  try {
    const texto = localStorage.getItem(CHAVE_SESSAO)
    return texto ? JSON.parse(texto) : null
  } catch {
    return null
  }
}

function salvarSessao(resposta) {
  const sessao = {
    token: resposta.token,
    nome: resposta.nome,
    perfil: resposta.perfil,
    slug: resposta.slug,
  }
  localStorage.setItem(CHAVE_SESSAO, JSON.stringify(sessao))
  return sessao
}

export function sair() {
  localStorage.removeItem(CHAVE_SESSAO)
  limparContratosLembrados()
}

// Os dados do contrato lembrados neste aparelho (endereço, CNH, RG) somem quando a pessoa sai
export function limparContratosLembrados() {
  try {
    Object.keys(localStorage)
      .filter((chave) => chave.startsWith(PREFIXO_CONTRATO))
      .forEach((chave) => localStorage.removeItem(chave))
  } catch {
    // sem acesso ao armazenamento: nada para limpar
  }
}

// ===================== BASE =====================

function montarQuery(filtros) {
  const parametros = new URLSearchParams()
  Object.entries(filtros || {}).forEach(([chave, valor]) => {
    if (valor !== undefined && valor !== null && valor !== '') {
      parametros.set(chave, valor)
    }
  })
  const texto = parametros.toString()
  return texto ? '?' + texto : ''
}

export async function lerResposta(resposta) {
  // 204 = deu certo, mas não tem conteúdo (ex.: depois de excluir)
  if (resposta.status === 204) {
    return null
  }

  const dados = await resposta.json().catch(() => null)

  if (!resposta.ok) {
    const mensagem = dados && dados.mensagem ? dados.mensagem : 'Erro ' + resposta.status
    const erro = new Error(mensagem)
    erro.status = resposta.status // a vitrine usa o 404 para "locadora não encontrada"
    throw erro
  }

  return dados
}

// Monta os headers (com o token), faz o fetch e trata a sessão vencida. Devolve a Response; quando a sessão
// venceu (ou é de outro perfil, veja recusaDaSessao) leva a pessoa para a tela de entrada, com "?volta=" para
// voltar a esta mesma tela, e lança SessaoVencida (as telas não mostram esse erro).
// O redirecionamento é por window.location (recarrega a página): chamar() fica fora do React, e a página nova
// começa do zero, sem dados nem estado da sessão anterior.
// corpo: objeto (vai como JSON) ou FormData (envio de arquivo; o navegador define o Content-Type)
async function chamar(caminho, metodo, corpo) {
  const ehArquivo = corpo instanceof FormData
  const headers = ehArquivo ? {} : { 'Content-Type': 'application/json' }

  const sessao = sessaoSalva()
  if (sessao && sessao.token) {
    headers.Authorization = 'Bearer ' + sessao.token
  }

  let resposta
  try {
    resposta = await fetch(URL_BASE + caminho, {
      method: metodo,
      headers: headers,
      body: ehArquivo ? corpo : corpo ? JSON.stringify(corpo) : undefined,
    })
  } catch {
    throw new Error('Não foi possível falar com o servidor. Tente de novo em instantes.')
  }

  if (resposta.status === 401 || resposta.status === 403) {
    const atual = window.location.pathname + window.location.search
    const recusa = recusaDaSessao(caminho, resposta.status, sessao, atual)
    if (recusa) {
      if (recusa.sair) sair()
      if (recusa.destino !== atual) window.location.assign(recusa.destino)
      throw new SessaoVencida(recusa.destino)
    }
  }

  return resposta
}

async function requisicao(caminho, metodo = 'GET', corpo = null) {
  return lerResposta(await chamar(caminho, metodo, corpo))
}

// Igual a "requisicao", mas devolve o arquivo (Blob) quando dá certo; o erro continua sendo { mensagem }.
async function requisicaoArquivo(caminho, metodo = 'GET', corpo = null) {
  const resposta = await chamar(caminho, metodo, corpo)
  if (!resposta.ok) {
    const dados = await resposta.json().catch(() => null)
    const erro = new Error(dados && dados.mensagem ? dados.mensagem : 'Erro ' + resposta.status)
    erro.status = resposta.status
    throw erro
  }
  return resposta.blob()
}

// ===================== ENTRAR E CADASTRAR =====================

export async function entrarCliente(slug, cpf, senha) {
  const resposta = await requisicaoSemSessao('/l/' + slug + '/login', 'POST', { cpf, senha })
  return salvarSessao(resposta)
}

export async function entrarEquipe(email, senha) {
  const resposta = await requisicaoSemSessao('/equipe/login', 'POST', { email: email.trim(), senha })
  return salvarSessao(resposta)
}

export async function cadastrarCliente(slug, dados) {
  const resposta = await requisicaoSemSessao('/l/' + slug + '/clientes', 'POST', dados)
  return salvarSessao(resposta)
}

// Chamadas de entrada não levam token (e erro 401 aqui é "dados errados", não sessão vencida)
async function requisicaoSemSessao(caminho, metodo, corpo) {
  let resposta
  try {
    resposta = await fetch(URL_BASE + caminho, {
      method: metodo,
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(corpo),
    })
  } catch {
    throw new Error('Não foi possível falar com o servidor. Tente de novo em instantes.')
  }
  return lerResposta(resposta)
}

// ===================== VITRINE (pública) =====================

export function buscarLocadora(slug) {
  return requisicaoPublica('/l/' + slug)
}

// filtros: { categoria, retirada, devolucao, busca } (datas no formato 2026-12-12T09:00)
export function listarAutomoveisVitrine(slug, filtros) {
  return requisicaoPublica('/l/' + slug + '/automoveis' + montarQuery(filtros))
}

// Resumo da vitrine: contagens e menor diária por categoria, mais os carros mais alugados
export function resumoVitrine(slug, retirada, devolucao) {
  return requisicaoPublica('/l/' + slug + '/resumo' + montarQuery({ retirada, devolucao }))
}

// Detalhe do carro com fotos, caução e itens incluídos (datas opcionais, para o total)
export function detalheAutomovel(slug, id, retirada, devolucao) {
  return requisicaoPublica('/l/' + slug + '/automoveis/' + id + montarQuery({ retirada, devolucao }))
}

async function requisicaoPublica(caminho) {
  let resposta
  try {
    resposta = await fetch(URL_BASE + caminho)
  } catch {
    throw new Error('Não foi possível falar com o servidor. Tente de novo em instantes.')
  }
  return lerResposta(resposta)
}

// ===================== CLIENTE: PERFIL =====================

export function buscarPerfil() {
  return requisicao('/cliente/perfil')
}

// Trocar a senha derruba os tokens antigos: a resposta traz um token novo, que passa a ser o da sessão
export async function atualizarPerfil(dados) {
  const perfil = await requisicao('/cliente/perfil', 'PUT', dados)
  const sessao = sessaoSalva()
  if (perfil && perfil.token && sessao) {
    salvarSessao({ ...sessao, token: perfil.token })
  }
  return perfil
}

export function excluirConta(senhaAtual) {
  return requisicao('/cliente/perfil', 'DELETE', corpoDaExclusao(senhaAtual))
}

// ===================== CLIENTE: PEDIDOS =====================

export function meusPedidos() {
  return requisicao('/cliente/pedidos')
}

export function criarPedido(dados) {
  return requisicao('/cliente/pedidos', 'POST', dados)
}

export function modificarMeuPedido(id, dados) {
  return requisicao('/cliente/pedidos/' + id, 'PUT', dados)
}

export function cancelarPedido(id) {
  return requisicao('/cliente/pedidos/' + id + '/cancelar', 'PATCH')
}

// ===================== CONTRATO DO CLIENTE =====================

// dados: { endereco, cnh, rg }; devolve o PDF preenchido
export function gerarContrato(pedidoId, dados) {
  return requisicaoArquivo('/cliente/pedidos/' + pedidoId + '/contrato', 'POST', dados)
}

export function enviarContratoAssinado(pedidoId, arquivo) {
  const formulario = new FormData()
  formulario.append('arquivo', arquivo)
  return requisicao('/cliente/pedidos/' + pedidoId + '/contrato/assinado', 'POST', formulario)
}

export function baixarMeuContrato(pedidoId) {
  return requisicaoArquivo('/cliente/pedidos/' + pedidoId + '/contrato')
}

// versao: 'cliente' (o PDF que a locadora assina) ou 'final' (assinado pelas duas partes)
export function baixarContratoEquipe(pedidoId, versao) {
  return requisicaoArquivo('/locadora/pedidos/' + pedidoId + '/contrato' + montarQuery({ versao }))
}

export function enviarContratoLocadora(pedidoId, arquivo) {
  const formulario = new FormData()
  formulario.append('arquivo', arquivo)
  return requisicao('/locadora/pedidos/' + pedidoId + '/contrato/assinado', 'POST', formulario)
}

export function marcarContratoBalcao(pedidoId) {
  return requisicao('/locadora/pedidos/' + pedidoId + '/contrato/balcao', 'PATCH')
}

// Busca de contratos assinados: { content, page }, 20 por página
export function buscarContratos(busca, page = 0) {
  return requisicao('/locadora/contratos' + montarQuery({ busca, page }))
}

// O texto do contrato padrão do site: { texto }
export function contratoPadrao() {
  return requisicao('/locadora/configuracoes/contrato/padrao')
}

// ===================== EQUIPE: PEDIDOS E CLIENTES =====================

// filtro: { status, dia, numero, busca, pagina }, todos opcionais.
// status: texto separado por vírgula (ex.: "EM_ANALISE,APROVADO") ou vazio para todos.
// dia: "retirada" ou "devolucao" (só os de hoje); quando vem, vale no lugar do status.
// numero: só o pedido com esse número (a agenda abre a tela assim); vale sozinho.
// busca: nome do cliente (contém) ou CPF (começa com); combina com o status ou o dia.
export function pedidosDaLocadora({ status, dia, numero, busca, pagina = 0 } = {}) {
  return requisicao('/locadora/pedidos' + montarQuery({ status, dia, numero, busca, page: pagina, size: 10 }))
}

// Painel do dia: { retiradasHoje, devolucoesHoje, esperandoResposta }
export function resumoDoDia() {
  return requisicao('/locadora/pedidos/resumo-do-dia')
}

export function avaliarPedido(id, dados) {
  return requisicao('/locadora/pedidos/' + id + '/avaliacao', 'PATCH', dados)
}

// dados: { km, combustivel }, os dois opcionais (nulos quando não informados)
export function marcarRetirada(id, dados) {
  return requisicao('/locadora/pedidos/' + id + '/retirada', 'PATCH', dados)
}

// dados: { devolucaoReal, km, combustivel }; km e combustível são opcionais. Num pedido já devolvido, só o dono
// pode mandar de novo (corrige os dados e recalcula os extras)
export function marcarDevolucao(id, dados) {
  return requisicao('/locadora/pedidos/' + id + '/devolucao', 'PATCH', dados)
}

// O mesmo cálculo da devolução, sem gravar: { kmRodado, kmExcedente, valorKmExtra, horasAtraso, valorAtraso,
// valorExtras, totalGeral }. Também serve para a correção do dono num pedido já devolvido.
export function previaDaDevolucao(id, dados) {
  return requisicao('/locadora/pedidos/' + id + '/devolucao/previa', 'POST', dados)
}

// Marca (pago = true) ou desfaz (false) o pagamento dos extras da devolução, separado do aluguel
export function marcarPagamentoDosExtras(id, pago) {
  return requisicao('/locadora/pedidos/' + id + '/pagamento-extras', 'PATCH', { pago })
}

// Marca (pago = true) ou desfaz (false) o pagamento do pedido; o site só registra a situação
export function marcarPagamento(id, pago) {
  return requisicao('/locadora/pedidos/' + id + '/pagamento', 'PATCH', { pago })
}

export function cancelarPedidoAprovado(id) {
  return requisicao('/locadora/pedidos/' + id + '/cancelar', 'PATCH')
}

// situacao: AGUARDANDO | APROVADO | BLOQUEADO (vazio = todos). busca: nome (contém) ou, só com números,
// o começo do CPF ou do celular. O filtro é feito no servidor.
export function clientesDaLocadora(page = 0, situacao, busca) {
  return requisicao('/locadora/clientes' + montarQuery({ situacao, busca, page, size: 20 }))
}

// situacao: AGUARDANDO | APROVADO | BLOQUEADO
export function mudarSituacaoCliente(id, situacao) {
  return requisicao('/locadora/clientes/' + id + '/situacao', 'PATCH', { situacao })
}

// Gera a senha provisória do cliente (dono e atendente): { senha }. A senha só vem nesta resposta.
export function gerarSenhaProvisoria(clienteId) {
  return requisicao('/locadora/clientes/' + clienteId + '/senha-provisoria', 'POST')
}

// ===================== EQUIPE: PESSOAS (só o dono) =====================

// [{ id, nome, email, papel, ativo }]
export function membrosDaEquipe() {
  return requisicao('/locadora/equipe')
}

// dados: { nome, email, senha } (a senha inicial do atendente)
export function cadastrarAtendente(dados) {
  return requisicao('/locadora/equipe', 'POST', dados)
}

export function mudarAtivoDaEquipe(id, ativo) {
  return requisicao('/locadora/equipe/' + id + '/ativo', 'PATCH', { ativo })
}

// Gera a senha provisória de um atendente (só o dono): { senha }. A senha só vem nesta resposta.
export function gerarSenhaProvisoriaDoAtendente(id) {
  return requisicao('/locadora/equipe/' + id + '/senha-provisoria', 'POST')
}

// ===================== EQUIPE: RELATÓRIO DO MÊS (só o dono) =====================

// { faturamento, alugueis, ocupacao: [{ automovelId, carro, numeroFrota, diasAlugados, percentual }] }
export function relatorioDoMes(ano, mes) {
  return requisicao('/locadora/relatorio?ano=' + ano + '&mes=' + mes)
}

// ===================== EQUIPE: AGENDA DA FROTA (dono e atendente) =====================

// { inicio, dias, carros: [{ automovelId, carro, numeroFrota, placa, faixas: [...] }] }
export function agendaDaFrota(inicio, dias = 14) {
  return requisicao('/locadora/agenda' + montarQuery({ inicio, dias }))
}

// ===================== EQUIPE: PRIMEIROS PASSOS (só o dono) =====================

// { passos: [{ chave, feito }], feitos, total, oculto }
export function primeirosPassos() {
  return requisicao('/locadora/primeiros-passos')
}

// Esconde o cartão "Primeiros passos" (fica gravado na locadora)
export function esconderPrimeirosPassos() {
  return requisicao('/locadora/primeiros-passos/oculto', 'PUT')
}

// ===================== EQUIPE: MINHA CONTA (dono e atendente) =====================

// { nome, email, papel }
export function minhaConta() {
  return requisicao('/locadora/conta')
}

// dados: { senhaAtual, senhaNova }. A troca derruba os tokens antigos: a resposta traz o token novo,
// que passa a ser o da sessão (a pessoa continua logada neste aparelho; as outras sessões caem).
export async function trocarSenhaDaConta(dados) {
  const resposta = await requisicao('/locadora/conta/senha', 'PUT', dados)
  const sessao = sessaoSalva()
  if (resposta && resposta.token && sessao) {
    salvarSessao({ ...sessao, token: resposta.token })
  }
  return resposta
}

// ===================== EQUIPE: FROTA =====================

export function automoveisDaLocadora(page = 0) {
  return requisicao('/locadora/automoveis' + montarQuery({ page, size: 10 }))
}

// Um carro da locadora do token; id de outra locadora responde 404, como um id que não existe
export function automovelDaLocadora(id) {
  return requisicao('/locadora/automoveis/' + id)
}

export function criarAutomovel(dados) {
  return requisicao('/locadora/automoveis', 'POST', dados)
}

export function atualizarAutomovel(id, dados) {
  return requisicao('/locadora/automoveis/' + id, 'PUT', dados)
}

// Devolve o carro desativado (tinha pedidos) ou null (foi excluído de vez)
export function excluirAutomovel(id) {
  return requisicao('/locadora/automoveis/' + id, 'DELETE')
}

// Volta para a frota um carro que tinha sido desativado
export function reativarAutomovel(id) {
  return requisicao('/locadora/automoveis/' + id + '/reativar', 'POST')
}

// ===================== EQUIPE: FOTOS DOS CARROS =====================

function formularioDoArquivo(arquivo) {
  const formulario = new FormData()
  formulario.append('arquivo', arquivo)
  return formulario
}

export function enviarFoto(automovelId, arquivo) {
  return requisicao('/locadora/automoveis/' + automovelId + '/fotos', 'POST', formularioDoArquivo(arquivo))
}

// ids: os ids das fotos na ordem nova (a primeira vira a capa)
export function ordenarFotos(automovelId, ids) {
  return requisicao('/locadora/automoveis/' + automovelId + '/fotos/ordem', 'PUT', { ids })
}

// Bytes da foto do carro para as telas da equipe, com o token (Blob). Ao contrário da rota pública da vitrine,
// mostra também a foto de carro desativado.
export function fotoDoCarroDaEquipe(automovelId, fotoId) {
  return requisicaoArquivo('/locadora/automoveis/' + automovelId + '/fotos/' + fotoId)
}

export function apagarFoto(automovelId, fotoId) {
  return requisicao('/locadora/automoveis/' + automovelId + '/fotos/' + fotoId, 'DELETE')
}

// ===================== VISTORIA COM FOTOS =====================
// As fotos da vistoria não são públicas: os bytes vêm com o token, como Blob, e a tela mostra com
// URL.createObjectURL (revogado ao sair). A vistoria: { pedidoId, status, devolucaoReal, apagarDevolucaoAte,
// fotos: [{ id, momento, ordem, criadaEm }] }; momento: 'RETIRADA' | 'DEVOLUCAO'.

export function vistoriaDoPedido(pedidoId) {
  return requisicao('/locadora/pedidos/' + pedidoId + '/vistoria')
}

export function enviarFotoVistoria(pedidoId, momento, arquivo) {
  const formulario = formularioDoArquivo(arquivo)
  formulario.append('momento', momento)
  return requisicao('/locadora/pedidos/' + pedidoId + '/vistoria', 'POST', formulario)
}

export function fotoDaVistoria(pedidoId, fotoId) {
  return requisicaoArquivo('/locadora/pedidos/' + pedidoId + '/vistoria/' + fotoId)
}

export function apagarFotoVistoria(pedidoId, fotoId) {
  return requisicao('/locadora/pedidos/' + pedidoId + '/vistoria/' + fotoId, 'DELETE')
}

// O cliente só vê as do próprio pedido
export function minhaVistoria(pedidoId) {
  return requisicao('/cliente/pedidos/' + pedidoId + '/vistoria')
}

export function fotoDaMinhaVistoria(pedidoId, fotoId) {
  return requisicaoArquivo('/cliente/pedidos/' + pedidoId + '/vistoria/' + fotoId)
}

// ===================== BLOQUEIO POR DATAS =====================

// Bloqueios do carro que ainda não terminaram
export function bloqueiosDoCarro(automovelId) {
  return requisicao('/locadora/automoveis/' + automovelId + '/bloqueios')
}

// dados: { inicio, fim, motivo }
export function bloquearCarro(automovelId, dados) {
  return requisicao('/locadora/automoveis/' + automovelId + '/bloqueios', 'POST', dados)
}

export function tirarBloqueio(automovelId, bloqueioId) {
  return requisicao('/locadora/automoveis/' + automovelId + '/bloqueios/' + bloqueioId, 'DELETE')
}

// ===================== MANUTENÇÃO E MULTAS DO CARRO =====================

// { kmAtual, lembretes: [...] }; kmAtual nulo quando desconhecido
export function manutencaoDoCarro(automovelId) {
  return requisicao('/locadora/automoveis/' + automovelId + '/manutencao')
}

// dados: { tipo, descricao, dataLimite, kmLimite }
export function criarLembrete(automovelId, dados) {
  return requisicao('/locadora/automoveis/' + automovelId + '/manutencao', 'POST', dados)
}

export function concluirLembrete(automovelId, lembreteId) {
  return requisicao('/locadora/automoveis/' + automovelId + '/manutencao/' + lembreteId + '/concluir', 'PATCH')
}

export function apagarLembrete(automovelId, lembreteId) {
  return requisicao('/locadora/automoveis/' + automovelId + '/manutencao/' + lembreteId, 'DELETE')
}

export function multasDoCarro(automovelId) {
  return requisicao('/locadora/automoveis/' + automovelId + '/multas')
}

// dados: { dataInfracao, descricao, valor }
export function registrarMulta(automovelId, dados) {
  return requisicao('/locadora/automoveis/' + automovelId + '/multas', 'POST', dados)
}

export function mudarSituacaoMulta(automovelId, multaId, situacao) {
  return requisicao('/locadora/automoveis/' + automovelId + '/multas/' + multaId, 'PATCH', { situacao })
}

// ===================== EQUIPE: CONFIGURAÇÕES DA LOCADORA =====================

export function buscarConfiguracoes() {
  return requisicao('/locadora/configuracoes')
}

// dados: { cor (código, ex.: "AZUL"), modoAprovacao, regrasAluguel, ... }
export function salvarConfiguracoes(dados) {
  return requisicao('/locadora/configuracoes', 'PUT', dados)
}

// Cores que a locadora pode escolher: [{ codigo, nome, tema }]
export function coresDisponiveis() {
  return requisicao('/locadora/configuracoes/cores')
}

export function enviarLogo(arquivo) {
  return requisicao('/locadora/configuracoes/logo', 'PUT', formularioDoArquivo(arquivo))
}

export function apagarLogo() {
  return requisicao('/locadora/configuracoes/logo', 'DELETE')
}

// ===================== EQUIPE: ADICIONAIS DO PEDIDO (só o dono) =====================

// Todos os adicionais da locadora, ativos e inativos: [{ id, nome, valor, cobranca, ativo }]
export function adicionaisDaLocadora() {
  return requisicao('/locadora/adicionais')
}

// dados: { nome, valor, cobranca ('POR_DIA' | 'POR_ALUGUEL'), ativo }
export function criarAdicional(dados) {
  return requisicao('/locadora/adicionais', 'POST', dados)
}

export function alterarAdicional(id, dados) {
  return requisicao('/locadora/adicionais/' + id, 'PUT', dados)
}

// ===================== EQUIPE: CONSULTAS FIPE =====================

const FIPE = '/locadora/consultas/fipe'

export function fipeMarcas() {
  return requisicao(FIPE + '/marcas')
}

export function fipeModelos(marca) {
  return requisicao(FIPE + '/marcas/' + encodeURIComponent(marca) + '/modelos')
}

export function fipeAnos(marca, modelo) {
  return requisicao(FIPE + '/marcas/' + encodeURIComponent(marca) + '/modelos/' + encodeURIComponent(modelo) + '/anos')
}

export function fipeVeiculo(marca, modelo, ano) {
  return requisicao(
    FIPE + '/marcas/' + encodeURIComponent(marca) + '/modelos/' + encodeURIComponent(modelo) + '/anos/' + encodeURIComponent(ano),
  )
}
