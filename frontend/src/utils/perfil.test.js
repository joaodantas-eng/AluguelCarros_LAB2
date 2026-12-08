import { describe, expect, it } from 'vitest'
import { corpoDaTrocaDeSenha, corpoDosDados } from './perfil'

describe('corpoDosDados', () => {
  it('manda o nome e o celular editados, sem trocar a senha', () => {
    expect(corpoDosDados({ nome: 'Ana Souza', celular: '(31) 98888-7777' })).toEqual({
      nome: 'Ana Souza',
      celular: '(31) 98888-7777',
      senhaNova: '',
    })
  })
})

describe('corpoDaTrocaDeSenha', () => {
  it('manda o nome e o celular já salvos, não os editados e não salvos', () => {
    const salvo = { nome: 'Ana Souza', celular: '31988887777' }
    expect(corpoDaTrocaDeSenha(salvo, 'novaSenha1')).toEqual({
      nome: 'Ana Souza',
      celular: '31988887777',
      senhaNova: 'novaSenha1',
    })
  })
})
