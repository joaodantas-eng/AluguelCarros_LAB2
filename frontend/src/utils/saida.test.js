import { describe, expect, it } from 'vitest'
import { deveBloquear } from './saida'

const edicao = { pathname: '/equipe/frota/7', search: '' }

describe('deveBloquear', () => {
  it('sem mudança não pergunta', () => {
    expect(deveBloquear({ temMudanca: false, atual: edicao, proximo: { pathname: '/equipe/frota', search: '' } })).toBe(false)
  })

  it('com mudança, outra tela pergunta (aba do menu, voltar do navegador)', () => {
    expect(deveBloquear({ temMudanca: true, atual: edicao, proximo: { pathname: '/equipe/frota', search: '?pagina=2' } })).toBe(true)
    expect(deveBloquear({ temMudanca: true, atual: { pathname: '/equipe/locadora' }, proximo: { pathname: '/equipe/pedidos' } })).toBe(
      true,
    )
  })

  it('mesma rota com só os parâmetros diferentes não pergunta', () => {
    expect(deveBloquear({ temMudanca: true, atual: edicao, proximo: { pathname: '/equipe/frota/7', search: '?x=1' } })).toBe(false)
    expect(deveBloquear({ temMudanca: true, atual: edicao, proximo: { pathname: '/equipe/frota/7/', search: '' } })).toBe(false)
  })

  it('ir para a entrada (sair, sessão acabou) não pergunta', () => {
    expect(deveBloquear({ temMudanca: true, atual: edicao, proximo: { pathname: '/equipe/entrar', search: '?volta=x' } })).toBe(false)
    expect(deveBloquear({ temMudanca: true, atual: edicao, proximo: { pathname: '/l/estrela/entrar' } })).toBe(false)
    expect(deveBloquear({ temMudanca: true, atual: edicao, proximo: { pathname: '/l/estrela/entrar/x' } })).toBe(true)
  })

  it('sem destino não pergunta', () => {
    expect(deveBloquear({ temMudanca: true, atual: edicao, proximo: null })).toBe(false)
  })
})
