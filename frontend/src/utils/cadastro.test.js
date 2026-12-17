import { describe, expect, it } from 'vitest'
import { campoDoErro, corpoDoCadastro, erroDoCelular, errosDoCadastro } from './cadastro'

describe('corpoDoCadastro', () => {
  it('manda CPF e celular só com os dígitos', () => {
    expect(corpoDoCadastro({ nome: 'Ana', cpf: '529.982.247-25', celular: '(31) 98765-4321', senha: 'x' })).toEqual({
      nome: 'Ana',
      cpf: '52998224725',
      celular: '31987654321',
      senha: 'x',
    })
  })
})

describe('errosDoCadastro', () => {
  it('nada a apontar com CPF de 11 e celular de 10 ou 11 dígitos', () => {
    expect(errosDoCadastro({ cpf: '529.982.247-25', celular: '(31) 98765-4321' })).toEqual({})
    expect(errosDoCadastro({ cpf: '52998224725', celular: '3133334444' })).toEqual({})
  })

  it('aponta o CPF e o celular incompletos', () => {
    expect(errosDoCadastro({ cpf: '529.982', celular: '(31) 9876' })).toEqual({
      cpf: 'O CPF tem 11 números.',
      celular: 'Digite o DDD e o número (10 ou 11 números).',
    })
  })
})

describe('campoDoErro', () => {
  it('liga a mensagem da API ao campo', () => {
    expect(campoDoErro('Confira o CPF: os números não formam um CPF válido.')).toBe('cpf')
    expect(campoDoErro('Já existe uma conta com este CPF')).toBe('cpf')
    expect(campoDoErro('Celular deve ter DDD e número (10 ou 11 dígitos)')).toBe('celular')
    expect(campoDoErro('A senha precisa ter pelo menos 6 caracteres')).toBe('senha')
    expect(campoDoErro('O nome pode ter no máximo 255 caracteres')).toBe('nome')
  })

  it('mensagem que não é de um campo fica sem campo', () => {
    expect(campoDoErro('Muitos cadastros feitos daqui em pouco tempo. Tente de novo daqui a uma hora.')).toBe(null)
    expect(campoDoErro(undefined)).toBe(null)
  })
})

describe('erroDoCelular', () => {
  it('aceita 10 ou 11 dígitos e recusa o resto', () => {
    expect(erroDoCelular('(31) 98765-4321')).toBe(null)
    expect(erroDoCelular('(31) 3333-4444')).toBe(null)
    expect(erroDoCelular('(31) 9876')).toBe('Digite o DDD e o número (10 ou 11 números).')
    expect(erroDoCelular('')).toBe('Digite o DDD e o número (10 ou 11 números).')
  })
})
