// Para onde ir depois de entrar ou se cadastrar. Só aceita caminhos da própria locadora
// (/l/{slug}/...); qualquer outra coisa (URL externa, //site, outra locadora) cai na vitrine,
// para o login nunca virar um redirecionamento para fora do site.
export function destinoDepoisDoLogin(volta, slug) {
  const vitrine = '/l/' + slug
  if (typeof volta !== 'string' || !volta.startsWith(vitrine + '/')) return vitrine
  if (volta.includes('\\') || volta.split(/[?#]/)[0].split('/').includes('..')) return vitrine
  return volta
}

// O mesmo cuidado para a equipe: só caminhos da área da equipe (/equipe/...), fora a própria entrada.
// Qualquer outra coisa cai na tela de pedidos.
export function destinoDaEquipe(volta) {
  const padrao = '/equipe/pedidos'
  if (typeof volta !== 'string' || !volta.startsWith('/equipe/')) return padrao
  if (volta.includes('\\') || volta.split(/[?#]/)[0].split('/').includes('..')) return padrao
  if (volta.split(/[?#]/)[0].replace(/\/$/, '') === '/equipe/entrar') return padrao
  return volta
}
