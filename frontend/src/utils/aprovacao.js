// Mesma regra de Aprovacao.saiAprovado, no back-end: diz se o pedido novo já nasce aprovado.
// situacao: AGUARDANDO | APROVADO | BLOQUEADO; cliente sem login conta como AGUARDANDO.
export function saiAprovado(modo, situacao, aprovacaoPropria) {
  const situacaoReal = situacao || 'AGUARDANDO'
  if (modo === 'POR_CLIENTE') return situacaoReal === 'APROVADO'
  if (modo === 'MISTO') return situacaoReal === 'APROVADO' && !aprovacaoPropria
  return false
}
