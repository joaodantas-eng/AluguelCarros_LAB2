import { describe, expect, test } from 'vitest'
import {
  descontosDoFormulario,
  descontosParaFormulario,
  erroDasRegras,
  erroDosDescontos,
  frasesDasRegras,
  regrasDoFormulario,
  regrasParaFormulario,
} from './regras'

const completas = {
  combustivel: 'MESMO_NIVEL',
  kmLivre: false,
  kmLimiteDia: 200,
  valorKmExcedente: 0.8,
  franquiaSeguro: 2000,
  taxaAtrasoHora: 25,
}

describe('frasesDasRegras', () => {
  test('as frases da decisão, na ordem', () => {
    expect(frasesDasRegras(completas)).toEqual([
      'Devolva com o mesmo nível de combustível',
      'Até 200 km por dia; acima disso, R$ 0,80 por km',
      'Franquia do seguro: R$ 2.000,00',
      'Atraso: R$ 25,00 por hora',
    ])
  })

  test('tanque cheio e km livre', () => {
    expect(frasesDasRegras({ combustivel: 'TANQUE_CHEIO', kmLivre: true })).toEqual([
      'Devolva com o tanque cheio',
      'Quilometragem livre',
    ])
  })

  test('regra sem valor não aparece', () => {
    expect(frasesDasRegras({ combustivel: 'SEM_REGRA', kmLivre: true, franquiaSeguro: null, taxaAtrasoHora: null }))
      .toEqual(['Quilometragem livre'])
  })

  test('zero ainda é valor', () => {
    expect(frasesDasRegras({ combustivel: 'SEM_REGRA', kmLivre: true, franquiaSeguro: 0 })).toEqual([
      'Quilometragem livre',
      'Franquia do seguro: R$ 0,00',
    ])
  })

  test('sem regras (resposta antiga), nada', () => {
    expect(frasesDasRegras(null)).toEqual([])
    expect(frasesDasRegras(undefined)).toEqual([])
  })
})

describe('formulário das regras', () => {
  test('regrasParaFormulario põe texto nos campos e o padrão quando falta', () => {
    expect(regrasParaFormulario(completas)).toEqual({
      combustivel: 'MESMO_NIVEL',
      kmLivre: false,
      kmLimiteDia: '200',
      valorKmExcedente: '0.8',
      franquiaSeguro: '2000',
      taxaAtrasoHora: '25',
    })
    expect(regrasParaFormulario(null)).toEqual({
      combustivel: 'MESMO_NIVEL',
      kmLivre: true,
      kmLimiteDia: '',
      valorKmExcedente: '',
      franquiaSeguro: '',
      taxaAtrasoHora: '',
    })
  })

  test('regrasDoFormulario manda números e nulo no vazio; km livre não manda limite', () => {
    expect(regrasDoFormulario(regrasParaFormulario(completas))).toEqual(completas)
    expect(
      regrasDoFormulario({ combustivel: 'SEM_REGRA', kmLivre: true, kmLimiteDia: '300', valorKmExcedente: '1', franquiaSeguro: '', taxaAtrasoHora: ' ' }),
    ).toEqual({
      combustivel: 'SEM_REGRA',
      kmLivre: true,
      kmLimiteDia: null,
      valorKmExcedente: null,
      franquiaSeguro: null,
      taxaAtrasoHora: null,
    })
  })

  test('erroDasRegras: limite de 50 a 2000 e valores sem negativo', () => {
    const base = regrasParaFormulario(completas)
    expect(erroDasRegras(base)).toBeNull()
    expect(erroDasRegras({ ...base, kmLimiteDia: '49' })).toBe('O limite de km por dia deve ficar entre 50 e 2000')
    expect(erroDasRegras({ ...base, kmLimiteDia: '2001' })).toBe('O limite de km por dia deve ficar entre 50 e 2000')
    expect(erroDasRegras({ ...base, kmLimiteDia: '50' })).toBeNull()
    expect(erroDasRegras({ ...base, kmLimiteDia: '2000' })).toBeNull()
    expect(erroDasRegras({ ...base, kmLimiteDia: '' })).toBe('Informe o limite de km por dia')
    expect(erroDasRegras({ ...base, valorKmExcedente: '' })).toBe('Informe o valor por km excedente')
    expect(erroDasRegras({ ...base, valorKmExcedente: '-1' })).toBe('O valor por km excedente não pode ser negativo')
    expect(erroDasRegras({ ...base, franquiaSeguro: '-1' })).toBe('A franquia do seguro não pode ser negativa')
    expect(erroDasRegras({ ...base, taxaAtrasoHora: '-0.5' })).toBe('A taxa por hora de atraso não pode ser negativa')
    // Com km livre, o limite não importa
    expect(erroDasRegras({ ...base, kmLivre: true, kmLimiteDia: '1' })).toBeNull()
  })
})

describe('descontos por período', () => {
  test('da resposta para o formulário e de volta; vazio é sem desconto', () => {
    expect(descontosParaFormulario({ descontoSemanaPct: 10, descontoMesPct: null })).toEqual({ semana: '10', mes: '' })
    expect(descontosDoFormulario({ semana: '10', mes: '' })).toEqual({ descontoSemanaPct: 10, descontoMesPct: null })
    expect(descontosDoFormulario({ semana: ' ', mes: '0' })).toEqual({ descontoSemanaPct: null, descontoMesPct: 0 })
  })

  test('cada desconto fica entre 0 e 50, inteiro', () => {
    expect(erroDosDescontos({ semana: '10', mes: '50' })).toBeNull()
    expect(erroDosDescontos({ semana: '', mes: '' })).toBeNull()
    expect(erroDosDescontos({ semana: '51', mes: '' })).toBe('O desconto deve ficar entre 0 e 50%')
    expect(erroDosDescontos({ semana: '', mes: '-1' })).toBe('O desconto deve ficar entre 0 e 50%')
    expect(erroDosDescontos({ semana: '7.5', mes: '' })).toBe('O desconto deve ficar entre 0 e 50%')
  })
})

describe('tamanho dos valores das regras', () => {
  const base = { combustivel: 'MESMO_NIVEL', kmLivre: true, kmLimiteDia: '', valorKmExcedente: '', franquiaSeguro: '', taxaAtrasoHora: '' }

  test('valor acima de R$ 99.999.999,99 ou com mais de 2 casas é barrado antes de enviar', () => {
    expect(erroDasRegras({ ...base, franquiaSeguro: '123456789' })).toBe(
      'A franquia do seguro pode ir até R$ 99.999.999,99, com no máximo 2 casas decimais',
    )
    expect(erroDasRegras({ ...base, taxaAtrasoHora: '1.005' })).toBe(
      'A taxa por hora de atraso pode ir até R$ 99.999.999,99, com no máximo 2 casas decimais',
    )
    expect(erroDasRegras({ ...base, kmLivre: false, kmLimiteDia: '200', valorKmExcedente: '100000000' })).toBe(
      'O valor por km excedente pode ir até R$ 99.999.999,99, com no máximo 2 casas decimais',
    )
  })

  test('o maior valor e 2 casas passam', () => {
    expect(erroDasRegras({ ...base, franquiaSeguro: '99999999.99', taxaAtrasoHora: '0.29' })).toBeNull()
    expect(erroDasRegras({ ...base, kmLivre: false, kmLimiteDia: '200', valorKmExcedente: '0.8' })).toBeNull()
  })
})
