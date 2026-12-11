// Funções da galeria de fotos e do endereço de retirada, sem React, para poder testar.

// Índice da foto vizinha: passo -1 (anterior) ou 1 (próxima). Pára na primeira e na última foto.
export function fotoVizinha(atual, total, passo) {
  if (total <= 0) return 0
  return Math.min(Math.max(atual + passo, 0), total - 1)
}

// Link do Google Maps com o endereço; sem endereço, vazio
export function enderecoNoMapa(endereco) {
  const texto = (endereco || '').trim()
  if (!texto) return ''
  return 'https://www.google.com/maps/search/?api=1&query=' + encodeURIComponent(texto)
}
