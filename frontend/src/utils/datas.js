// Datas da vitrine. Tudo na hora local do navegador (o sistema trabalha no horário de Brasília).
// Na URL e na API as datas andam como texto "2026-12-12T09:00", sem fuso.

// Os dias da semana e os meses abreviados ("Ter", "dez") e por extenso ("dezembro")
export const SEMANA = ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb']
export const MESES = ['jan', 'fev', 'mar', 'abr', 'mai', 'jun', 'jul', 'ago', 'set', 'out', 'nov', 'dez']
export const NOMES_DOS_MESES = [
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

export const DIA_EM_MS = 24 * 60 * 60 * 1000

const FORMATO = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})(?::\d{2}(?:\.\d+)?)?$/

// 9 -> "09"
export function doisDigitos(n) {
  return String(n).padStart(2, '0')
}

// Date -> "2026-12-10" (o dia no computador, não em UTC), como a API espera um LocalDate
export function diaLocal(data) {
  return data.getFullYear() + '-' + doisDigitos(data.getMonth() + 1) + '-' + doisDigitos(data.getDate())
}

// "2026-12-20" + 15 -> "2027-01-04"; aceita dias negativos. A conta é em UTC para o horário de verão não atrapalhar.
export function somarDias(dia, dias) {
  const data = new Date(dia + 'T00:00:00Z')
  data.setUTCDate(data.getUTCDate() + dias)
  return data.toISOString().slice(0, 10)
}

// "2026-12-12T09:00" (ou com segundos) -> Date local; qualquer outra coisa -> null
export function lerData(texto) {
  const partes = FORMATO.exec(texto || '')
  if (!partes) return null
  const [ano, mes, dia, hora, minuto] = partes.slice(1).map(Number)
  const data = new Date(ano, mes - 1, dia, hora, minuto)
  // Recusa datas que o Date "conserta", como 31 de fevereiro
  if (data.getMonth() !== mes - 1 || data.getDate() !== dia || data.getHours() !== hora) return null
  return data
}

function comoData(valor) {
  return valor instanceof Date ? valor : lerData(valor)
}

// Retirada amanhã às 9h e devolução 2 dias depois, também às 9h
export function datasSugeridas(agora) {
  const retirada = new Date(agora.getFullYear(), agora.getMonth(), agora.getDate() + 1, 9, 0)
  const devolucao = new Date(retirada.getFullYear(), retirada.getMonth(), retirada.getDate() + 2, 9, 0)
  return { retirada, devolucao }
}

// Usa as datas da URL só se as duas fazem sentido; senão, volta para a sugestão.
// passaram: a URL trazia datas que já passaram (link antigo). A tela usa a sugestão para carregar,
// mas avisa a pessoa em vez de trocar as datas em silêncio.
export function lerDatas(searchParams, agora) {
  const retirada = lerData(searchParams.get('retirada'))
  const devolucao = lerData(searchParams.get('devolucao'))
  if (retirada && devolucao && retirada > agora && devolucao > retirada) {
    return { retirada, devolucao, passaram: false }
  }
  return { ...datasSugeridas(agora), passaram: Boolean(retirada && devolucao && retirada <= agora) }
}

// Milissegundos até a próxima meia-noite (fuso do computador), com 1 s de folga para já cair no dia novo
export function msAteOProximoDia(agora) {
  const meiaNoite = new Date(agora.getFullYear(), agora.getMonth(), agora.getDate() + 1)
  return meiaNoite.getTime() - agora.getTime() + 1000
}

// Date -> "2026-12-12T09:00"
export function paraParametro(data) {
  return (
    data.getFullYear() +
    '-' +
    doisDigitos(data.getMonth() + 1) +
    '-' +
    doisDigitos(data.getDate()) +
    'T' +
    doisDigitos(data.getHours()) +
    ':' +
    doisDigitos(data.getMinutes())
  )
}

// "Sex, 11 dez · 9h" ou "Sex, 11 dez · 9h30". Aceita Date ou o texto da API.
export function rotuloData(valor) {
  const data = comoData(valor)
  if (!data) return ''
  const minutos = data.getMinutes()
  const hora = data.getHours() + 'h' + (minutos ? doisDigitos(minutos) : '')
  return SEMANA[data.getDay()] + ', ' + data.getDate() + ' ' + MESES[data.getMonth()] + ' · ' + hora
}

// "2026-12-17" (LocalDate da API) ou Date -> "17 dez"
export function rotuloDia(valor) {
  let data = valor instanceof Date ? valor : null
  if (!data) {
    const partes = /^(\d{4})-(\d{2})-(\d{2})/.exec(valor || '')
    if (!partes) return ''
    data = new Date(Number(partes[1]), Number(partes[2]) - 1, Number(partes[3]))
  }
  return data.getDate() + ' ' + MESES[data.getMonth()]
}

// Cada 24 horas (ou fração) é uma diária; no mínimo 1
export function diarias(retirada, devolucao) {
  const horas = (comoData(devolucao) - comoData(retirada)) / 3600000
  return Math.max(1, Math.ceil(horas / 24))
}
