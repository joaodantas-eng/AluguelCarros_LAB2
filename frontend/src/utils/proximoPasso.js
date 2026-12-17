import { retiradaLiberada } from './contrato'
import { acaoDosExtras } from './pagamento'

// O próximo passo de um pedido na tela de pedidos da equipe: o único botão principal do cartão.
// acao: 'AVALIAR' | 'ENVIAR_CONTRATO' | 'ASSINAR_NO_BALCAO' | 'RETIRAR' | 'DEVOLVER' | 'RECEBER_EXTRAS' | null
// (nada a fazer). ENVIAR_CONTRATO: o cliente já assinou on-line e falta a locadora enviar o PDF assinado.
// etapas: o que falta até a retirada no pedido aprovado de locadora que exige contrato; vazio nos demais.
// Locadora sem contrato (situacaoContrato nula) vai direto do aprovado para a retirada, como no back-end.
export function proximoPasso(pedido) {
  switch (pedido.status) {
    case 'EM_ANALISE':
      return { acao: 'AVALIAR', rotulo: 'Avaliar pedido', etapas: [] }
    case 'APROVADO': {
      if (!pedido.situacaoContrato) return { acao: 'RETIRAR', rotulo: 'Marcar retirada', etapas: [] }
      const assinado = retiradaLiberada(pedido.situacaoContrato)
      const etapas = [
        { texto: 'Contrato assinado', feita: assinado },
        { texto: 'Retirada', feita: false },
      ]
      if (pedido.situacaoContrato === 'ASSINADO_CLIENTE') {
        return { acao: 'ENVIAR_CONTRATO', rotulo: 'Enviar contrato com nossa assinatura', etapas }
      }
      if (!assinado) return { acao: 'ASSINAR_NO_BALCAO', rotulo: 'Marcar contrato como assinado no balcão', etapas }
      return { acao: 'RETIRAR', rotulo: 'Marcar retirada', etapas }
    }
    case 'RETIRADO':
      return { acao: 'DEVOLVER', rotulo: 'Registrar devolução', etapas: [] }
    case 'DEVOLVIDO': {
      const extras = acaoDosExtras(pedido)
      // extras.pago = true quando o próximo clique marca os extras como pagos (ainda não foram)
      if (extras && extras.pago) return { acao: 'RECEBER_EXTRAS', rotulo: extras.botao, etapas: [] }
      return { acao: null, rotulo: null, etapas: [] }
    }
    default:
      return { acao: null, rotulo: null, etapas: [] }
  }
}
