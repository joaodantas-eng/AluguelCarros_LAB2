import { describe, expect, test } from 'vitest'
import { mesmaChave } from './carga'

describe('mesmaChave', () => {
  test('nada guardado ainda: está carregando', () => {
    expect(mesmaChave(null, [0])).toBe(false)
  })

  test('mesmas dependências, na mesma ordem', () => {
    expect(mesmaChave(['EM_ANALISE', 0, 1], ['EM_ANALISE', 0, 1])).toBe(true)
    const dia = new Date(2026, 11, 12)
    expect(mesmaChave([dia], [dia])).toBe(true)
  })

  test('qualquer dependência diferente é outra busca', () => {
    expect(mesmaChave(['EM_ANALISE', 0, 1], ['EM_ANALISE', 1, 1])).toBe(false)
    expect(mesmaChave([0], [0, 0])).toBe(false)
    expect(mesmaChave([new Date(2026, 11, 12)], [new Date(2026, 11, 12)])).toBe(false)
  })
})
