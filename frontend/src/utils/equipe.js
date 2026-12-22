// Regras e textos da área da equipe (pedidos e clientes), sem React, para testar.
import { tituloDaAba } from './aba'
import { aprovaPorCliente } from './aprovacao'
import { DIA_EM_MS, lerData, rotuloData } from './datas'
import { formatarPreco } from './dinheiro'
import { linhasDoValor } from './pedido'

// celular: 'aba' (barra de abas embaixo) ou 'mais' (lista do botão "Mais"). Na barra lateral (900px ou mais)
// entram todos, nesta ordem.
const NAVEGACAO = [
  { rotulo: 'Pedidos', icone: 'prancheta', para: '/equipe/pedidos', celular: 'aba' },
  { rotulo: 'Agenda', icone: 'calendario', para: '/equipe/agenda', celular: 'aba' },
  { rotulo: 'Contratos', icone: 'documento', para: '/equipe/contratos', celular: 'mais' },
  { rotulo: 'Clientes', icone: 'usuario', para: '/equipe/clientes', celular: 'aba' },
  { rotulo: 'Frota', icone: 'chave', para: '/equipe/frota', celular: 'aba' },
  { rotulo: 'Equipe', icone: 'equipe', para: '/equipe/equipe', soDono: true, celular: 'mais' },
  { rotulo: 'Relatório', icone: 'dinheiro', para: '/equipe/relatorio', soDono: true, celular: 'mais' },
  { rotulo: 'Locadora', icone: 'loja', para: '/equipe/locadora', soDono: true, celular: 'mais' },
]

// A ordem das abas do celular (a mais usada no balcão primeiro); a quinta é o "Mais"
const ABAS_DO_CELULAR = ['/equipe/pedidos', '/equipe/agenda', '/equipe/frota', '/equipe/clientes']

// Itens da barra lateral: "Equipe", "Relatório" e "Locadora" só para o dono (Minha conta e Sair ficam no topo)
export function navegacaoDaEquipe(perfil) {
  return NAVEGACAO.filter((item) => !item.soDono || perfil === 'DONO')
}

// As quatro abas do celular, antes do "Mais"
export function abasDoCelular(perfil) {
  return ABAS_DO_CELULAR.map((para) => navegacaoDaEquipe(perfil).find((item) => item.para === para))
}

// A lista do "Mais" no celular: o resto da navegação, depois Minha conta e Sair (sair: true é um botão, não link)
export function itensDoMais(perfil) {
  return [
    ...navegacaoDaEquipe(perfil).filter((item) => item.celular === 'mais'),
    { rotulo: 'Minha conta', icone: 'usuario', para: '/equipe/conta' },
    { rotulo: 'Sair', icone: 'sair', sair: true },
  ]
}

// O "Mais" fica marcado quando a tela aberta é um dos itens dele (ex.: /equipe/contratos)
export function maisEstaAtivo(perfil, caminho) {
  return itensDoMais(perfil).some((item) => item.para && (caminho === item.para || caminho.startsWith(item.para + '/')))
}

// A caixa "Aprovar também o cliente" só aparece para cliente novo quando a locadora aprova por cliente
export function mostrarAprovarCliente(modoAprovacao, situacaoCliente) {
  return situacaoCliente === 'AGUARDANDO' && aprovaPorCliente(modoAprovacao)
}

// Corpo do AvaliacaoRequest. aprovarCliente só vale ao aprovar e com a caixa à mostra. documentosConferidos são os
// códigos marcados como recebidos; o servidor os confere ao aprovar (ao reprovar vai vazio).
export function corpoDaAvaliacao(aprovado, parecer, caixaVisivel, caixaMarcada, documentosMarcados = []) {
  return {
    aprovado,
    parecer: (parecer || '').trim(),
    aprovarCliente: Boolean(aprovado && caixaVisivel && caixaMarcada),
    documentosConferidos: aprovado ? [...documentosMarcados] : [],
  }
}

const ACOES = {
  EM_ANALISE: ['avaliar'],
  APROVADO: ['retirada', 'cancelar'],
  RETIRADO: ['devolver', 'vistoria'],
  DEVOLVIDO: ['vistoria'],
}

// O que a equipe pode fazer com o pedido em cada status (as mesmas regras da etapa 1).
// "vistoria" abre a tela das fotos da retirada e da devolução.
export function acoesDoPedido(status) {
  return ACOES[status] || []
}

// Só o dono corrige uma devolução já registrada (o back-end também confere e responde 403 ao atendente)
export function podeCorrigirDevolucao(pedido, perfil) {
  return perfil === 'DONO' && pedido.status === 'DEVOLVIDO'
}

