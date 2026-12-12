import { describe, expect, test } from 'vitest'
import { centavos, formatarMoeda, formatarMoedaComEspaco, formatarPreco, lerReais } from './dinheiro'

// O navegador põe espaço inquebrável depois do "R$"; nos testes, vira espaço comum
const comum = (texto) => texto.replace(/\s/g, ' ')

describe('centavos', () => {
  test('arredonda para centavos inteiros e aceita texto ou vazio', () => {
    expect(centavos(12.345)).toBe(1235)
    expect(centavos('0.1')).toBe(10)
    expect(centavos(0.1) + centavos(0.2)).toBe(30)
    expect(centavos(null)).toBe(0)
    expect(centavos(undefined)).toBe(0)
  })
})

describe('formatos de valor', () => {
  test('moeda sempre com centavos', () => {
    expect(comum(formatarMoeda(2300))).toBe('R$ 2.300,00')
    expect(comum(formatarMoeda(null))).toBe('R$ 0,00')
  })

  test('preço da vitrine sem centavos quando é redondo', () => {
    expect(comum(formatarPreco(129))).toBe('R$ 129')
    expect(comum(formatarPreco(129.5))).toBe('R$ 129,50')
    expect(comum(formatarPreco('1500'))).toBe('R$ 1.500')
  })

  test('moeda com espaço comum, como no back-end e no contrato', () => {
    expect(formatarMoedaComEspaco(2000)).toBe('R$ 2.000,00')
    expect(formatarMoedaComEspaco(0.5)).toBe('R$ 0,50')
  })
})

describe('lerReais', () => {
  test('aceita vírgula ou ponto como decimal, com até duas casas', () => {
    expect(lerReais('15')).toBe(15)
    expect(lerReais('15,5')).toBe(15.5)
    expect(lerReais('15,50')).toBe(15.5)
    expect(lerReais('15.5')).toBe(15.5)
    expect(lerReais(' 195,23 ')).toBe(195.23)
  })

  test('aceita ponto de milhar com vírgula decimal', () => {
    expect(lerReais('2.934,70')).toBe(2934.7)
    expect(lerReais('1.000,00')).toBe(1000)
    expect(lerReais('1.234.567,8')).toBe(1234567.8)
    expect(lerReais('1.000')).toBe(1000)
  })

  test('recusa o que não é valor em reais', () => {
    expect(lerReais('')).toBeNaN()
    expect(lerReais(null)).toBeNaN()
    expect(lerReais('1,001')).toBeNaN()
    expect(lerReais('12.34.56')).toBeNaN()
    expect(lerReais('1,000.00')).toBeNaN()
    expect(lerReais('1.00,00')).toBeNaN()
    expect(lerReais('abc')).toBeNaN()
    expect(lerReais('-5')).toBeNaN()
  })
})
