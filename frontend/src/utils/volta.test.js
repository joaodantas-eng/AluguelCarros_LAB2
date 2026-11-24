import { describe, expect, it } from 'vitest'
import { destinoDepoisDoLogin } from './volta'

describe('destinoDepoisDoLogin', () => {
  it('aceita um caminho da própria locadora, com a query', () => {
    expect(destinoDepoisDoLogin('/l/estrela/alugueis', 'estrela')).toBe('/l/estrela/alugueis')
    expect(destinoDepoisDoLogin('/l/estrela/pedir/6?retirada=2026-12-11T09:00', 'estrela')).toBe(
      '/l/estrela/pedir/6?retirada=2026-12-11T09:00',
    )
  })

  it('manda para a vitrine quando a volta é uma URL externa', () => {
    expect(destinoDepoisDoLogin('https://exemplo.com', 'estrela')).toBe('/l/estrela')
    expect(destinoDepoisDoLogin('javascript:alert(1)', 'estrela')).toBe('/l/estrela')
  })

  it('manda para a vitrine quando a volta começa com //', () => {
    expect(destinoDepoisDoLogin('//evil.com', 'estrela')).toBe('/l/estrela')
    expect(destinoDepoisDoLogin('//evil.com/l/estrela/x', 'estrela')).toBe('/l/estrela')
    expect(destinoDepoisDoLogin('/\\evil.com', 'estrela')).toBe('/l/estrela')
  })

  it('manda para a vitrine quando a volta é de outra locadora', () => {
    expect(destinoDepoisDoLogin('/l/outra-locadora/alugueis', 'estrela')).toBe('/l/estrela')
    expect(destinoDepoisDoLogin('/l/estrelinha/alugueis', 'estrela')).toBe('/l/estrela')
    expect(destinoDepoisDoLogin('/l/estrela/../outra/alugueis', 'estrela')).toBe('/l/estrela')
  })

  it('manda para a vitrine quando a volta está vazia ou ausente', () => {
    expect(destinoDepoisDoLogin('', 'estrela')).toBe('/l/estrela')
    expect(destinoDepoisDoLogin(null, 'estrela')).toBe('/l/estrela')
    expect(destinoDepoisDoLogin(undefined, 'estrela')).toBe('/l/estrela')
  })
})
