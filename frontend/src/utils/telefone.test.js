import { describe, expect, it } from 'vitest'
import { linkTelefone } from './telefone'

describe('linkTelefone', () => {
  it('número com DDD (10 ou 11 dígitos) ganha +55', () => {
    expect(linkTelefone('(31) 3333-4444')).toBe('tel:+553133334444')
    expect(linkTelefone('(31) 98888-7777')).toBe('tel:+5531988887777')
  })

  it('número que já começa com 55 e tem 12 ou 13 dígitos ganha só o +', () => {
    expect(linkTelefone('553133334444')).toBe('tel:+553133334444')
    expect(linkTelefone('+55 31 98888-7777')).toBe('tel:+5531988887777')
  })

  it('DDD 55 com 11 dígitos continua ganhando +55 na frente', () => {
    expect(linkTelefone('55999998888')).toBe('tel:+5555999998888')
  })

  it('outros tamanhos ficam como estão', () => {
    expect(linkTelefone('4004-1234')).toBe('tel:40041234')
    expect(linkTelefone('')).toBe('tel:')
    expect(linkTelefone(undefined)).toBe('tel:')
  })
})
