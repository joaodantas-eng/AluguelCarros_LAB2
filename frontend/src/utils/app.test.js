import { describe, expect, it, vi } from 'vitest'
import { ehIphoneSafari, guardarPedidoDeInstalacao, linksDoApp, modoDeInstalacao } from './app'

describe('linksDoApp', () => {
  it('vitrine: manifest e ícone da locadora', () => {
    expect(linksDoApp('estrela')).toEqual({
      manifest: '/api/l/estrela/manifest.webmanifest',
      icone: '/api/l/estrela/icone-192.png',
    })
  })

  it('o slug vai codificado na URL', () => {
    expect(linksDoApp('a b').manifest).toBe('/api/l/a%20b/manifest.webmanifest')
  })

  it('equipe (sem slug): o app AlugaCar Equipe', () => {
    expect(linksDoApp(null)).toEqual({
      manifest: '/api/app/equipe.webmanifest',
      icone: '/api/app/icone-192.png',
    })
    expect(linksDoApp(undefined)).toEqual(linksDoApp(null))
  })
})

const SAFARI_IPHONE =
  'Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Mobile/15E148 Safari/604.1'
const CHROME_IPHONE =
  'Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) CriOS/131.0 Mobile/15E148 Safari/604.1'
const CHROME_ANDROID =
  'Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36'

describe('ehIphoneSafari', () => {
  it('reconhece o Safari do iPhone', () => {
    expect(ehIphoneSafari(SAFARI_IPHONE)).toBe(true)
  })

  it('outros navegadores não', () => {
    expect(ehIphoneSafari(CHROME_IPHONE)).toBe(false)
    expect(ehIphoneSafari(CHROME_ANDROID)).toBe(false)
    expect(ehIphoneSafari('')).toBe(false)
    expect(ehIphoneSafari(undefined)).toBe(false)
  })
})

describe('modoDeInstalacao', () => {
  it('com o pedido do navegador, mostra o botão', () => {
    expect(modoDeInstalacao({ instalado: false, temPedido: true, userAgent: CHROME_ANDROID })).toBe('botao')
  })

  it('no Safari do iPhone, sem o pedido, mostra a explicação', () => {
    expect(modoDeInstalacao({ instalado: false, temPedido: false, userAgent: SAFARI_IPHONE })).toBe('iphone')
  })

  it('já instalado, não mostra nada', () => {
    expect(modoDeInstalacao({ instalado: true, temPedido: true, userAgent: CHROME_ANDROID })).toBe(null)
    expect(modoDeInstalacao({ instalado: true, temPedido: false, userAgent: SAFARI_IPHONE })).toBe(null)
  })

  it('sem pedido e fora do iPhone, não mostra nada', () => {
    expect(modoDeInstalacao({ instalado: false, temPedido: false, userAgent: CHROME_ANDROID })).toBe(null)
  })
})

describe('guardarPedidoDeInstalacao', () => {
  function pedido() {
    const evento = new Event('beforeinstallprompt', { cancelable: true })
    return evento
  }

  it('guarda o evento, impede o aviso automático e avisa quem ouve', () => {
    const janela = new EventTarget()
    const loja = guardarPedidoDeInstalacao(janela)
    const ouvinte = vi.fn()
    loja.aoMudar(ouvinte)

    const evento = pedido()
    janela.dispatchEvent(evento)

    expect(evento.defaultPrevented).toBe(true)
    expect(loja.atual()).toBe(evento)
    expect(ouvinte).toHaveBeenCalledWith(evento)
  })

  it('depois de instalar, ou de usar o pedido, ele some', () => {
    const janela = new EventTarget()
    const loja = guardarPedidoDeInstalacao(janela)
    janela.dispatchEvent(pedido())
    janela.dispatchEvent(new Event('appinstalled'))
    expect(loja.atual()).toBe(null)

    janela.dispatchEvent(pedido())
    loja.usar()
    expect(loja.atual()).toBe(null)
  })

  it('parar de ouvir', () => {
    const janela = new EventTarget()
    const loja = guardarPedidoDeInstalacao(janela)
    const ouvinte = vi.fn()
    const parar = loja.aoMudar(ouvinte)
    parar()
    janela.dispatchEvent(pedido())
    expect(ouvinte).not.toHaveBeenCalled()
  })
})
