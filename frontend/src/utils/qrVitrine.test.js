import { describe, expect, it } from 'vitest'
import { gerarQrVitrine, urlDaVitrine } from './qrVitrine'

describe('urlDaVitrine', () => {
  it('junta o endereço do site com o slug da locadora', () => {
    expect(urlDaVitrine('https://alugacar.com.br', 'estrela')).toBe('https://alugacar.com.br/l/estrela')
  })
})

describe('gerarQrVitrine', () => {
  it('devolve um PNG em data URL', async () => {
    const png = await gerarQrVitrine('https://alugacar.com.br/l/estrela')
    expect(png.startsWith('data:image/png;base64,')).toBe(true)
  })
})
