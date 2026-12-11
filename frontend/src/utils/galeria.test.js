import { describe, expect, test } from 'vitest'
import { enderecoNoMapa, fotoVizinha } from './galeria'

describe('galeria', () => {
  test('anda uma foto e pára nas pontas', () => {
    expect(fotoVizinha(0, 3, 1)).toBe(1)
    expect(fotoVizinha(2, 3, 1)).toBe(2)
    expect(fotoVizinha(0, 3, -1)).toBe(0)
    expect(fotoVizinha(2, 3, -1)).toBe(1)
  })

  test('sem fotos fica no zero', () => {
    expect(fotoVizinha(0, 0, 1)).toBe(0)
  })

  test('monta o link do mapa com o endereço codificado', () => {
    expect(enderecoNoMapa('Rua A, 10 - Centro')).toBe(
      'https://www.google.com/maps/search/?api=1&query=Rua%20A%2C%2010%20-%20Centro',
    )
  })

  test('sem endereço não há link', () => {
    expect(enderecoNoMapa('')).toBe('')
    expect(enderecoNoMapa('   ')).toBe('')
    expect(enderecoNoMapa(null)).toBe('')
  })
})
