import { describe, expect, test } from 'vitest'
import {
  NIVEIS_COMBUSTIVEL,
  avisoDoCombustivel,
  corpoDaDevolucao,
  corpoDaRetirada,
  erroDoKm,
  frasesDosExtras,
  linhasDaRetiradaEDevolucao,
  linhasDosExtras,
  temResumoDeExtras,
  textoDaDevolucao,
  linhasDaPrevia,
  perguntaDosExtras,
  corpoDaPrevia,
  camposDaDevolucao,
} from './extras'

const nbsp = (v) => (Array.isArray(v) ? v.map(nbsp) : typeof v === 'string' ? v.replaceAll(' ', ' ') : v)

const devolvido = {
  status: 'DEVOLVIDO',
  valorTotal: 438,
  kmRetirada: 10000,
  kmDevolucao: 10520,
  combustivelRetirada: 'METADE',
  combustivelDevolucao: 'UM_QUARTO',
  kmExcedente: 120,
  valorKmExtra: 96,
  horasAtraso: 3,
  valorAtraso: 75,
  valorExtras: 171,
  totalGeral: 609,
  combustivelAbaixoDoCombinado: true,
}

const semNada = {
  status: 'DEVOLVIDO',
  valorTotal: 438,
  kmRetirada: null,
  kmDevolucao: null,
  combustivelRetirada: null,
  combustivelDevolucao: null,
  kmExcedente: null,
  valorKmExtra: null,
  horasAtraso: null,
  valorAtraso: null,
  valorExtras: 0,
  totalGeral: 438,
  combustivelAbaixoDoCombinado: false,
}

describe('níveis de combustível', () => {
  test('os cinco níveis, do vazio ao cheio', () => {
    expect(NIVEIS_COMBUSTIVEL.map((n) => n.codigo)).toEqual(['VAZIO', 'UM_QUARTO', 'METADE', 'TRES_QUARTOS', 'CHEIO'])
  })
})

describe('corpos da retirada e da devolução', () => {
  test('campos vazios vão nulos', () => {
    expect(corpoDaRetirada('', '')).toEqual({ km: null, combustivel: null })
    expect(corpoDaDevolucao('2026-11-26T11:30', ' ', '')).toEqual({
      devolucaoReal: '2026-11-26T11:30',
      km: null,
      combustivel: null,
    })
  })

  test('km vira número', () => {
    expect(corpoDaRetirada(' 10000 ', 'METADE')).toEqual({ km: 10000, combustivel: 'METADE' })
    expect(corpoDaDevolucao('2026-11-26T11:30', '10520', 'CHEIO').km).toBe(10520)
  })
})

describe('erroDoKm', () => {
  test('vazio é permitido', () => {
    expect(erroDoKm('', 10000)).toBe('')
  })

  test('só números inteiros', () => {
    expect(erroDoKm('10.5', null)).toBe('Informe o km só com números.')
    expect(erroDoKm('-3', null)).toBe('Informe o km só com números.')
    expect(erroDoKm('abc', null)).toBe('Informe o km só com números.')
  })

  test('na devolução, não pode ser menor que o da retirada', () => {
    expect(erroDoKm('9999', 10000)).toBe('O km da devolução não pode ser menor que o da retirada')
    expect(erroDoKm('10000', 10000)).toBe('')
  })
})

describe('linhasDaRetiradaEDevolucao', () => {
  test('km e combustível nas duas pontas, com o km rodado', () => {
    expect(linhasDaRetiradaEDevolucao(devolvido)).toEqual([
      ['Km na retirada', '10.000 km'],
      ['Km na devolução', '10.520 km (520 km rodados)'],
      ['Combustível na retirada', '1/2'],
      ['Combustível na devolução', '1/4'],
    ])
  })

  test('só o que foi informado aparece', () => {
    expect(linhasDaRetiradaEDevolucao(semNada)).toEqual([])
    expect(linhasDaRetiradaEDevolucao({ ...semNada, status: 'RETIRADO', kmRetirada: 500 })).toEqual([
      ['Km na retirada', '500 km'],
    ])
  })
})

