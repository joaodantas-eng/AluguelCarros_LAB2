import { describe, expect, it } from 'vitest'
import { deveMostrar, passosDoCartao, textoDoProgresso } from './primeirosPassos'

const chaves = ['LOGO', 'WHATSAPP', 'PRIMEIRO_CARRO', 'FOTOS', 'CONFIGURACOES']

function dados(feitosPorChave = {}, extra = {}) {
  const passos = chaves.map((chave) => ({ chave, feito: Boolean(feitosPorChave[chave]) }))
  const feitos = passos.filter((p) => p.feito).length
  return { passos, feitos, total: 5, oculto: false, ...extra }
}

describe('passosDoCartao', () => {
  it('cada chave tem o texto e o link certos', () => {
    const lista = passosDoCartao(dados())
    expect(lista.map((p) => [p.chave, p.texto, p.link])).toEqual([
      ['LOGO', 'Envie o logo', '/equipe/locadora'],
      ['WHATSAPP', 'Cadastre o WhatsApp', '/equipe/locadora'],
      ['PRIMEIRO_CARRO', 'Cadastre o primeiro carro', '/equipe/frota'],
      ['FOTOS', 'Coloque fotos em um carro', '/equipe/frota'],
      ['CONFIGURACOES', 'Revise o contrato e as regras do aluguel', '/equipe/locadora'],
    ])
  })

  it('mantém o estado de cada passo', () => {
    const lista = passosDoCartao(dados({ LOGO: true, FOTOS: true }))
    expect(lista.map((p) => p.feito)).toEqual([true, false, false, true, false])
  })

  it('ignora chave desconhecida', () => {
    const d = dados()
    d.passos.push({ chave: 'OUTRA', feito: false })
    expect(passosDoCartao(d)).toHaveLength(5)
  })
})

describe('textoDoProgresso', () => {
  it('escreve "N de M feitos"', () => {
    expect(textoDoProgresso(3, 5)).toBe('3 de 5 feitos')
    expect(textoDoProgresso(0, 5)).toBe('0 de 5 feitos')
  })

  it('no singular com 1 feito', () => {
    expect(textoDoProgresso(1, 5)).toBe('1 de 5 feito')
  })
})

describe('deveMostrar', () => {
  it('mostra quando falta passo e não foi escondido', () => {
    expect(deveMostrar(dados({ LOGO: true }))).toBe(true)
  })

  it('some quando os 5 estão feitos', () => {
    const tudo = Object.fromEntries(chaves.map((c) => [c, true]))
    expect(deveMostrar(dados(tudo))).toBe(false)
  })

  it('some quando o dono escondeu', () => {
    expect(deveMostrar(dados({}, { oculto: true }))).toBe(false)
  })

  it('sem dados não mostra', () => {
    expect(deveMostrar(null)).toBe(false)
  })
})
