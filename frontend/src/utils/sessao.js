// Regras da sessão que não dependem do navegador: qual tela de entrada serve para cada caso
// e o erro que a API lança quando a sessão não vale mais.
import { destinoDaEquipe, destinoDepoisDoLogin } from './volta'

// Chave do localStorage onde fica a sessão ({ token, nome, perfil, slug })
export const CHAVE_SESSAO = 'sessao'

// Lançado pela API quando a sessão venceu (ou não serve para a rota). A pessoa já está sendo levada
// para a tela de entrada: as telas não mostram este erro (veja ehSessaoVencida).
export class SessaoVencida extends Error {
  constructor(destino) {
    super('Sua sessão terminou. Entre de novo para continuar.')
    this.name = 'SessaoVencida'
    this.destino = destino
  }
}

export function ehSessaoVencida(erro) {
  return erro instanceof SessaoVencida
}

export function ehEquipe(sessao) {
  return !!sessao && sessao.perfil !== 'CLIENTE'
}

function comVolta(entrada, volta) {
  return volta ? entrada + '?volta=' + encodeURIComponent(volta) : entrada
}

// Entrada da equipe; leva "volta" só se o caminho atual for uma tela da equipe
export function entradaDaEquipe(caminhoAtual) {
  const entrada = '/equipe/entrar'
  return comVolta(entrada, destinoDaEquipe(caminhoAtual) === caminhoAtual ? caminhoAtual : null)
}

// Entrada do cliente na locadora; leva "volta" só se o caminho atual for desta locadora (e não a própria entrada)
export function entradaDoCliente(slug, caminhoAtual) {
  const entrada = '/l/' + slug + '/entrar'
  const caminho = typeof caminhoAtual === 'string' ? caminhoAtual.split(/[?#]/)[0].replace(/\/$/, '') : ''
  const serve = destinoDepoisDoLogin(caminhoAtual, slug) === caminhoAtual && caminho !== entrada
  return comVolta(entrada, serve ? caminhoAtual : null)
}

// O slug da locadora no caminho da vitrine (/l/{slug}/...), ou null
export function slugDoCaminho(caminhoAtual) {
  const achado = typeof caminhoAtual === 'string' ? caminhoAtual.match(/^\/l\/([^/?#]+)/) : null
  return achado ? achado[1] : null
}

// Tela de entrada certa para a sessão, com "volta" para a tela atual quando ela é da mesma área
export function enderecoDeEntrada(sessao, caminhoAtual) {
  if (ehEquipe(sessao)) return entradaDaEquipe(caminhoAtual)
  const slug = (sessao && sessao.slug) || slugDoCaminho(caminhoAtual)
  return slug ? entradaDoCliente(slug, caminhoAtual) : '/'
}

// O que fazer quando a API recusa a chamada. Devolve null (erro comum, a tela mostra a mensagem)
// ou { destino, sair }: para onde levar a pessoa e se a sessão guardada deve ser apagada.
// - 401/403 numa rota da equipe (/locadora/...) sem sessão da equipe, ou numa rota do cliente
//   (/cliente/...) sem sessão de cliente: a sessão é de outro perfil (ou não há sessão); vai para a
//   entrada daquela área, sem apagar a sessão do outro perfil.
// - 401 com sessão: o token venceu; apaga a sessão e vai para a entrada dela.
// Um 403 com a sessão certa (ex.: atendente numa tela só do dono) continua sendo um erro comum.
export function recusaDaSessao(caminhoApi, status, sessao, caminhoAtual) {
  if (status !== 401 && status !== 403) return null
  const daEquipe = caminhoApi.startsWith('/locadora/')
  const doCliente = caminhoApi.startsWith('/cliente/')
  if (daEquipe && !ehEquipe(sessao)) {
    return { destino: entradaDaEquipe(caminhoAtual), sair: false }
  }
  if (doCliente && !(sessao && sessao.perfil === 'CLIENTE')) {
    const slug = slugDoCaminho(caminhoAtual) || (sessao && sessao.slug)
    return { destino: slug ? entradaDoCliente(slug, caminhoAtual) : '/', sair: false }
  }
  if (status === 401 && sessao) {
    return { destino: enderecoDeEntrada(sessao, caminhoAtual), sair: true }
  }
  return null
}
