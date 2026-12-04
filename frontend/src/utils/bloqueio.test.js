import { describe, expect, it } from 'vitest'
import { corpoDoBloqueio, periodoDoBloqueio } from './bloqueio'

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
