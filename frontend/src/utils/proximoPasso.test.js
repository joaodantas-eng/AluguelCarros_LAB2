import { describe, expect, test } from 'vitest'
import { proximoPasso } from './proximoPasso'

describe('proximoPasso', () => {
  test('em análise: avaliar', () => {
    expect(proximoPasso({ status: 'EM_ANALISE' })).toEqual({ acao: 'AVALIAR', rotulo: 'Avaliar pedido', etapas: [] })
  })

  test('aprovado esperando o cliente assinar: marcar no balcão, com as duas etapas por fazer', () => {
    expect(proximoPasso({ status: 'APROVADO', situacaoContrato: 'AGUARDANDO_CLIENTE' })).toEqual({
      acao: 'ASSINAR_NO_BALCAO',
      rotulo: 'Marcar contrato como assinado no balcão',
      etapas: [
        { texto: 'Contrato assinado', feita: false },
        { texto: 'Retirada', feita: false },
      ],
    })
  })

  test('aprovado já assinado pelo cliente: enviar o contrato com a nossa assinatura', () => {
    expect(proximoPasso({ status: 'APROVADO', situacaoContrato: 'ASSINADO_CLIENTE' })).toEqual({
      acao: 'ENVIAR_CONTRATO',
      rotulo: 'Enviar contrato com nossa assinatura',
      etapas: [
        { texto: 'Contrato assinado', feita: false },
        { texto: 'Retirada', feita: false },
      ],
    })
  })

  test('aprovado com contrato assinado: marcar retirada, com o contrato feito', () => {
    for (const situacaoContrato of ['COMPLETO', 'ASSINADO_BALCAO']) {
      expect(proximoPasso({ status: 'APROVADO', situacaoContrato })).toEqual({
        acao: 'RETIRAR',
        rotulo: 'Marcar retirada',
        etapas: [
          { texto: 'Contrato assinado', feita: true },
          { texto: 'Retirada', feita: false },
        ],
      })
    }
  })

  test('aprovado de locadora que não exige contrato: direto para a retirada, sem etapas', () => {
    expect(proximoPasso({ status: 'APROVADO', situacaoContrato: null })).toEqual({
      acao: 'RETIRAR',
      rotulo: 'Marcar retirada',
      etapas: [],
    })
  })

  test('retirado: registrar devolução', () => {
    expect(proximoPasso({ status: 'RETIRADO', situacaoContrato: 'COMPLETO' })).toEqual({
      acao: 'DEVOLVER',
      rotulo: 'Registrar devolução',
      etapas: [],
    })
  })

  test('devolvido com extras não pagos: receber os extras', () => {
    expect(proximoPasso({ id: 3, status: 'DEVOLVIDO', valorExtras: 50, extrasPagos: false })).toEqual({
      acao: 'RECEBER_EXTRAS',
      rotulo: 'Marcar extras como pagos',
      etapas: [],
    })
  })

  test('devolvido sem extras ou com extras pagos: nada', () => {
    expect(proximoPasso({ id: 3, status: 'DEVOLVIDO', valorExtras: 0, extrasPagos: false }).acao).toBeNull()
    expect(proximoPasso({ id: 3, status: 'DEVOLVIDO', valorExtras: null }).acao).toBeNull()
    expect(proximoPasso({ id: 3, status: 'DEVOLVIDO', valorExtras: 50, extrasPagos: true }).acao).toBeNull()
  })

  test('reprovado e cancelado: nada', () => {
    for (const status of ['REPROVADO', 'CANCELADO']) {
      expect(proximoPasso({ status })).toEqual({ acao: null, rotulo: null, etapas: [] })
    }
  })
})
