// Funções pequenas para mostrar valores no formato brasileiro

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

// Linha de detalhes: "Automático · 5 lugares · Ar-condicionado"
export function detalhesDoCarro(carro) {
  const partes = [carro.cambio === 'AUTOMATICO' ? 'Automático' : 'Manual']
  if (carro.lugares) partes.push(carro.lugares + ' lugares')
  if (carro.arCondicionado) partes.push('Ar-condicionado')
  return partes.join(' · ')
}
