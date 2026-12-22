import { describe, expect, test } from 'vitest'
import { aprovaPorCliente, documentosDaAprovacao, podeAprovar, saiAprovado } from './aprovacao'

// Os mesmos casos de AprovacaoTest, no back-end
const SITUACOES = ['AGUARDANDO', 'APROVADO', 'BLOQUEADO']

describe('aprovacao', () => {
  test('o cadastro do cliente é aprovado só nos modos por cliente e misto', () => {
    expect(aprovaPorCliente('POR_CLIENTE')).toBe(true)
    expect(aprovaPorCliente('MISTO')).toBe(true)
    expect(aprovaPorCliente('POR_PEDIDO')).toBe(false)
    expect(aprovaPorCliente(undefined)).toBe(false) // locadora ainda carregando
  })

  test('por pedido nunca sai aprovado', () => {
    for (const situacao of SITUACOES) {
      expect(saiAprovado('POR_PEDIDO', situacao, false)).toBe(false)
      expect(saiAprovado('POR_PEDIDO', situacao, true)).toBe(false)
    }
  })

  test('por cliente sai aprovado só com cliente aprovado', () => {
    expect(saiAprovado('POR_CLIENTE', 'APROVADO', false)).toBe(true)
    expect(saiAprovado('POR_CLIENTE', 'APROVADO', true)).toBe(true)
    expect(saiAprovado('POR_CLIENTE', 'AGUARDANDO', false)).toBe(false)
    expect(saiAprovado('POR_CLIENTE', 'BLOQUEADO', false)).toBe(false)
  })

  test('misto respeita a aprovação própria do carro', () => {
    expect(saiAprovado('MISTO', 'APROVADO', false)).toBe(true)
    expect(saiAprovado('MISTO', 'APROVADO', true)).toBe(false)
    expect(saiAprovado('MISTO', 'AGUARDANDO', false)).toBe(false)
    expect(saiAprovado('MISTO', 'BLOQUEADO', false)).toBe(false)
  })

  test('cliente sem login conta como aguardando', () => {
    expect(saiAprovado('POR_CLIENTE', null, false)).toBe(false)
    expect(saiAprovado('MISTO', undefined, false)).toBe(false)
  })

  test('podeAprovar: carro que não pede documento libera', () => {
    expect(podeAprovar([], [])).toBe(true)
    expect(podeAprovar(null, undefined)).toBe(true)
  })

  test('podeAprovar: com algum documento faltando, não libera', () => {
    expect(podeAprovar(['CNH', 'COMPROVANTE_RESIDENCIA'], [])).toBe(false)
    expect(podeAprovar(['CNH', 'COMPROVANTE_RESIDENCIA'], ['CNH'])).toBe(false)
    expect(podeAprovar(['CNH', 'CAUCAO'], ['CAUCAO'])).toBe(false)
  })

  test('podeAprovar: com todos marcados, libera', () => {
    expect(podeAprovar(['CNH', 'COMPROVANTE_RESIDENCIA'], ['COMPROVANTE_RESIDENCIA', 'CNH'])).toBe(true)
    expect(podeAprovar(['CNH', 'COMPROVANTE_RENDA', 'CAUCAO', 'OUTRO'], ['CNH', 'COMPROVANTE_RENDA', 'CAUCAO', 'OUTRO'])).toBe(true)
  })

  test('podeAprovar: código desconhecido não trava a aprovação', () => {
    expect(podeAprovar(['CNH', 'NOVO'], ['CNH'])).toBe(true)
  })

  test('documentosDaAprovacao: uma caixa por documento, na ordem fixa', () => {
    expect(documentosDaAprovacao(['OUTRO', 'CNH', 'CAUCAO']).map((d) => d.rotulo)).toEqual([
      'CNH recebida',
      'Caução combinada',
      'Outro documento recebido',
    ])
    expect(documentosDaAprovacao(['COMPROVANTE_RESIDENCIA', 'COMPROVANTE_RENDA']).map((d) => d.rotulo)).toEqual([
      'Comprovante de residência recebido',
      'Comprovante de renda recebido',
    ])
    expect(documentosDaAprovacao(undefined)).toEqual([])
  })
})
