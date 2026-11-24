// Cor da locadora. Cada locadora escolhe uma das cores da enum CorLocadora; o back-end manda o tema
// já pronto ({ brand, brandDeep, brandSoft, onBrand2 }) e aqui ele vira variável de CSS.

export const temaPadrao = { brand: '#1A5FD0', brandDeep: '#154DAA', brandSoft: '#DCE8FD', onBrand2: '#E3ECFF' }

export function aplicarTema(tema) {
  const t = tema || temaPadrao
  const estilo = document.documentElement.style
  estilo.setProperty('--brand', t.brand)
  estilo.setProperty('--brand-deep', t.brandDeep)
  estilo.setProperty('--brand-soft', t.brandSoft)
  estilo.setProperty('--on-brand-2', t.onBrand2)
}
