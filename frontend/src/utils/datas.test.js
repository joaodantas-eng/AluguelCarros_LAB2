import { describe, expect, test } from 'vitest'
import {
  DIA_EM_MS,
  MESES,
  NOMES_DOS_MESES,
  SEMANA,
  datasSugeridas,
  diaLocal,
  diarias,
  doisDigitos,
  lerDatas,
  msAteOProximoDia,
  paraParametro,
  rotuloData,
  rotuloDia,
  somarDias,
} from './datas'

// "Agora" fixo dos testes: terça, 24 nov 2026, 15:30 (hora de Brasília)
const agora = new Date(2026, 10, 24, 15, 30)

function parametros(retirada, devolucao) {
  const p = new URLSearchParams()
  if (retirada !== undefined) p.set('retirada', retirada)
  if (devolucao !== undefined) p.set('devolucao', devolucao)
  return p
}

describe('datas', () => {
  test('conta até a meia-noite seguinte, com 1 s de folga', () => {
    expect(msAteOProximoDia(new Date(2026, 11, 10, 23, 59, 0))).toBe(61_000)
    expect(msAteOProximoDia(new Date(2026, 11, 10, 0, 0, 0))).toBe(86_401_000)
  })

  test('sugere amanhã 9h e devolução 2 dias depois', () => {
    const { retirada, devolucao } = datasSugeridas(agora)
    expect(paraParametro(retirada)).toBe('2026-11-25T09:00')
    expect(paraParametro(devolucao)).toBe('2026-11-27T09:00')
  })

  test('sugestão atravessa o fim do mês', () => {
    const { retirada, devolucao } = datasSugeridas(new Date(2026, 10, 30, 23, 50))
    expect(paraParametro(retirada)).toBe('2026-12-01T09:00')
    expect(paraParametro(devolucao)).toBe('2026-12-03T09:00')
  })

  test('lerDatas troca datas inválidas pela sugestão', () => {
    const sugestao = { retirada: '2026-11-25T09:00', devolucao: '2026-11-27T09:00' }
    const casos = [
      parametros('abc', '2026-12-14T09:00'),
      parametros('2026-12-12T09:00', 'abc'),
      parametros('2026-12-14T09:00', '2026-12-12T09:00'), // devolução antes da retirada
      parametros('2026-12-12T09:00', '2026-12-12T09:00'), // devolução igual à retirada
      parametros('2026-11-20T09:00', '2026-11-28T09:00'), // retirada no passado
      parametros('2026-12-12', '2026-12-14'), // sem a hora
      parametros('2026-02-31T09:00', '2026-03-02T09:00'), // dia que não existe
      parametros(undefined, undefined),
    ]
    for (const p of casos) {
      const { retirada, devolucao } = lerDatas(p, agora)
      expect({ retirada: paraParametro(retirada), devolucao: paraParametro(devolucao) }).toEqual(sugestao)
    }
  })

  test('lerDatas avisa quando as datas da URL já passaram', () => {
    expect(lerDatas(parametros('2026-11-20T09:00', '2026-11-28T09:00'), agora).passaram).toBe(true)
    expect(lerDatas(parametros('2026-11-24T15:30', '2026-11-28T09:00'), agora).passaram).toBe(true)
    expect(lerDatas(parametros('2026-12-12T09:00', '2026-12-14T09:00'), agora).passaram).toBe(false)
    expect(lerDatas(parametros('abc', '2026-12-14T09:00'), agora).passaram).toBe(false)
    expect(lerDatas(parametros(undefined, undefined), agora).passaram).toBe(false)
  })

  test('lerDatas aceita datas válidas', () => {
    const { retirada, devolucao } = lerDatas(parametros('2026-12-12T09:00', '2026-12-14T18:30'), agora)
    expect(paraParametro(retirada)).toBe('2026-12-12T09:00')
    expect(paraParametro(devolucao)).toBe('2026-12-14T18:30')
    expect(retirada.getHours()).toBe(9)
  })

  test('paraParametro usa a hora local, sem fuso', () => {
    expect(paraParametro(new Date(2026, 0, 5, 7, 5))).toBe('2026-01-05T07:05')
  })

  test('rotuloData', () => {
    // O brief cita 12/12/2026 como "Sex", mas esse dia é sábado; a sexta é 11/12
    expect(rotuloData(new Date(2026, 11, 11, 9, 0))).toBe('Sex, 11 dez · 9h')
    expect(rotuloData(new Date(2026, 11, 11, 9, 30))).toBe('Sex, 11 dez · 9h30')
    expect(rotuloData(new Date(2026, 11, 12, 9, 0))).toBe('Sáb, 12 dez · 9h')
    expect(rotuloData(new Date(2026, 4, 3, 18, 5))).toBe('Dom, 3 mai · 18h05')
    // Também aceita o texto que vem da API (LocalDateTime)
    expect(rotuloData('2026-12-14T09:00:00')).toBe('Seg, 14 dez · 9h')
    expect(rotuloData('2026-12-14T09:00')).toBe('Seg, 14 dez · 9h')
  })

  test('rotuloDia', () => {
    expect(rotuloDia('2026-12-17')).toBe('17 dez')
    expect(rotuloDia(new Date(2027, 0, 3))).toBe('3 jan')
    expect(rotuloDia(null)).toBe('')
  })

  test('diarias', () => {
    const inicio = new Date(2026, 11, 12, 9, 0)
    const depoisDe = (horas) => new Date(inicio.getTime() + horas * 3600000)
    expect(diarias(inicio, depoisDe(48))).toBe(2)
    expect(diarias(inicio, depoisDe(49))).toBe(3)
    expect(diarias(inicio, depoisDe(2))).toBe(1)
    expect(diarias(inicio, depoisDe(24))).toBe(1)
  })
})

describe('ajudantes de dia', () => {
  test('dois dígitos, semana e meses', () => {
    expect(doisDigitos(9)).toBe('09')
    expect(doisDigitos(12)).toBe('12')
    expect(SEMANA[2]).toBe('Ter')
    expect(MESES[11]).toBe('dez')
    expect(NOMES_DOS_MESES[2]).toBe('março')
    expect(DIA_EM_MS).toBe(86_400_000)
  })

  test('o dia local vira AAAA-MM-DD na hora do computador', () => {
    expect(diaLocal(new Date(2026, 11, 8, 23, 30))).toBe('2026-12-08')
    expect(diaLocal(new Date(2027, 0, 3, 0, 5))).toBe('2027-01-03')
    expect(diaLocal(new Date(2026, 0, 5, 23, 30))).toBe('2026-01-05')
  })

  test('soma e subtrai dias, virando o mês e o ano', () => {
    expect(somarDias('2026-12-08', 7)).toBe('2026-12-15')
    expect(somarDias('2026-12-28', 7)).toBe('2027-01-04')
    expect(somarDias('2026-03-02', -7)).toBe('2026-02-23')
    expect(somarDias('2026-12-31', 1)).toBe('2027-01-01')
    expect(somarDias('2027-01-01', -1)).toBe('2026-12-31')
  })
})