// Linhas do cartão do pedido: datas, devolução real, a conta das diárias com o total e a caução.
// Com desconto, a conta das diárias vem sem ele, depois a linha do desconto e o total.
export function linhasDoPedido(pedido) {
  const linhas = [
    ['Retirada', rotuloData(pedido.retirada)],
    ['Devolução', rotuloData(pedido.devolucao)],
  ]
  if (pedido.devolucaoReal) linhas.push(['Devolvido em', rotuloData(pedido.devolucaoReal)])
  const valor = linhasDoValor(pedido)
  linhas.push(...valor)
  if (valor.length > 1) linhas.push(['Total', formatarPreco(pedido.valorTotal)])
  if (pedido.caucao) linhas.push(['Caução (fora do total)', formatarPreco(pedido.caucao)])
  return linhas
}

const SITUACOES = {
  APROVADO: { texto: 'Aprovado', icone: 'check', tom: 'ok' },
  AGUARDANDO: { texto: 'Aguardando aprovação', icone: 'relogio', tom: 'espera' },
  BLOQUEADO: { texto: 'Bloqueado', icone: 'alerta', tom: 'erro' },
}

// Situação do cadastro do cliente, como a equipe vê (ícone e texto, nunca só cor)
export function situacaoDoCliente(situacao) {
  return SITUACOES[situacao] || SITUACOES.AGUARDANDO
}

// Botão de aprovação do cliente: "Aprovar" para quem aguarda, "Desbloquear" (com confirmação) para quem está
// bloqueado, nenhum para quem já é aprovado. As duas ações mandam situação APROVADO.
export function botaoDeSituacao(cliente) {
  if (cliente.situacao === 'APROVADO') return null
  if (cliente.situacao === 'BLOQUEADO') return { rotulo: 'Desbloquear', confirmacao: 'Desbloquear ' + cliente.nome + '?' }
  return { rotulo: 'Aprovar', confirmacao: null }
}

export function textoBloqueio(nome) {
  return 'Bloquear ' + nome + '? Ele não vai conseguir fazer pedidos.'
}

// Botão de cada pessoa na tela Equipe, com o texto da confirmação. O dono não tem botão (não pode ser desativado).
export function acaoDoMembro(membro) {
  if (membro.papel === 'DONO') return null
  if (membro.ativo) {
    return {
      rotulo: 'Desativar',
      ativo: false,
      perigo: true,
      titulo: 'Desativar ' + membro.nome + '?',
      texto: 'Ele sai do sistema na hora e não consegue mais entrar. Dá para reativar depois.',
    }
  }
  return {
    rotulo: 'Reativar',
    ativo: true,
    perigo: false,
    titulo: 'Reativar ' + membro.nome + '?',
    texto: 'Ele volta a entrar com o mesmo e-mail e a mesma senha.',
  }
}

// O botão "Gerar senha provisória" da tela Equipe: só para atendente (o dono troca a própria senha em Minha conta)
export function podeGerarSenhaProvisoria(membro) {
  return membro.papel === 'ATENDENTE'
}

// O botão "Lembrar pelo WhatsApp" aparece no pedido APROVADO com celular (conta excluída não tem)
// e a retirada hoje ou nos próximos 2 dias (conta por dia do calendário, não por hora).
export function mostraLembrete(pedido, agora) {
  const dias = diasAteRetirada(pedido, agora)
  return dias !== null && dias >= 0 && dias <= 2
}

// O botão "Perguntar se ainda quer" entra no lugar do lembrete a partir do dia seguinte ao da retirada, enquanto
// o pedido continua APROVADO (o cliente não veio buscar e o carro segue reservado).
export function mostraNaoBuscou(pedido, agora) {
  const dias = diasAteRetirada(pedido, agora)
  return dias !== null && dias < 0
}

// Dias do calendário até a retirada (negativo = já passou); null quando não há mensagem a mandar
function diasAteRetirada(pedido, agora) {
  if (pedido.status !== 'APROVADO' || !pedido.clienteCelular) return null
  const retirada = lerData(pedido.retirada)
  if (!retirada) return null
  const diaDaRetirada = Date.UTC(retirada.getFullYear(), retirada.getMonth(), retirada.getDate())
  const hoje = Date.UTC(agora.getFullYear(), agora.getMonth(), agora.getDate())
  return Math.round((diaDaRetirada - hoje) / DIA_EM_MS)
}

// Título da aba da equipe: "{locadora} · Equipe", com "(N) " na frente quando há pedidos em análise
export function tituloDaEquipe(nomeDaLocadora, pedidosNovos) {
  const titulo = tituloDaAba(nomeDaLocadora, 'equipe')
  return pedidosNovos > 0 ? '(' + pedidosNovos + ') ' + titulo : titulo
}

