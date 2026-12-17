import { describe, expect, it } from 'vitest'
import { corpoDaExclusao, corpoDaTrocaDeSenha, corpoDosDados, pedeSenhaAtual } from './perfil'

describe('corpoDosDados', () => {
  it('manda o nome e o celular editados (só os dígitos), sem trocar a senha', () => {
    expect(corpoDosDados({ nome: 'Ana Souza', celular: '(31) 98888-7777' })).toEqual({
      nome: 'Ana Souza',
      celular: '31988887777',
      senhaNova: '',
    })
  })
})

describe('corpoDaTrocaDeSenha', () => {
  it('manda o nome e o celular já salvos, não os editados e não salvos', () => {
    const salvo = { nome: 'Ana Souza', celular: '31988887777' }
    expect(corpoDaTrocaDeSenha(salvo, 'segredo123', 'novaSenha1')).toEqual({
      nome: 'Ana Souza',
      celular: '31988887777',
      senhaAtual: 'segredo123',
      senhaNova: 'novaSenha1',
    })
  })
})

describe('pedeSenhaAtual', () => {
  it('só pede a senha atual quando há senha nova', () => {
    expect(pedeSenhaAtual('')).toBe(false)
    expect(pedeSenhaAtual('n')).toBe(true)
  })
})

describe('corpoDaExclusao', () => {
  it('leva a senha atual', () => {
    expect(corpoDaExclusao('segredo123')).toEqual({ senhaAtual: 'segredo123' })
  })
})
