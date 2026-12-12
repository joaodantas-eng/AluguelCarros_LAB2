import { describe, expect, test } from 'vitest'
import { lerReais } from './dinheiro'
import {
  adicionalDoFormulario,
  adicionalParaFormulario,
  alternarAdicional,
  corpoDoAdicional,
  comAdicionais,
  erroDoAdicional,
  MAXIMO_ADICIONAIS,
  podeCriarAdicional,
  rotuloDoAdicional,
  valorDoAdicional,
} from './adicionais'

// O formato brasileiro do navegador usa espaço sem quebra depois do "R$"
const nbsp = (texto) => texto.replaceAll('R$ ', 'R$ ')

const CADEIRINHA = { id: 1, nome: 'Cadeirinha infantil', valor: 15, cobranca: 'POR_DIA' }
const MOTORISTA = { id: 2, nome: 'Motorista extra', valor: 50, cobranca: 'POR_ALUGUEL' }

describe('adicionais', () => {
  test('rótulo da caixa: nome, valor com centavos e a cobrança', () => {
    expect(nbsp(rotuloDoAdicional(CADEIRINHA))).toBe('Cadeirinha infantil · R$ 15,00 por dia')
    expect(nbsp(rotuloDoAdicional(MOTORISTA))).toBe('Motorista extra · R$ 50,00 por aluguel')
  })

  test('valor no aluguel: valor × diárias (por dia) ou o valor uma vez (por aluguel), em centavos', () => {
    expect(valorDoAdicional(CADEIRINHA, 5)).toBe(75)
    expect(valorDoAdicional(MOTORISTA, 5)).toBe(50)
    expect(valorDoAdicional({ valor: 0.1, cobranca: 'POR_DIA' }, 3)).toBe(0.3)
    expect(valorDoAdicional({ valor: 9999.99, cobranca: 'POR_DIA' }, 3)).toBe(29999.97)
  })

  test('marcar e desmarcar um adicional', () => {
    expect(alternarAdicional([], 1)).toEqual([1])
    expect(alternarAdicional([1, 2], 1)).toEqual([2])
    expect(alternarAdicional([2], 1)).toEqual([2, 1])
  })

  test('o carro com os escolhidos: as linhas na ordem da locadora e o total como o back-end grava', () => {
    // 7 × 129 = 903; 10% = 90,30 → 812,70 da vitrine; + 7 × 15 + 50 = 155 → 967,70 (o desconto não vale para os adicionais)
    const carro = { quantidadeDiarias: 7, valorTotal: 812.7, adicionais: [CADEIRINHA, MOTORISTA] }
    expect(comAdicionais(carro, [2, 1])).toEqual({
      ...carro,
      adicionais: [
        { nome: 'Cadeirinha infantil', valorTotal: 105 },
        { nome: 'Motorista extra', valorTotal: 50 },
      ],
      valorAdicionais: 155,
      valorTotal: 967.7,
    })
  })

  test('sem escolha (ou id que não está mais na lista) o carro fica como veio', () => {
    const carro = { quantidadeDiarias: 2, valorTotal: 438, adicionais: [CADEIRINHA] }
    expect(comAdicionais(carro, [])).toEqual({ ...carro, adicionais: [], valorAdicionais: 0, valorTotal: 438 })
    expect(comAdicionais(carro, [99]).valorTotal).toBe(438)
    expect(comAdicionais({ quantidadeDiarias: 2, valorTotal: 438 }, [1]).valorTotal).toBe(438)
  })

  test('erros do formulário, com as mesmas mensagens do back-end', () => {
    const certo = { nome: 'Cadeirinha', valor: '15', cobranca: 'POR_DIA' }
    expect(erroDoAdicional(certo)).toBeNull()
    expect(erroDoAdicional({ ...certo, nome: ' A ' })).toBe('O nome do adicional precisa ter de 2 a 40 caracteres')
    expect(erroDoAdicional({ ...certo, nome: 'x'.repeat(41) })).toBe('O nome do adicional precisa ter de 2 a 40 caracteres')
    expect(erroDoAdicional({ ...certo, valor: '' })).toBe('O valor vai de R$ 0,01 a R$ 9.999,99')
    expect(erroDoAdicional({ ...certo, valor: '0' })).toBe('O valor vai de R$ 0,01 a R$ 9.999,99')
    expect(erroDoAdicional({ ...certo, valor: '10000' })).toBe('O valor vai de R$ 0,01 a R$ 9.999,99')
    expect(erroDoAdicional({ ...certo, valor: '1,001' })).toBe('O valor vai de R$ 0,01 a R$ 9.999,99')
    expect(erroDoAdicional({ ...certo, valor: '9999,99' })).toBeNull()
    expect(erroDoAdicional({ ...certo, valor: '9.999,99' })).toBeNull()
    expect(erroDoAdicional({ ...certo, valor: '1.000,00' })).toBeNull()
    expect(erroDoAdicional({ ...certo, valor: '15.5' })).toBeNull()
    expect(erroDoAdicional({ ...certo, valor: '10.000,00' })).toBe('O valor vai de R$ 0,01 a R$ 9.999,99')
    expect(erroDoAdicional({ ...certo, cobranca: '' })).toBe('Escolha se a cobrança é por dia ou por aluguel')
  })

  test('do formulário para o corpo do POST/PUT, e de volta', () => {
    expect(adicionalDoFormulario({ nome: '  Cadeirinha ', valor: '15,5', cobranca: 'POR_DIA', ativo: true })).toEqual({
      nome: 'Cadeirinha',
      valor: 15.5,
      cobranca: 'POR_DIA',
      ativo: true,
    })
    expect(adicionalDoFormulario({ nome: 'Entrega', valor: '1.000,00', cobranca: 'POR_ALUGUEL', ativo: true }).valor).toBe(1000)
    expect(adicionalParaFormulario({ id: 3, nome: 'GPS', valor: 5, cobranca: 'POR_DIA', ativo: false })).toEqual({
      nome: 'GPS',
      valor: '5',
      cobranca: 'POR_DIA',
      ativo: false,
    })
  })

  test('a locadora cadastra até 10, contando os inativos', () => {
    expect(MAXIMO_ADICIONAIS).toBe(10)
    const lista = (n, ativo = true) => Array.from({ length: n }, (_, i) => ({ id: i + 1, ativo }))
    expect(podeCriarAdicional([])).toBe(true)
    expect(podeCriarAdicional(lista(9))).toBe(true)
    expect(podeCriarAdicional(lista(10))).toBe(false)
    expect(podeCriarAdicional(lista(10, false))).toBe(false)
    expect(podeCriarAdicional(undefined)).toBe(true)
  })

  test('ativar ou desativar manda o valor como número, pela mesma conta do formulário', () => {
    const gps = { id: 3, nome: ' GPS ', valor: 1000.5, cobranca: 'POR_DIA', ativo: true }
    expect(corpoDoAdicional(gps, false)).toEqual({ nome: 'GPS', valor: 1000.5, cobranca: 'POR_DIA', ativo: false })
    expect(corpoDoAdicional({ ...gps, valor: 15, ativo: false }, true)).toEqual({
      nome: 'GPS', valor: 15, cobranca: 'POR_DIA', ativo: true,
    })
  })

  test('valor com ponto de milhar no formulário vira número', () => {
    expect(lerReais('1.000,00')).toBe(1000)
    expect(lerReais('2.934,70')).toBe(2934.7)
  })
})
