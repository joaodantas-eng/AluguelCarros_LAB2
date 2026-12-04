// Título e ícone da aba do navegador (sem React nas funções puras, para testar).

export const TITULO_PADRAO = 'AlugaCar'
const ICONE_PADRAO = '/favicon.svg'

// Vitrine: "{locadora}". Equipe: "{locadora} · Equipe". Sem nome (ainda carregando), "AlugaCar".
// A contagem de pedidos novos da equipe entra como prefixo "(N) ", montado por quem chama.
export function tituloDaAba(nome, area = 'vitrine') {
  const limpo = (nome || '').trim()
  if (!limpo) return TITULO_PADRAO
  return area === 'equipe' ? limpo + ' · Equipe' : limpo
}

// Aplica o título e o ícone (a URL do logo, ou o favicon padrão quando não há logo)
export function aplicarAba(titulo, iconeUrl) {
  document.title = titulo
  const link = document.querySelector('link[rel~="icon"]')
  if (!link) return
  if (iconeUrl) {
    link.removeAttribute('type') // o logo pode ser PNG ou JPG
    link.setAttribute('href', iconeUrl)
  } else {
    link.setAttribute('type', 'image/svg+xml')
    link.setAttribute('href', ICONE_PADRAO)
  }
}

export function restaurarAba() {
  aplicarAba(TITULO_PADRAO, null)
}
