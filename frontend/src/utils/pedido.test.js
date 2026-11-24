import { describe, expect, test } from 'vitest'
import {
  avisoDoPedido,
  contaDiarias,
  documentosDoCarro,
  linhasDoResumo,
  mascararCpf,
  textoDisponibilidade,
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
})