describe('linhasDosExtras', () => {
  test('os textos da decisão, o total dos extras e o total geral', () => {
    expect(nbsp(linhasDosExtras(devolvido))).toEqual([
      ['Km excedente', '120 km = R$ 96,00'],
      ['Atraso', '3 h = R$ 75,00'],
      ['Total dos extras', 'R$ 171,00'],
      ['Total geral', 'R$ 609,00'],
    ])
    expect(nbsp(frasesDosExtras(devolvido))).toEqual([
      'Km excedente: 120 km = R$ 96,00',
      'Atraso: 3 h = R$ 75,00',
      'Total dos extras: R$ 171,00',
      'Total geral: R$ 609,00',
    ])
  })

  test('sem extras (dentro do limite, sem atraso ou pedido antigo), nada aparece', () => {
    expect(linhasDosExtras(semNada)).toEqual([])
    expect(linhasDosExtras({ ...semNada, kmExcedente: 0, valorKmExtra: 0, horasAtraso: 0, valorAtraso: 0 })).toEqual([])
  })

  test('só o atraso', () => {
    expect(nbsp(linhasDosExtras({ ...semNada, horasAtraso: 1, valorAtraso: 25, valorExtras: 25, totalGeral: 463 }))).toEqual([
      ['Atraso', '1 h = R$ 25,00'],
      ['Total dos extras', 'R$ 25,00'],
      ['Total geral', 'R$ 463,00'],
    ])
  })
})

describe('avisoDoCombustivel', () => {
  test('o texto da decisão quando o back avisa', () => {
    expect(avisoDoCombustivel(devolvido)).toBe('Combustível abaixo do combinado')
    expect(avisoDoCombustivel(semNada)).toBeNull()
  })
})

describe('textoDaDevolucao', () => {
  test('extras, total geral e o aviso de combustível', () => {
    expect(nbsp(textoDaDevolucao(devolvido))).toBe(
      'Km excedente: 120 km = R$ 96,00. Atraso: 3 h = R$ 75,00. Total geral: R$ 609,00. Combustível abaixo do combinado.',
    )
  })

  test('sem extras, sem texto', () => {
    expect(textoDaDevolucao(semNada)).toBeUndefined()
  })
})

describe('temResumoDeExtras', () => {
  test('o fluxo sem nada anotado não mostra o resumo; só atraso já mostra', () => {
    expect(temResumoDeExtras(semNada)).toBe(false)
    expect(temResumoDeExtras({ ...semNada, horasAtraso: 2, valorAtraso: 50, valorExtras: 50, totalGeral: 488 })).toBe(true)
    expect(temResumoDeExtras(devolvido)).toBe(true)
  })
})

describe('prévia da devolução', () => {
  const previa = { kmRodado: 520, kmExcedente: 120, valorKmExtra: 96, horasAtraso: 3, valorAtraso: 75, valorExtras: 171, totalGeral: 609 }

  test('mostra o km rodado, os extras e o total dos extras', () => {
    expect(nbsp(linhasDaPrevia(previa))).toEqual([
      'Km rodado: 520 km',
      'Km excedente: 120 km = R$ 96,00',
      'Atraso: 3 h = R$ 75,00',
      'Total dos extras: R$ 171,00',
    ])
  })

  test('sem km nem extras, diz que não há extras', () => {
    expect(linhasDaPrevia({ kmRodado: null, kmExcedente: null, horasAtraso: 0, valorExtras: 0 })).toEqual(['Sem extras'])
    expect(nbsp(linhasDaPrevia({ kmRodado: 120, kmExcedente: 0, horasAtraso: 0, valorExtras: 0 }))).toEqual([
      'Km rodado: 120 km',
      'Sem extras',
    ])
  })

  test('com extras, pede a segunda confirmação; sem extras, não', () => {
    expect(nbsp(perguntaDosExtras(previa))).toBe('Confirmar a devolução com R$ 171,00 de extras?')
    expect(perguntaDosExtras({ valorExtras: 0 })).toBeNull()
    expect(perguntaDosExtras(null)).toBeNull()
  })

  test('a prévia só é pedida com a data preenchida e o km válido', () => {
    expect(corpoDaPrevia('2026-11-26T11:30', '10520', 'METADE', 10000)).toEqual({
      devolucaoReal: '2026-11-26T11:30',
      km: 10520,
      combustivel: 'METADE',
    })
    expect(corpoDaPrevia('', '10520', '', 10000)).toBeNull()
    expect(corpoDaPrevia('2026-11-26T11:30', '9999', '', 10000)).toBeNull()
    expect(corpoDaPrevia('2026-11-26T11:30', '10a', '', null)).toBeNull()
  })

  test('na correção, os campos começam com o que foi gravado', () => {
    expect(camposDaDevolucao({ devolucaoReal: '2026-11-26T11:30:00', kmDevolucao: 10520, combustivelDevolucao: 'METADE' }, true)).toEqual({
      quando: '2026-11-26T11:30',
      km: '10520',
      combustivel: 'METADE',
    })
    expect(camposDaDevolucao({ devolucaoReal: '2026-11-26T11:30:00', kmDevolucao: null, combustivelDevolucao: null }, true)).toEqual({
      quando: '2026-11-26T11:30',
      km: '',
      combustivel: '',
    })
  })
})
