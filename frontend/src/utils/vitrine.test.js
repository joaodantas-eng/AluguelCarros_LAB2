import { describe, expect, test } from 'vitest'
import {
  atrasoAntesDeAbrir,
  contagemLivres,
  enderecoVitrine,
  ordenarCarros,
  primeiroNome,
  rotuloPeriodo,
  rotuloVerCarros,
  semFiltros,
  temFiltros,
  tituloDaCategoria,
} from './vitrine'

function carro(id, valorDiaria, ano, livre) {
  return { id, valorDiaria, ano, livre }
}

describe('vitrine', () => {
  test('ordena pelo menor preço por padrão e deixa os ocupados no fim', () => {
    const carros = [carro(1, 199, 2023, true), carro(2, 99, 2022, false), carro(3, 129, 2024, true)]
    expect(ordenarCarros(carros).map((c) => c.id)).toEqual([3, 1, 2])
    expect(ordenarCarros(carros, 'menor').map((c) => c.id)).toEqual([3, 1, 2])
  })

  test('ordena pelo maior preço', () => {
    const carros = [
      carro(1, 129, 2023, true),
      carro(2, 389, 2022, false),
      carro(3, 199, 2024, true),
      carro(4, 99, 2020, false),
    ]
    expect(ordenarCarros(carros, 'maior').map((c) => c.id)).toEqual([3, 1, 2, 4])
  })

  test('ordena pelo mais novo, com o menor preço no empate', () => {
    const carros = [
      carro(1, 199, 2023, true),
      carro(2, 129, 2024, true),
      carro(3, 99, 2023, true),
      carro(4, 300, 2025, false),
    ]
    expect(ordenarCarros(carros, 'novo').map((c) => c.id)).toEqual([2, 3, 1, 4])
  })

  test('não mexe na lista original e aceita preço em texto', () => {
    const carros = [carro(1, '199.00', 2023, true), carro(2, '129.50', 2023, true)]
    expect(ordenarCarros(carros).map((c) => c.id)).toEqual([2, 1])
    expect(carros.map((c) => c.id)).toEqual([1, 2])
  })

  test('período no mesmo mês e atravessando o mês', () => {
    expect(rotuloPeriodo(new Date(2026, 11, 12, 9), new Date(2026, 11, 14, 9))).toBe('12 a 14 dez')
    expect(rotuloPeriodo(new Date(2026, 10, 30, 9), new Date(2026, 11, 2, 9))).toBe('30 nov a 2 dez')
    expect(rotuloPeriodo(new Date(2026, 11, 12, 9), new Date(2026, 11, 12, 18))).toBe('12 dez')
  })

  test('nome da categoria sem plural inventado', () => {
    expect(tituloDaCategoria('HATCH')).toBe('Carros hatch')
    expect(tituloDaCategoria('SEDA')).toBe('Carros sedã')
    expect(tituloDaCategoria('SUV')).toBe('Carros SUV')
    expect(tituloDaCategoria(null)).toBe('Todos os carros')
    expect(rotuloVerCarros('HATCH')).toBe('Ver carros hatch')
    expect(rotuloVerCarros('SUV')).toBe('Ver carros SUV')
    expect(rotuloVerCarros(null)).toBe('Ver todos os carros')
  })

  test('a etiqueta balança 250 ms antes de abrir, nada com movimento reduzido', () => {
    expect(atrasoAntesDeAbrir(false)).toBe(250)
    expect(atrasoAntesDeAbrir(true)).toBe(0)
  })

  test('limpar filtros tira categoria, câmbio e busca e mantém datas e ordem', () => {
    const p = new URLSearchParams(
      'categoria=SUV&cambio=AUTOMATICO&busca=onix&ordem=maior&retirada=2026-12-12T09:00&devolucao=2026-12-14T09:00',
    )
    expect(temFiltros(p)).toBe(true)
    const limpos = semFiltros(p)
    expect(temFiltros(limpos)).toBe(false)
    expect(limpos.toString()).toBe('ordem=maior&retirada=2026-12-12T09%3A00&devolucao=2026-12-14T09%3A00')
    expect(temFiltros(new URLSearchParams('busca=%20%20'))).toBe(false)
  })

  test('contagem de livres', () => {
    expect(contagemLivres(0)).toBe('Nenhum carro livre nas suas datas')
    expect(contagemLivres(1)).toBe('1 carro livre nas suas datas')
    expect(contagemLivres(5)).toBe('5 carros livres nas suas datas')
  })

  test('endereço da vitrine sempre leva as datas e ignora filtros vazios', () => {
    const r = new Date(2026, 11, 11, 9)
    const d = new Date(2026, 11, 13, 9, 30)
    expect(enderecoVitrine('/l/estrela/carros', r, d, { categoria: 'SUV', cambio: '', busca: undefined })).toBe(
      '/l/estrela/carros?categoria=SUV&retirada=2026-12-11T09%3A00&devolucao=2026-12-13T09%3A30',
    )
    expect(enderecoVitrine('/l/estrela', r, d)).toBe(
      '/l/estrela?retirada=2026-12-11T09%3A00&devolucao=2026-12-13T09%3A30',
    )
  })

  test('primeiro nome', () => {
    expect(primeiroNome('  Maria   da Silva ')).toBe('Maria')
    expect(primeiroNome('')).toBe('')
    expect(primeiroNome(null)).toBe('')
  })
})
