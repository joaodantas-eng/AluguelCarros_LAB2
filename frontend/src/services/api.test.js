import { afterEach, beforeEach, describe, expect, test, vi } from 'vitest'
import { sair } from './api'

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
