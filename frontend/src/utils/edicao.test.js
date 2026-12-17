import { describe, expect, it } from 'vitest'
import {
  abrirSecao,
  carroDaRota,
  erroDasRegrasComCampo,
  marcarSecao,
  secaoDoErro,
  SECOES_DA_LOCADORA,
  temMudanca,
} from './edicao'

describe('temMudanca', () => {
  const original = { nome: 'Estrela', intervalo: 0, itens: ['ar'], regras: { kmLivre: true, km: '' } }

  it('igual ao original não é mudança', () => {
    expect(temMudanca(original, { nome: 'Estrela', intervalo: 0, itens: ['ar'], regras: { kmLivre: true, km: '' } })).toBe(false)
  })

  it('mudar um campo é mudança; desfazer volta a não ser', () => {
    const mudado = { ...original, nome: 'Estrela Locadora' }
    expect(temMudanca(original, mudado)).toBe(true)
    expect(temMudanca(original, { ...mudado, nome: 'Estrela' })).toBe(false)
  })

  it('número digitado vale o mesmo que o número salvo', () => {
    expect(temMudanca(original, { ...original, intervalo: '0' })).toBe(false)
    expect(temMudanca({ lugares: 5 }, { lugares: '5' })).toBe(false)
    expect(temMudanca({ lugares: 5 }, { lugares: '6' })).toBe(true)
  })

  it('vazio e ausente são iguais', () => {
    expect(temMudanca({ caucao: null }, { caucao: '' })).toBe(false)
    expect(temMudanca({}, { observacao: '' })).toBe(false)
    expect(temMudanca({}, { observacao: 'x' })).toBe(true)
  })

  it('lista e objeto de dentro contam', () => {
    expect(temMudanca(original, { ...original, itens: ['ar', 'gps'] })).toBe(true)
    expect(temMudanca(original, { ...original, itens: [] })).toBe(true)
    expect(temMudanca(original, { ...original, regras: { kmLivre: false, km: '' } })).toBe(true)
  })

  it('espaços nas pontas não contam', () => {
    expect(temMudanca({ nome: 'Estrela' }, { nome: '  Estrela ' })).toBe(false)
    expect(temMudanca({ nome: 'Estrela' }, { nome: ' ' })).toBe(true)
    expect(temMudanca({ nome: '' }, { nome: '   ' })).toBe(false)
  })

  it('caixa marcada e desmarcada conta', () => {
    expect(temMudanca({ ar: false }, { ar: true })).toBe(true)
  })
})

describe('carroDaRota', () => {
  it('"novo" é o cadastro', () => {
    expect(carroDaRota('novo')).toEqual({ novo: true, id: null, valido: true })
  })

  it('número é o id do carro', () => {
    expect(carroDaRota('12')).toEqual({ novo: false, id: 12, valido: true })
  })

  it('outra coisa não é carro', () => {
    for (const ruim of ['abc', '0', '-3', '1.5', '12x', '']) {
      expect(carroDaRota(ruim).valido).toBe(false)
    }
  })
})

describe('seções da Locadora', () => {
  it('a primeira seção é Dados e marca', () => {
    expect(SECOES_DA_LOCADORA[0]).toBe('dados')
  })

  it('erro das regras ou dos descontos fica em Regras e preços', () => {
    expect(secaoDoErro({ erroRegras: 'Informe o limite de km por dia' })).toBe('regras')
    expect(secaoDoErro({ erroRegras: '' })).toBe(null)
    expect(secaoDoErro()).toBe(null)
  })

  it('abrir a seção do erro não fecha as outras', () => {
    expect(abrirSecao(['dados'], 'regras')).toEqual(['dados', 'regras'])
    const abertas = ['dados']
    expect(abrirSecao(abertas, 'dados')).toBe(abertas)
    expect(abrirSecao(abertas, null)).toBe(abertas)
  })

  it('marcar segue o que o details avisou', () => {
    expect(marcarSecao(['dados'], 'contrato', true)).toEqual(['dados', 'contrato'])
    expect(marcarSecao(['dados', 'contrato'], 'dados', false)).toEqual(['contrato'])
  })
})

describe('erroDasRegrasComCampo', () => {
  const regras = { combustivel: 'MESMO_NIVEL', kmLivre: false, kmLimiteDia: '200', valorKmExcedente: '0.8', franquiaSeguro: '', taxaAtrasoHora: '' }
  const descontos = { semana: '', mes: '' }

  it('tudo certo devolve null', () => {
    expect(erroDasRegrasComCampo(regras, descontos)).toBe(null)
  })

  it('aponta o campo da regra com erro e o id dele', () => {
    expect(erroDasRegrasComCampo({ ...regras, kmLimiteDia: '' }, descontos)).toEqual({
      secao: 'regras',
      campo: 'kmLimiteDia',
      id: 'regra-kmLimiteDia',
      mensagem: 'Informe o limite de km por dia',
    })
    expect(erroDasRegrasComCampo({ ...regras, kmLimiteDia: '20' }, descontos).campo).toBe('kmLimiteDia')
    expect(erroDasRegrasComCampo({ ...regras, valorKmExcedente: '-1' }, descontos).campo).toBe('valorKmExcedente')
    expect(erroDasRegrasComCampo({ ...regras, franquiaSeguro: '-1' }, descontos).campo).toBe('franquiaSeguro')
    expect(erroDasRegrasComCampo({ ...regras, taxaAtrasoHora: '1.005' }, descontos).campo).toBe('taxaAtrasoHora')
  })

  it('aponta o desconto com erro', () => {
    expect(erroDasRegrasComCampo(regras, { semana: '51', mes: '' })).toMatchObject({ campo: 'semana', id: 'regra-semana' })
    expect(erroDasRegrasComCampo(regras, { semana: '10', mes: '-1' })).toMatchObject({ campo: 'mes', id: 'regra-mes' })
    expect(erroDasRegrasComCampo(regras, { semana: '10', mes: '-1' }).mensagem).toBe('O desconto deve ficar entre 0 e 50%')
  })

  it('regra vem antes do desconto', () => {
    expect(erroDasRegrasComCampo({ ...regras, franquiaSeguro: '-1' }, { semana: '51', mes: '' }).campo).toBe('franquiaSeguro')
  })
})
