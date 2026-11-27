// Cálculo do tamanho de uma imagem reduzida, sem canvas, para testar.

// Lado maior (largura ou altura) máximo para cada tipo de envio
export const LADO_MAXIMO = { foto: 1600, logo: 512 }

// Reduz mantendo a proporção até o lado maior caber em `maximo`; nunca amplia.
export function dimensoesReduzidas(largura, altura, maximo) {
  const maior = Math.max(largura, altura)
  if (maior <= maximo) return { largura, altura }
  const fator = maximo / maior
  return {
    largura: Math.max(1, Math.round(largura * fator)),
    altura: Math.max(1, Math.round(altura * fator)),
  }
}
