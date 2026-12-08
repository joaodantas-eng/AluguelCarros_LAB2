import { describe, expect, test } from 'vitest'
import {
  avisoDoPedido,
  contaDiarias,
  documentosDoCarro,
  linhasDoResumo,
  linhasDoValor,
  mascararCpf,
  subtotalDe,
  temTotalAParte,
  textoDisponibilidade,
  textoDoDesconto,
} from './pedido'

// O formato brasileiro do navegador usa espaço sem quebra depois do "R$"
function nbsp(valor) {
  if (typeof valor === 'string') return valor.replaceAll('R$\u00a0', 'R$ ')
  if (Array.isArray(valor)) return valor.map(nbsp)
  if (valor && typeof valor === 'object') return Object.fromEntries(Object.entries(valor).map(([c, v]) => [c, nbsp(v)]))
  return valor
}

describe('pedido', () => {
  test('conta das diárias, no singular e no plural', () => {
    expect(nbsp(contaDiarias(2, 219))).toBe('2 diárias × R$ 219')
    expect(nbsp(contaDiarias(1, 129.5))).toBe('1 diária × R$ 129,50')
  })

  test('texto da disponibilidade com o total', () => {
    expect(nbsp(textoDisponibilidade(2, 219, 438))).toBe('2 diárias × R$ 219 = R$ 438 no total')
  })

  test('aviso quando o pedido não sai aprovado, com e sem caução', () => {
    expect(nbsp(avisoDoPedido(false, null))).toEqual({
      titulo: 'Você ainda não paga nada.',
      texto: 'A locadora confere seus documentos, responde pelo WhatsApp se aprova, e combina o pagamento na retirada.',
    })
    expect(nbsp(avisoDoPedido(false, 500).texto)).toBe(
      'A locadora confere seus documentos, responde pelo WhatsApp se aprova, e combina o pagamento e a caução de R$ 500 na retirada.',
    )
  })

  test('aviso quando o pedido já sai aprovado, com e sem caução', () => {
    expect(nbsp(avisoDoPedido(true, null))).toEqual({
      titulo: 'Seu pedido já sai aprovado.',
      texto: 'Você combina o pagamento na retirada.',
    })
    expect(nbsp(avisoDoPedido(true, 750.5).texto)).toBe('Você combina o pagamento e a caução de R$ 750,50 na retirada.')
  })

  test('CPF mascarado mostra só os dígitos do meio', () => {
    expect(nbsp(mascararCpf('12345678909'))).toBe('***.456.789-**')
    expect(nbsp(mascararCpf('123.456.789-09'))).toBe('***.456.789-**')
  })

  test('documentos do carro: nomes legíveis, sem a caução e com a observação no lugar de "outro"', () => {
    expect(nbsp(documentosDoCarro({ documentosExigidos: ['CNH', 'COMPROVANTE_RESIDENCIA', 'CAUCAO'] }))).toEqual([
      { icone: 'cnh', texto: 'CNH válida (frente e verso)' },
      { icone: 'documento', texto: 'Comprovante de residência' },
    ])
    expect(nbsp(
      documentosDoCarro({ documentosExigidos: ['COMPROVANTE_RENDA', 'OUTRO'], observacaoDocumentos: 'Cartão de crédito' }),
    )).toEqual([
      { icone: 'documento', texto: 'Comprovante de renda' },
      { icone: 'documento', texto: 'Cartão de crédito' },
    ])
    expect(nbsp(documentosDoCarro({ documentosExigidos: ['OUTRO'] }))).toEqual([
      { icone: 'documento', texto: 'Outro documento (a locadora explica pelo WhatsApp)' },
    ])
    expect(nbsp(documentosDoCarro({ documentosExigidos: [] }))).toEqual([])
  })

  test('linhas do resumo do chaveiro, com a caução só quando há', () => {
    const retirada = new Date(2026, 11, 11, 9, 0)
    const devolucao = new Date(2026, 11, 13, 9, 0)
    expect(nbsp(linhasDoResumo({ retirada, devolucao, quantidadeDiarias: 2, valorDiaria: 219, valorTotal: 438 }))).toEqual([
      ['Retirada', 'Sex, 11 dez · 9h'],
      ['Devolução', 'Dom, 13 dez · 9h'],
      ['2 diárias × R$ 219', 'R$ 438'],
    ])
    expect(nbsp(
      linhasDoResumo({ retirada, devolucao, quantidadeDiarias: 2, valorDiaria: 219, valorTotal: 438, caucao: 500 })[3],
    )).toEqual(['Caução (devolvida no fim)', 'R$ 500'])
  })

  test('frase do desconto: a da semana, a do mês e nenhuma sem desconto', () => {
    expect(nbsp(textoDoDesconto({ descontoPct: 10, valorDesconto: 90.3, faixaDescontoDias: 7 }))).toBe(
      'Desconto de 10% (7 diárias ou mais): −R$ 90,30',
    )
    expect(nbsp(textoDoDesconto({ descontoPct: 20, valorDesconto: 1314, faixaDescontoDias: 30, quantidadeDiarias: 30 }))).toBe(
      'Desconto de 20% (30 diárias ou mais): −R$ 1.314,00',
    )
    expect(textoDoDesconto({ descontoPct: 0, valorDesconto: 0, quantidadeDiarias: 7 })).toBeNull()
    expect(textoDoDesconto({ quantidadeDiarias: 2 })).toBeNull()
  })

  test('a frase cita a faixa que deu o desconto, não a que as diárias alcançam', () => {
    // Só o desconto da semana, ou a semana maior que o mês, num pedido de 30+ diárias
    expect(nbsp(textoDoDesconto({ descontoPct: 10, valorDesconto: 300, faixaDescontoDias: 7, quantidadeDiarias: 30 }))).toBe(
      'Desconto de 10% (7 diárias ou mais): −R$ 300,00',
    )
    expect(nbsp(textoDoDesconto({ descontoPct: 25, valorDesconto: 750, faixaDescontoDias: 7, quantidadeDiarias: 30 }))).toBe(
      'Desconto de 25% (7 diárias ou mais): −R$ 750,00',
    )
  })

  test('texto da disponibilidade com desconto mostra a conta, o desconto e o total', () => {
    expect(nbsp(textoDisponibilidade(7, 129, 812.7, 10, 90.3, 7))).toBe(
      '7 diárias × R$ 129 = R$ 903. Desconto de 10% (7 diárias ou mais): −R$ 90,30. R$ 812,70 no total',
    )
    expect(nbsp(textoDisponibilidade(6, 129, 774, 0, 0, null))).toBe('6 diárias × R$ 129 = R$ 774 no total')
  })

  test('linhas do resumo com desconto: diárias sem desconto e a linha do desconto', () => {
    const retirada = new Date(2026, 11, 11, 9, 0)
    const devolucao = new Date(2026, 11, 18, 9, 0)
    expect(nbsp(linhasDoResumo({
      retirada, devolucao, quantidadeDiarias: 7, valorDiaria: 129, valorTotal: 812.7, descontoPct: 10,
      valorDesconto: 90.3, faixaDescontoDias: 7, caucao: 500,
    }).slice(2))).toEqual([
      ['7 diárias × R$ 129', 'R$ 903'],
      ['Desconto de 10% (7 diárias ou mais)', '−R$ 90,30'],
      ['Caução (devolvida no fim)', 'R$ 500'],
    ])
  })

  test('subtotal: o total sem o desconto e sem os adicionais', () => {
    expect(subtotalDe(812.7, 90.3)).toBe(903)
    expect(subtotalDe(967.7, 90.3, 155)).toBe(903)
    expect(subtotalDe(0.3, 0, 0.1)).toBe(0.2)
  })

  test('linhas do valor com adicionais: diárias, desconto e uma linha por adicional; o total vai à parte', () => {
    // 7 × 129 = 903; desconto 90,30; cadeirinha 105 e motorista 50; total 967,70
    const pedido = {
      quantidadeDiarias: 7, valorDiaria: 129, valorTotal: 967.7, descontoPct: 10, valorDesconto: 90.3,
      faixaDescontoDias: 7, valorAdicionais: 155,
      adicionais: [{ nome: 'Cadeirinha infantil', valorTotal: 105 }, { nome: 'Motorista extra', valorTotal: 50 }],
    }
    expect(nbsp(linhasDoValor(pedido))).toEqual([
      ['7 diárias × R$ 129', 'R$ 903'],
      ['Desconto de 10% (7 diárias ou mais)', '−R$ 90,30'],
      ['Cadeirinha infantil', 'R$ 105'],
      ['Motorista extra', 'R$ 50'],
    ])
    expect(temTotalAParte(pedido)).toBe(true)
  })

  test('adicionais sem desconto também separam o total; sem nada, a conta das diárias é o total', () => {
    const comAdicional = {
      quantidadeDiarias: 5, valorDiaria: 200, valorTotal: 1075, descontoPct: 0, valorDesconto: 0, valorAdicionais: 75,
      adicionais: [{ nome: 'Cadeirinha infantil', valorTotal: 75 }],
    }
    expect(nbsp(linhasDoValor(comAdicional))).toEqual([
      ['5 diárias × R$ 200', 'R$ 1.000'],
      ['Cadeirinha infantil', 'R$ 75'],
    ])
    expect(temTotalAParte(comAdicional)).toBe(true)
    // Pedido antigo: sem a lista de adicionais
    expect(temTotalAParte({ quantidadeDiarias: 2, valorDiaria: 219, valorTotal: 438 })).toBe(false)
    expect(temTotalAParte({ quantidadeDiarias: 2, valorDiaria: 219, valorTotal: 438, valorAdicionais: 0, adicionais: [] })).toBe(false)
  })

  test('resumo da revisão com adicionais (antes da caução)', () => {
    const retirada = new Date(2026, 11, 11, 9, 0)
    const devolucao = new Date(2026, 11, 16, 9, 0)
    expect(nbsp(linhasDoResumo({
      retirada, devolucao, quantidadeDiarias: 5, valorDiaria: 200, valorTotal: 1075, valorAdicionais: 75,
      adicionais: [{ nome: 'Cadeirinha infantil', valorTotal: 75 }], caucao: 500,
    }).slice(2))).toEqual([
      ['5 diárias × R$ 200', 'R$ 1.000'],
      ['Cadeirinha infantil', 'R$ 75'],
      ['Caução (devolvida no fim)', 'R$ 500'],
    ])
  })
})
