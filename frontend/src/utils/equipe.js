// Regras e textos da área da equipe (pedidos e clientes), sem React, para testar.
import { tituloDaAba } from './aba'
import { lerData, rotuloData } from './datas'
import { formatarPreco } from './formatar'
import { linhasDoValor } from './pedido'

const NAVEGACAO = [
  { rotulo: 'Pedidos', icone: 'documento', para: '/equipe/pedidos' },
  { rotulo: 'Contratos', icone: 'documento', para: '/equipe/contratos' },
  { rotulo: 'Clientes', icone: 'usuario', para: '/equipe/clientes' },
  { rotulo: 'Frota', icone: 'chave', para: '/equipe/frota' },
  { rotulo: 'Agenda', icone: 'calendario', para: '/equipe/agenda', soBarraLateral: true },
  { rotulo: 'Equipe', icone: 'equipe', para: '/equipe/equipe', soDono: true },
  { rotulo: 'Relatório', icone: 'dinheiro', para: '/equipe/relatorio', soDono: true, soBarraLateral: true },
  { rotulo: 'Locadora', icone: 'loja', para: '/equipe/locadora', soDono: true },
]

// Itens da navegação da equipe: "Equipe", "Relatório" e "Locadora" só para o dono (a Minha conta fica no topo, ao lado de Sair).
// "Agenda" e "Relatório" só aparecem na barra lateral (900px ou mais): mais de 6 abas não cabem a 375px. No celular,
// a agenda tem um link no topo da Frota, e o dono chega ao relatório por um link na tela Locadora.
export function navegacaoDaEquipe(perfil) {
  return NAVEGACAO.filter((item) => !item.soDono || perfil === 'DONO')
}

// A caixa "Aprovar também o cliente" só aparece para cliente novo quando a locadora aprova por cliente
export function mostrarAprovarCliente(modoAprovacao, situacaoCliente) {
  return situacaoCliente === 'AGUARDANDO' && (modoAprovacao === 'POR_CLIENTE' || modoAprovacao === 'MISTO')
}

// Corpo do AvaliacaoRequest. aprovarCliente só vale ao aprovar e com a caixa à mostra.
export function corpoDaAvaliacao(aprovado, parecer, caixaVisivel, caixaMarcada) {
  return {
    aprovado,
    parecer: (parecer || '').trim(),
    aprovarCliente: Boolean(aprovado && caixaVisivel && caixaMarcada),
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

// Filtro da tela de clientes, feito no front sobre a página carregada ('' = todos)
export function filtrarClientes(clientes, situacao) {
  return situacao ? clientes.filter((cliente) => cliente.situacao === situacao) : clientes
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

const DIA_EM_MS = 24 * 60 * 60 * 1000

// O botão "Lembrar pelo WhatsApp" aparece no pedido APROVADO com celular (conta excluída não tem)
// e a retirada hoje ou nos próximos 2 dias (conta por dia do calendário, não por hora).
export function mostraLembrete(pedido, agora) {
  if (pedido.status !== 'APROVADO' || !pedido.clienteCelular) return false
  const retirada = lerData(pedido.retirada)
  if (!retirada) return false
  const diaDaRetirada = Date.UTC(retirada.getFullYear(), retirada.getMonth(), retirada.getDate())
  const hoje = Date.UTC(agora.getFullYear(), agora.getMonth(), agora.getDate())
  const dias = Math.round((diaDaRetirada - hoje) / DIA_EM_MS)
  return dias >= 0 && dias <= 2
}

// Título da aba da equipe: "{locadora} · Equipe", com "(N) " na frente quando há pedidos em análise
export function tituloDaEquipe(nomeDaLocadora, pedidosNovos) {
  const titulo = tituloDaAba(nomeDaLocadora, 'equipe')
  return pedidosNovos > 0 ? '(' + pedidosNovos + ') ' + titulo : titulo
}

// Número do pedido digitado na busca (ou vindo da agenda em ?busca=): "42", "#42" ou "nº 42" -> "42"; senão, null
export function numeroDaBusca(texto) {
  const limpo = String(texto || '')
    .trim()
    .replace(/^(n[º°o]\.?|#)\s*/i, '')
  return /^[1-9]\d{0,17}$/.test(limpo) ? limpo : null
}

// Filtro com que a tela de pedidos abre: o número da busca, quando vem um válido; senão, os em análise
export function filtroInicialDosPedidos(busca) {
  const numero = numeroDaBusca(busca)
  return numero ? 'numero:' + numero : 'EM_ANALISE'
}

// O que fazer com a tela de pedidos quando o ?busca= do endereço muda: com um número válido, filtrar por ele;
// sem ?busca= (nulo) e com um filtro por número aplicado, voltar ao filtro padrão e limpar o texto da busca.
// Devolve { filtro, texto }, ou null quando nada muda.
export function filtroParaBuscaDoEndereco(busca, filtroAtual) {
  const numero = numeroDaBusca(busca)
  if (numero) {
    return filtroAtual === 'numero:' + numero ? null : { filtro: 'numero:' + numero, texto: numero }
  }
  if (busca === null && filtroAtual.startsWith('numero:')) return { filtro: filtroInicialDosPedidos(null), texto: '' }
  return null
}
