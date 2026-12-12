import { describe, expect, it } from 'vitest'
import { SessaoVencida, ehSessaoVencida, enderecoDeEntrada, recusaDaSessao, slugDoCaminho } from './sessao'

const CLIENTE = { token: 't', nome: 'Ana', perfil: 'CLIENTE', slug: 'estrela' }
const DONO = { token: 't', nome: 'Beto', perfil: 'DONO', slug: 'estrela' }

describe('enderecoDeEntrada', () => {
  it('cliente volta para a mesma tela da locadora depois de entrar', () => {
    expect(enderecoDeEntrada(CLIENTE, '/l/estrela/alugueis')).toBe('/l/estrela/entrar?volta=%2Fl%2Festrela%2Falugueis')
    expect(enderecoDeEntrada(CLIENTE, '/l/estrela/pedido/7/contrato?x=1')).toBe(
      '/l/estrela/entrar?volta=' + encodeURIComponent('/l/estrela/pedido/7/contrato?x=1'),
    )
  })

  it('equipe volta para a mesma tela da equipe depois de entrar', () => {
    expect(enderecoDeEntrada(DONO, '/equipe/frota')).toBe('/equipe/entrar?volta=%2Fequipe%2Ffrota')
    expect(enderecoDeEntrada({ ...DONO, perfil: 'ATENDENTE' }, '/equipe/pedidos?busca=12')).toBe(
      '/equipe/entrar?volta=' + encodeURIComponent('/equipe/pedidos?busca=12'),
    )
  })

  it('recusa volta externa, de outra área ou de outra locadora', () => {
    expect(enderecoDeEntrada(CLIENTE, 'https://exemplo.com')).toBe('/l/estrela/entrar')
    expect(enderecoDeEntrada(CLIENTE, '//evil.com/l/estrela/x')).toBe('/l/estrela/entrar')
    expect(enderecoDeEntrada(CLIENTE, '/l/outra/alugueis')).toBe('/l/estrela/entrar')
    expect(enderecoDeEntrada(CLIENTE, '/equipe/frota')).toBe('/l/estrela/entrar')
    expect(enderecoDeEntrada(DONO, '/l/estrela/alugueis')).toBe('/equipe/entrar')
    expect(enderecoDeEntrada(DONO, '//evil.com/equipe/x')).toBe('/equipe/entrar')
    expect(enderecoDeEntrada(DONO, '/equipe/../l/estrela')).toBe('/equipe/entrar')
  })

  it('não põe a própria entrada como volta', () => {
    expect(enderecoDeEntrada(CLIENTE, '/l/estrela/entrar')).toBe('/l/estrela/entrar')
    expect(enderecoDeEntrada(DONO, '/equipe/entrar')).toBe('/equipe/entrar')
  })

  it('sem sessão usa a locadora do caminho, ou o início', () => {
    expect(enderecoDeEntrada(null, '/l/estrela/perfil')).toBe('/l/estrela/entrar?volta=%2Fl%2Festrela%2Fperfil')
    expect(enderecoDeEntrada(null, '/')).toBe('/')
  })
})

describe('slugDoCaminho', () => {
  it('lê o slug da vitrine', () => {
    expect(slugDoCaminho('/l/estrela/alugueis')).toBe('estrela')
    expect(slugDoCaminho('/l/estrela')).toBe('estrela')
    expect(slugDoCaminho('/equipe/frota')).toBe(null)
  })
})

describe('recusaDaSessao', () => {
  it('401 com sessão: apaga a sessão e vai para a entrada dela, com volta', () => {
    expect(recusaDaSessao('/locadora/automoveis', 401, DONO, '/equipe/frota')).toEqual({
      destino: '/equipe/entrar?volta=%2Fequipe%2Ffrota',
      sair: true,
    })
    expect(recusaDaSessao('/cliente/pedidos', 401, CLIENTE, '/l/estrela/alugueis')).toEqual({
      destino: '/l/estrela/entrar?volta=%2Fl%2Festrela%2Falugueis',
      sair: true,
    })
  })

  it('token de cliente numa rota da equipe vai para a entrada da equipe, sem apagar a sessão', () => {
    expect(recusaDaSessao('/locadora/pedidos', 403, CLIENTE, '/equipe/pedidos')).toEqual({
      destino: '/equipe/entrar?volta=%2Fequipe%2Fpedidos',
      sair: false,
    })
    expect(recusaDaSessao('/locadora/pedidos', 401, null, '/equipe/pedidos').destino).toBe(
      '/equipe/entrar?volta=%2Fequipe%2Fpedidos',
    )
  })

  it('token da equipe numa rota do cliente vai para a entrada do cliente daquela locadora', () => {
    expect(recusaDaSessao('/cliente/pedidos', 403, DONO, '/l/sol/alugueis')).toEqual({
      destino: '/l/sol/entrar?volta=%2Fl%2Fsol%2Falugueis',
      sair: false,
    })
  })

  it('403 com a sessão certa e outros erros são erros comuns', () => {
    expect(recusaDaSessao('/locadora/relatorio', 403, { ...DONO, perfil: 'ATENDENTE' }, '/equipe/relatorio')).toBe(null)
    expect(recusaDaSessao('/locadora/pedidos', 400, DONO, '/equipe/pedidos')).toBe(null)
    expect(recusaDaSessao('/locadora/pedidos', 404, null, '/equipe/pedidos')).toBe(null)
  })
})

describe('SessaoVencida', () => {
  it('é reconhecida por ehSessaoVencida e outros erros não', () => {
    const erro = new SessaoVencida('/equipe/entrar')
    expect(ehSessaoVencida(erro)).toBe(true)
    expect(erro).toBeInstanceOf(Error)
    expect(erro.destino).toBe('/equipe/entrar')
    expect(ehSessaoVencida(new Error('x'))).toBe(false)
    expect(ehSessaoVencida(null)).toBe(false)
  })
})
