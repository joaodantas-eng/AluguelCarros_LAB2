import { describe, expect, it } from 'vitest'
import { tituloDaAba } from './aba'

describe('tituloDaAba', () => {
  it('vitrine: o nome da locadora', () => {
    expect(tituloDaAba('Locadora Estrela')).toBe('Locadora Estrela')
  })

  it('equipe: "{locadora} · Equipe"', () => {
    expect(tituloDaAba('Locadora Estrela', 'equipe')).toBe('Locadora Estrela · Equipe')
  })

  it('sem nome volta para AlugaCar', () => {
    expect(tituloDaAba('')).toBe('AlugaCar')
    expect(tituloDaAba(null, 'equipe')).toBe('AlugaCar')
    expect(tituloDaAba('  ')).toBe('AlugaCar')
  })
})