// Número do pedido digitado na busca (ou vindo da agenda em ?busca=): "42", "#42" ou "nº 42" -> "42"; senão, null.
// Decisão: até 6 dígitos, sem outra pontuação, é o número do pedido. Com 7 dígitos ou mais (ou com a pontuação
// do CPF, como "123.456"), a busca é pelo CPF do cliente; com letras, pelo nome.
export function numeroDaBusca(texto) {
  const limpo = String(texto || '')
    .trim()
    .replace(/^(n[º°o]\.?|#)\s*/i, '')
  return /^[1-9]\d{0,5}$/.test(limpo) ? limpo : null
}

export const STATUS_DOS_PEDIDOS = ['EM_ANALISE', 'APROVADO', 'RETIRADO', 'DEVOLVIDO', 'REPROVADO', 'CANCELADO']
const DIAS_DO_PAINEL = ['retirada', 'devolucao']

// Sem status escolhido, a tela mostra os que esperam resposta; buscando um cliente, mostra todos
function selecaoPadrao(busca) {
  return busca ? '' : 'EM_ANALISE'
}

// "3" -> 2 (índice do Spring); vazio, zero ou lixo -> 0
function paginaDoEndereco(texto) {
  const numero = Number(texto)
  return Number.isInteger(numero) && numero >= 1 && numero <= 100000 ? numero - 1 : 0
}

// O filtro da tela de pedidos, lido do endereço (?status=&dia=&busca=&pagina=). params: URLSearchParams.
// Devolve { selecao, busca, numero, pagina }:
// - selecao: o status ('' = todos) ou 'dia:retirada' / 'dia:devolucao' (os números do painel);
// - busca: o texto digitado (nome ou CPF); numero: o número do pedido, quando a busca é um (vale sozinho);
// - pagina: o índice da página (o endereço guarda a partir de 1).
export function filtroDosPedidos(params) {
  const busca = (params.get('busca') || '').trim()
  const numero = numeroDaBusca(busca)
  if (numero) return { selecao: null, busca, numero, pagina: 0 }
  const dia = params.get('dia')
  const status = params.get('status')
  let selecao = selecaoPadrao(busca)
  if (DIAS_DO_PAINEL.includes(dia)) selecao = 'dia:' + dia
  else if (status === 'TODOS') selecao = ''
  else if (STATUS_DOS_PEDIDOS.includes(status)) selecao = status
  return { selecao, busca, numero: null, pagina: paginaDoEndereco(params.get('pagina')) }
}

// O contrário de filtroDosPedidos: o objeto para setSearchParams, sem o que já é o padrão (endereço curto)
export function enderecoDosPedidos({ selecao, busca, pagina }) {
  const params = {}
  const texto = (busca || '').trim()
  if (texto) params.busca = texto
  if (numeroDaBusca(texto)) return params
  if (selecao && selecao.startsWith('dia:')) params.dia = selecao.slice(4)
  else if (selecao !== selecaoPadrao(texto)) params.status = selecao === '' ? 'TODOS' : selecao
  if (pagina > 0) params.pagina = String(pagina + 1)
  return params
}

// O endereço depois que a busca digitada muda (sempre na primeira página). O status ou o dia escolhido de
// propósito continua; o que era só o padrão acompanha a busca nova (buscando, todos; sem busca, esperando resposta).
export function enderecoComBusca(params, busca) {
  const atual = filtroDosPedidos(params)
  const texto = (busca || '').trim()
  const escolhida = !atual.numero && (params.get('status') !== null || params.get('dia') !== null)
  return enderecoDosPedidos({ selecao: escolhida ? atual.selecao : selecaoPadrao(texto), busca: texto, pagina: 0 })
}

// O que vai ao servidor (GET /locadora/pedidos): o número vale sozinho; a busca combina com o status ou o dia
export function consultaDosPedidos({ selecao, busca, numero, pagina }) {
  if (numero) return { numero, pagina: 0 }
  const dia = selecao && selecao.startsWith('dia:') ? selecao.slice(4) : undefined
  return { status: dia ? undefined : selecao || undefined, dia, busca: busca || undefined, pagina }
}

// Etiqueta ao lado do nome do cliente no cartão do pedido. "Cliente novo" só enquanto o pedido espera resposta:
// depois de aprovado o pedido (no modo "por pedido" o cadastro continua aguardando), a etiqueta confundiria.
// Bloqueado aparece sempre; aprovado nunca tem etiqueta.
export function etiquetaDoCliente(pedido) {
  if (pedido.situacaoCliente === 'BLOQUEADO') return { texto: 'Cliente bloqueado', icone: 'alerta' }
  if (pedido.situacaoCliente === 'AGUARDANDO' && pedido.status === 'EM_ANALISE') {
    return { texto: 'Cliente novo', icone: 'relogio' }
  }
  return null
}
