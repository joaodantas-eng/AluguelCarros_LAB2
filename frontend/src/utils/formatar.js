// Funções pequenas para mostrar valores no formato brasileiro

// 2300 -> "R$ 2.300,00"
export function formatarMoeda(valor) {
  return Number(valor || 0).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })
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

// "2026-11-05" -> "05/11/2026"
export function formatarData(data) {
  return data ? data.split('T')[0].split('-').reverse().join('/') : ''
}

// "2026-11-05T09:30:00" -> "05/11/2026 às 09:30"
export function formatarDataHora(dataHora) {
  if (!dataHora) return ''
  const [data, hora] = dataHora.split('T')
  return formatarData(data) + (hora ? ' às ' + hora.slice(0, 5) : '')
}

// "2026-11-05T09:30:00" -> "2026-11-05T09:30" (formato do campo datetime-local)
export function paraCampoDataHora(dataHora) {
  return dataHora ? dataHora.slice(0, 16) : ''
}

// "12345678900" -> "123.456.789-00"
export function formatarCpf(cpf) {
  const d = (cpf || '').replace(/\D/g, '')
  return d.length === 11 ? d.replace(/(\d{3})(\d{3})(\d{3})(\d{2})/, '$1.$2.$3-$4') : cpf || ''
}

// "31999998888" -> "(31) 99999-8888"
export function formatarCelular(celular) {
  const d = (celular || '').replace(/\D/g, '')
  if (d.length === 11) return d.replace(/(\d{2})(\d{5})(\d{4})/, '($1) $2-$3')
  if (d.length === 10) return d.replace(/(\d{2})(\d{4})(\d{4})/, '($1) $2-$3')
  return celular || ''
}

// Preço da vitrine: 129 -> "R$ 129"; 129.5 -> "R$ 129,50" (sem centavos quando o valor é redondo)
export function formatarPreco(valor) {
  const numero = Number(valor || 0)
  const centavos = Number.isInteger(numero) ? 0 : 2
  return numero.toLocaleString('pt-BR', {
    style: 'currency',
    currency: 'BRL',
    minimumFractionDigits: centavos,
    maximumFractionDigits: 2,
  })
}

// Linha de detalhes: "Automático · 5 lugares · Ar-condicionado"
export function detalhesDoCarro(carro) {
  const partes = [carro.cambio === 'AUTOMATICO' ? 'Automático' : 'Manual']
  if (carro.lugares) partes.push(carro.lugares + ' lugares')
  if (carro.arCondicionado) partes.push('Ar-condicionado')
  return partes.join(' · ')
}
