import { describe, expect, test } from 'vitest'
import { bordasDaRolagem, deveIrAoTopo, podeRestaurar, podeVoltarNoHistorico } from './rolagem'

describe('rolagem da vitrine', () => {
  test('outra tela começa no topo; voltar e trocar só filtros mantêm a posição', () => {
    expect(deveIrAoTopo('PUSH', '/l/x/carros', '/l/x/carros/7')).toBe(true)
    expect(deveIrAoTopo('REPLACE', '/l/x', '/l/x/carros')).toBe(true)
    expect(deveIrAoTopo('POP', '/l/x/carros/7', '/l/x/carros')).toBe(false)
    expect(deveIrAoTopo('REPLACE', '/l/x/carros', '/l/x/carros')).toBe(false)
    expect(deveIrAoTopo('PUSH', '/l/x/carros/7', '/l/x/carros/7')).toBe(false)
  })

  test('só restaura quando a página já tem altura para a posição', () => {
    expect(podeRestaurar(600, 1500, 812)).toBe(true)
    expect(podeRestaurar(600, 1300, 812)).toBe(false)
    expect(podeRestaurar(0, 500, 812)).toBe(true)
  })

  test('voltar pelo histórico só para a mesma tela com as mesmas datas', () => {
    const datas = 'retirada=2026-12-12T09%3A00&devolucao=2026-12-14T09%3A00'
    expect(podeVoltarNoHistorico('/l/x/carros?categoria=SUV&cambio=AUTOMATICO&' + datas, '/l/x/carros?categoria=SUV&' + datas)).toBe(true)
    expect(podeVoltarNoHistorico('/l/x/?' + datas, '/l/x?' + datas)).toBe(true)
    expect(podeVoltarNoHistorico('/l/x/carros?' + datas, '/l/x?' + datas)).toBe(false)
    expect(
      podeVoltarNoHistorico('/l/x/carros?retirada=2026-12-20T09%3A00&devolucao=2026-12-22T09%3A00', '/l/x/carros?' + datas),
    ).toBe(false)
    expect(podeVoltarNoHistorico(undefined, '/l/x/carros?' + datas)).toBe(false)
  })

  test('dica de rolagem nas bordas da faixa de filtros', () => {
    expect(bordasDaRolagem(0, 420, 343)).toEqual({ antes: false, depois: true })
    expect(bordasDaRolagem(40, 420, 343)).toEqual({ antes: true, depois: true })
    expect(bordasDaRolagem(77, 420, 343)).toEqual({ antes: true, depois: false })
    expect(bordasDaRolagem(0, 343, 343)).toEqual({ antes: false, depois: false })
  })
})
