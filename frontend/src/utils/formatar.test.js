import { describe, expect, test } from 'vitest'
import { lerReais } from './formatar'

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
