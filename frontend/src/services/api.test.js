import { afterEach, beforeEach, describe, expect, test, vi } from 'vitest'
import {
  apagarFotoVistoria,
  atualizarPerfil,
  automoveisDaLocadora,
  baixarMeuContrato,
  ehSessaoVencida,
  enviarFotoVistoria,
  fotoDaMinhaVistoria,
  fotoDaVistoria,
  fotoDoCarroDaEquipe,
  minhaVistoria,
  trocarSenhaDaConta,
  sair,
  sessaoSalva,
  vistoriaDoPedido,
} from './api'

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

describe('vistoria', () => {
  let chamadas

  beforeEach(() => {
    chamadas = []
    vi.stubGlobal('localStorage', falsoLocalStorage({ sessao: JSON.stringify({ token: 'tk', perfil: 'DONO' }) }))
    vi.stubGlobal(
      'fetch',
      vi.fn(async (url, opcoes) => {
        chamadas.push({ url, opcoes })
        return {
          ok: true,
          status: opcoes.method === 'DELETE' ? 204 : 200,
          json: async () => ({ id: 5 }),
          blob: async () => new Blob(['img'], { type: 'image/jpeg' }),
        }
      }),
    )
  })
  afterEach(() => vi.unstubAllGlobals())

  test('envia a foto em multipart, com o arquivo e o momento, e o token', async () => {
    const arquivo = new Blob(['x'], { type: 'image/jpeg' })
    await enviarFotoVistoria(7, 'DEVOLUCAO', arquivo)
    const { url, opcoes } = chamadas[0]
    expect(url).toBe('/api/locadora/pedidos/7/vistoria')
    expect(opcoes.method).toBe('POST')
    expect(opcoes.body).toBeInstanceOf(FormData)
    expect(opcoes.body.get('momento')).toBe('DEVOLUCAO')
    expect(opcoes.body.get('arquivo')).toBeInstanceOf(Blob)
    expect(opcoes.headers.Authorization).toBe('Bearer tk')
    expect(opcoes.headers['Content-Type']).toBeUndefined()
  })

  test('as fotos vêm como Blob, com o token, na rota da equipe e na do cliente', async () => {
    const daEquipe = await fotoDaVistoria(7, 3)
    const doCliente = await fotoDaMinhaVistoria(7, 3)
    expect(daEquipe).toBeInstanceOf(Blob)
    expect(doCliente).toBeInstanceOf(Blob)
    expect(chamadas.map((c) => c.url)).toEqual(['/api/locadora/pedidos/7/vistoria/3', '/api/cliente/pedidos/7/vistoria/3'])
    expect(chamadas.every((c) => c.opcoes.headers.Authorization === 'Bearer tk')).toBe(true)
  })

  test('a foto do carro na equipe vem como Blob, com o token, pela rota da locadora', async () => {
    const foto = await fotoDoCarroDaEquipe(12, 40)
    expect(foto).toBeInstanceOf(Blob)
    expect(chamadas[0].url).toBe('/api/locadora/automoveis/12/fotos/40')
    expect(chamadas[0].opcoes.method).toBe('GET')
    expect(chamadas[0].opcoes.headers.Authorization).toBe('Bearer tk')
  })

  test('listar e apagar usam as rotas certas', async () => {
    await vistoriaDoPedido(7)
    await minhaVistoria(7)
    await apagarFotoVistoria(7, 3)
    expect(chamadas.map((c) => c.opcoes.method + ' ' + c.url)).toEqual([
      'GET /api/locadora/pedidos/7/vistoria',
      'GET /api/cliente/pedidos/7/vistoria',
      'DELETE /api/locadora/pedidos/7/vistoria/3',
    ])
  })
})

describe('sessão vencida', () => {
  let destinos

  function responder(status) {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () => ({ ok: false, status, json: async () => ({ mensagem: 'Acesso negado' }) })),
    )
  }

  function naTela(caminho, search = '') {
    destinos = []
    vi.stubGlobal('window', { location: { pathname: caminho, search, assign: (d) => destinos.push(d) } })
  }

  afterEach(() => vi.unstubAllGlobals())

  test('401 com sessão: apaga a sessão, vai para a entrada com volta e lança SessaoVencida', async () => {
    vi.stubGlobal('localStorage', falsoLocalStorage({ sessao: JSON.stringify({ token: 'x', perfil: 'DONO', slug: 'estrela' }) }))
    naTela('/equipe/frota', '?pagina=2')
    responder(401)
    const erro = await automoveisDaLocadora().catch((e) => e)
    expect(ehSessaoVencida(erro)).toBe(true)
    expect(destinos).toEqual(['/equipe/entrar?volta=' + encodeURIComponent('/equipe/frota?pagina=2')])
    expect(sessaoSalva()).toBe(null)
  })

  test('arquivo também lança SessaoVencida em vez de devolver vazio', async () => {
    vi.stubGlobal('localStorage', falsoLocalStorage({ sessao: JSON.stringify({ token: 'x', perfil: 'CLIENTE', slug: 'estrela' }) }))
    naTela('/l/estrela/alugueis')
    responder(401)
    const erro = await baixarMeuContrato(7).catch((e) => e)
    expect(ehSessaoVencida(erro)).toBe(true)
    expect(destinos).toEqual(['/l/estrela/entrar?volta=' + encodeURIComponent('/l/estrela/alugueis')])
  })

  test('403 com token de cliente numa rota da equipe vai para a entrada da equipe e mantém a sessão', async () => {
    const sessao = { token: 'x', perfil: 'CLIENTE', slug: 'estrela' }
    vi.stubGlobal('localStorage', falsoLocalStorage({ sessao: JSON.stringify(sessao) }))
    naTela('/equipe/pedidos')
    responder(403)
    const erro = await automoveisDaLocadora().catch((e) => e)
    expect(ehSessaoVencida(erro)).toBe(true)
    expect(destinos).toEqual(['/equipe/entrar?volta=%2Fequipe%2Fpedidos'])
    expect(sessaoSalva()).toEqual(sessao)
  })

  test('403 com a sessão certa é um erro comum, com a mensagem do servidor', async () => {
    vi.stubGlobal('localStorage', falsoLocalStorage({ sessao: JSON.stringify({ token: 'x', perfil: 'ATENDENTE', slug: 'estrela' }) }))
    naTela('/equipe/relatorio')
    responder(403)
    const erro = await automoveisDaLocadora().catch((e) => e)
    expect(ehSessaoVencida(erro)).toBe(false)
    expect(erro.message).toBe('Acesso negado')
    expect(destinos).toEqual([])
  })
})
