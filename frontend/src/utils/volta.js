// Para onde ir depois de entrar ou se cadastrar. Só aceita caminhos da própria locadora
// (/l/{slug}/...); qualquer outra coisa (URL externa, //site, outra locadora) cai na vitrine,
// para o login nunca virar um redirecionamento para fora do site.
export function destinoDepoisDoLogin(volta, slug) {
  const vitrine = '/l/' + slug
  if (typeof volta !== 'string' || !volta.startsWith(vitrine + '/')) return vitrine
  if (volta.includes('\\') || volta.split(/[?#]/)[0].split('/').includes('..')) return vitrine
  return volta
}
