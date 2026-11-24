import { describe, expect, test } from 'vitest'
import { saiAprovado } from './aprovacao'

// Os mesmos casos de AprovacaoTest, no back-end
const SITUACOES = ['AGUARDANDO', 'APROVADO', 'BLOQUEADO']

describe('aprovacao', () => {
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
})
