import { describe, expect, it } from 'vitest'
import { dimensoesReduzidas } from './imagem'

describe('dimensoesReduzidas', () => {
  it('reduz pela largura mantendo a proporção', () => {
    expect(dimensoesReduzidas(4000, 3000, 1600)).toEqual({ largura: 1600, altura: 1200 })
  })

  it('reduz pela altura quando a foto está em pé', () => {
    expect(dimensoesReduzidas(3000, 4000, 1600)).toEqual({ largura: 1200, altura: 1600 })
  })

  it('nunca amplia uma imagem pequena', () => {
    expect(dimensoesReduzidas(800, 600, 1600)).toEqual({ largura: 800, altura: 600 })
  })

  it('deixa como está quando o lado maior é igual ao máximo', () => {
    expect(dimensoesReduzidas(1600, 900, 1600)).toEqual({ largura: 1600, altura: 900 })
  })

  it('arredonda e nunca devolve lado zero', () => {
    expect(dimensoesReduzidas(10000, 3, 1600)).toEqual({ largura: 1600, altura: 1 })
    expect(dimensoesReduzidas(1000, 667, 512)).toEqual({ largura: 512, altura: 342 })
  })
})
