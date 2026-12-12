// Dinheiro: contas em centavos e os formatos de valor em reais, num lugar só (sem React, para testar).

// 12.345 -> 1235 (centavos inteiros). As somas de valores são feitas em centavos para não somar errado.
export function centavos(valor) {
  return Math.round(Number(valor || 0) * 100)
}

// 2300 -> "R$ 2.300,00" (sempre com centavos)
export function formatarMoeda(valor) {
  return Number(valor || 0).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })
}

// Preço da vitrine: 129 -> "R$ 129"; 129.5 -> "R$ 129,50" (sem centavos quando o valor é redondo)
export function formatarPreco(valor) {
  const numero = Number(valor || 0)
  const casas = Number.isInteger(numero) ? 0 : 2
  return numero.toLocaleString('pt-BR', {
    style: 'currency',
    currency: 'BRL',
    minimumFractionDigits: casas,
    maximumFractionDigits: 2,
  })
}

// 2000 -> "R$ 2.000,00" (sempre com centavos, e com espaço comum, como no back-end e no contrato)
export function formatarMoedaComEspaco(valor) {
  return Number(valor)
    .toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })
    .replace(/\s/g, ' ')
}

// Valor em reais digitado: "15", "15,5", "15.50", "2.934,70", "1.000" (ponto de milhar só em grupos de 3, com
// vírgula decimal). Até duas casas decimais. O que não for valor vira NaN (quem chama mostra o erro).
export function lerReais(texto) {
  const limpo = String(texto ?? '').trim()
  if (/^\d{1,3}(\.\d{3})+(,\d{1,2})?$/.test(limpo)) {
    return Number(limpo.replaceAll('.', '').replace(',', '.'))
  }
  if (/^\d+([.,]\d{1,2})?$/.test(limpo)) {
    return Number(limpo.replace(',', '.'))
  }
  return NaN
}
