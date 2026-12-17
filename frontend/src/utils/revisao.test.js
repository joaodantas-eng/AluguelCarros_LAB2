import { describe, expect, it } from 'vitest'
import { chaveDoRascunho, lerRascunho, motivoParaNaoEnviar, rascunhoParaGuardar } from './revisao'

describe('rascunho da revisão', () => {
  it('a chave separa locadora e carro', () => {
    expect(chaveDoRascunho('estrela', 7)).toBe('ac-revisao:estrela:7')
    expect(chaveDoRascunho('estrela', 8)).not.toBe(chaveDoRascunho('estrela', 7))
  })

  it('nunca guarda a senha', () => {
    const texto = rascunhoParaGuardar({
      dados: { nome: 'Ana', cpf: '529.982.247-25', celular: '(31) 98765-4321', senha: 'segredo1' },
      escolhidos: [3],
      aceitou: true,
    })
    expect(texto).not.toContain('segredo1')
    expect(JSON.parse(texto).dados).not.toHaveProperty('senha')
  })

  it('lê de volta o que guardou, com a senha vazia', () => {
    const texto = rascunhoParaGuardar({
      dados: { nome: 'Ana', cpf: '529.982', celular: '(31) 9', senha: 'x' },
      escolhidos: [3, 5],
      aceitou: false,
    })
    expect(lerRascunho(texto)).toEqual({
      dados: { nome: 'Ana', cpf: '529.982', celular: '(31) 9', senha: '' },
      escolhidos: [3, 5],
      aceitou: false,
    })
  })

  it('texto vazio ou estragado volta null; campos estranhos viram vazios', () => {
    expect(lerRascunho(null)).toBe(null)
    expect(lerRascunho('{quebrado')).toBe(null)
    expect(lerRascunho('42')).toBe(null)
    expect(lerRascunho('{"dados":{"nome":5},"escolhidos":["a",2],"aceitou":"sim"}')).toEqual({
      dados: { nome: '', cpf: '', celular: '', senha: '' },
      escolhidos: [2],
      aceitou: false,
    })
  })
})

describe('motivoParaNaoEnviar', () => {
  const pronto = { conferido: true, livre: true, precisaAceite: true, aceitou: true }

  it('pode enviar', () => {
    expect(motivoParaNaoEnviar(pronto)).toBe(null)
    expect(motivoParaNaoEnviar({ ...pronto, precisaAceite: false, aceitou: false })).toBe(null)
  })

  it('sem o aceite das regras', () => {
    expect(motivoParaNaoEnviar({ ...pronto, aceitou: false })).toBe('Marque que leu e aceita as regras para enviar.')
  })

  it('carro ocupado e valores ainda sendo conferidos', () => {
    expect(motivoParaNaoEnviar({ ...pronto, livre: false })).toBe('Este carro não está livre nessas datas.')
    expect(motivoParaNaoEnviar({ ...pronto, conferido: false })).toBe('Conferindo os valores…')
  })
})
