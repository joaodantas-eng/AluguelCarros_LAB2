import { describe, expect, it } from 'vitest'
import { destinoDaEquipe, destinoDepoisDoLogin } from './volta'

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

describe('destinoDaEquipe', () => {
  it('aceita uma tela da equipe, com a query', () => {
    expect(destinoDaEquipe('/equipe/frota')).toBe('/equipe/frota')
    expect(destinoDaEquipe('/equipe/pedidos?busca=12')).toBe('/equipe/pedidos?busca=12')
  })

  it('recusa endereço externo, de outra área, com .. ou a própria entrada', () => {
    expect(destinoDaEquipe('https://exemplo.com')).toBe('/equipe/pedidos')
    expect(destinoDaEquipe('//evil.com/equipe/x')).toBe('/equipe/pedidos')
    expect(destinoDaEquipe('/equipe\\evil')).toBe('/equipe/pedidos')
    expect(destinoDaEquipe('/equipe/../l/estrela')).toBe('/equipe/pedidos')
    expect(destinoDaEquipe('/l/estrela/alugueis')).toBe('/equipe/pedidos')
    expect(destinoDaEquipe('/equipe/entrar')).toBe('/equipe/pedidos')
    expect(destinoDaEquipe(null)).toBe('/equipe/pedidos')
  })
})
