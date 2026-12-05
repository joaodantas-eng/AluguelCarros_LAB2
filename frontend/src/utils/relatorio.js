// Regras e textos do Relatório do mês (dono), sem React, para testar.
const MESES = [
  'janeiro',
  'fevereiro',
  'março',
  'abril',
  'maio',
  'junho',
  'julho',
  'agosto',
  'setembro',
  'outubro',
  'novembro',
  'dezembro',
]

// [{ valor: 1, rotulo: 'janeiro' }, ...] para o seletor de mês
export function opcoesDeMes() {
  return MESES.map((rotulo, i) => ({ valor: i + 1, rotulo }))
}

// Anos do seletor: do ano atual para trás, 5 anos (o mais novo primeiro)
export function opcoesDeAno(hoje) {
  const atual = hoje.getFullYear()
  return Array.from({ length: 5 }, (_, i) => atual - i)
}

// "novembro de 2026"
export function rotuloDoMes(ano, mes) {
  return MESES[mes - 1] + ' de ' + ano
}

export function diasDoMes(ano, mes) {
  return new Date(ano, mes, 0).getDate()
}

// 36.7 -> "36,7%"; 0 -> "0%"; 100 -> "100%"
export function formatarPercentual(percentual) {
  const numero = Number(percentual || 0)
  return numero.toLocaleString('pt-BR', { minimumFractionDigits: 0, maximumFractionDigits: 1 }) + '%'
}

// "11 de 30 dias" (o total do mês é sempre 28 ou mais, então "dias" fica no plural)
export function textoDosDias(diasAlugados, ano, mes) {
  return diasAlugados + ' de ' + diasDoMes(ano, mes) + ' dias'
}

// Largura da barra (0 a 100), sem passar do limite
export function larguraDaBarra(percentual) {
  return Math.max(0, Math.min(100, Number(percentual || 0)))
}

// Legenda do número de aluguéis: "aluguel devolvido" (1) ou "aluguéis devolvidos"
export function legendaDosAlugueis(alugueis) {
  return alugueis === 1 ? 'aluguel devolvido' : 'aluguéis devolvidos'
}
