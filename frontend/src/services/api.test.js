import { afterEach, beforeEach, describe, expect, test, vi } from 'vitest'
import { atualizarPerfil, trocarSenhaDaConta, sair, sessaoSalva } from './api'

// Ambiente de teste sem navegador: um localStorage de mentira
function falsoLocalStorage(inicial) {
  const dados = { ...inicial }
  return new Proxy(
    {
      getItem: (c) => (c in dados ? dados[c] : null),
      setItem: (c, v) => {
        dados[c] = String(v)
      },
      removeItem: (c) => {
        delete dados[c]
      },
    },
    {
      ownKeys: () => Object.keys(dados),
      getOwnPropertyDescriptor: (_, c) => (c in dados ? { enumerable: true, configurable: true, value: dados[c] } : undefined),
      get: (alvo, c) => (c in alvo ? alvo[c] : dados[c]),
    },
  )
}

describe('sair', () => {
  beforeEach(() => {
    vi.stubGlobal(
      'localStorage',
      falsoLocalStorage({
        sessao: '{"token":"x"}',
        'alugacar.contrato.estrela.7': '{"endereco":"Rua A, 100"}',
        'alugacar.contrato.estrela.9': '{"endereco":"Rua B, 200"}',
        outra: 'fica',
      }),
    )
  })
  afterEach(() => vi.unstubAllGlobals())

  test('apaga a sessão e todas as chaves de contrato lembradas, e só elas', () => {
    sair()
    expect(Object.keys(localStorage)).toEqual(['outra'])
  })
})

describe('atualizarPerfil', () => {
  const SESSAO = { token: 'antigo', nome: 'Ana', perfil: 'CLIENTE', slug: 'estrela' }

  function responder(corpo) {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () => ({ ok: true, status: 200, json: async () => corpo })),
    )
  }

  beforeEach(() => {
    vi.stubGlobal('localStorage', falsoLocalStorage({ sessao: JSON.stringify(SESSAO) }))
  })
  afterEach(() => vi.unstubAllGlobals())

  test('depois da troca de senha guarda o token novo e mantém o resto da sessão', async () => {
    responder({ nome: 'Ana', cpf: '1', celular: '2', situacao: 'APROVADO', token: 'novo' })
    await atualizarPerfil({ nome: 'Ana', celular: '2', senhaNova: 'outra123' })
    expect(sessaoSalva()).toEqual({ ...SESSAO, token: 'novo' })
    expect(fetch.mock.calls[0][1].headers.Authorization).toBe('Bearer antigo')
  })

  test('sem troca de senha a sessão fica como estava', async () => {
    responder({ nome: 'Ana', cpf: '1', celular: '2', situacao: 'APROVADO' })
    await atualizarPerfil({ nome: 'Ana', celular: '2', senhaNova: '' })
    expect(sessaoSalva()).toEqual(SESSAO)
  })
})

describe('trocarSenhaDaConta', () => {
  const SESSAO = { token: 'antigo', nome: 'Beto', perfil: 'ATENDENTE', slug: 'estrela' }

  beforeEach(() => {
    vi.stubGlobal('localStorage', falsoLocalStorage({ sessao: JSON.stringify(SESSAO) }))
    vi.stubGlobal(
      'fetch',
      vi.fn(async () => ({ ok: true, status: 200, json: async () => ({ token: 'novo' }) })),
    )
  })
  afterEach(() => vi.unstubAllGlobals())

  test('manda as duas senhas com o token antigo e guarda o token novo na sessão', async () => {
    await trocarSenhaDaConta({ senhaAtual: 'a', senhaNova: 'b12345' })
    expect(fetch.mock.calls[0][0]).toBe('/api/locadora/conta/senha')
    expect(fetch.mock.calls[0][1].method).toBe('PUT')
    expect(fetch.mock.calls[0][1].headers.Authorization).toBe('Bearer antigo')
    expect(sessaoSalva()).toEqual({ ...SESSAO, token: 'novo' })
  })
})
