import { describe, expect, it } from 'vitest'
import { bloqueiosVigentes, corpoDoBloqueio, periodoDoBloqueio, proximoFimDeBloqueio } from './bloqueio'

describe('corpoDoBloqueio', () => {
  it('bloqueia do começo do primeiro dia até o fim do último dia', () => {
    expect(corpoDoBloqueio({ primeiroDia: '2026-12-10', ultimoDia: '2026-12-12', motivo: ' Revisão ' })).toEqual({
      inicio: '2026-12-10T00:00',
      fim: '2026-12-13T00:00',
      motivo: 'Revisão',
    })
  })

  it('um dia só vai até a meia-noite seguinte, virando mês e ano', () => {
    expect(corpoDoBloqueio({ primeiroDia: '2026-12-31', ultimoDia: '2026-12-31', motivo: 'Revisão' }).fim).toBe(
      '2027-01-01T00:00',
    )
  })

  it('último dia antes do primeiro manda um fim que o servidor recusa', () => {
    const corpo = corpoDoBloqueio({ primeiroDia: '2026-12-10', ultimoDia: '2026-12-08', motivo: 'Revisão' })
    expect(corpo.fim < corpo.inicio).toBe(true)
  })
})

describe('periodoDoBloqueio', () => {
  it('mostra o primeiro e o último dia', () => {
    expect(periodoDoBloqueio({ inicio: '2026-12-10T00:00:00', fim: '2026-12-13T00:00:00' })).toBe(
      '10/12/2026 a 12/12/2026',
    )
  })

  it('um dia só aparece uma vez', () => {
    expect(periodoDoBloqueio({ inicio: '2026-12-10T00:00:00', fim: '2026-12-11T00:00:00' })).toBe('10/12/2026')
  })

  it('fim no meio do dia conta o próprio dia', () => {
    expect(periodoDoBloqueio({ inicio: '2026-12-10T08:00:00', fim: '2026-12-12T18:00:00' })).toBe(
      '10/12/2026 a 12/12/2026',
    )
  })
})

describe('bloqueiosVigentes', () => {
  const lista = [
    { id: 1, inicio: '2026-12-01T00:00', fim: '2026-12-05T00:00' },
    { id: 2, inicio: '2026-12-08T00:00', fim: '2026-12-09T00:00' },
    { id: 3, inicio: '2026-12-20T00:00', fim: '2026-12-22T00:00' },
  ]

  it('tira da lista o bloqueio que já terminou', () => {
    const agora = new Date(2026, 11, 8, 12, 0)
    expect(bloqueiosVigentes(lista, agora).map((b) => b.id)).toEqual([2, 3])
  })

  it('o bloqueio some no instante em que termina', () => {
    expect(bloqueiosVigentes(lista, new Date(2026, 11, 9, 0, 0)).map((b) => b.id)).toEqual([3])
    expect(bloqueiosVigentes(lista, new Date(2026, 11, 8, 23, 59)).map((b) => b.id)).toEqual([2, 3])
  })
})

describe('proximoFimDeBloqueio', () => {
  it('devolve o fim mais próximo no futuro, ou null', () => {
    const agora = new Date(2026, 11, 8, 12, 0)
    const lista = [
      { fim: '2026-12-22T00:00' },
      { fim: '2026-12-09T00:00' },
      { fim: '2026-12-05T00:00' },
    ]
    expect(proximoFimDeBloqueio(lista, agora)).toEqual(new Date(2026, 11, 9, 0, 0))
    expect(proximoFimDeBloqueio([], agora)).toBeNull()
  })
})
