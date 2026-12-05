// Pagamento do pedido e comprovante (sem React, para testar). O site só registra a situação.
import { rotuloDia } from './datas'
import { linhasDoPedido } from './equipe'
import { frasesDasRegras } from './regras'

// Pedido que já foi aprovado: é a partir daí que existe pagamento e comprovante
const COM_PAGAMENTO = ['APROVADO', 'RETIRADO', 'DEVOLVIDO']

const estaPago = (pedido) => pedido.situacaoPagamento === 'PAGO'

// Etiqueta do cartão ({ texto, icone, tom }), ou null enquanto o pedido não foi aprovado.
// Todo estado tem ícone e texto, nunca só cor.
export function situacaoDoPagamento(pedido) {
  if (!COM_PAGAMENTO.includes(pedido.status)) return null
  if (estaPago(pedido)) return { texto: 'Pago', icone: 'check', tom: 'ok' }
  return { texto: 'Pagamento a combinar', icone: 'dinheiro', tom: 'espera' }
}

// "Pago em 5 dez" (ou só "Pago") e "Pagamento a combinar"
export function textoDoPagamento(pedido) {
  if (!estaPago(pedido)) return 'Pagamento a combinar'
  const dia = rotuloDia(pedido.pagoEm)
  return dia ? 'Pago em ' + dia : 'Pago'
}

// O botão da equipe no cartão: marcar como pago ou desfazer, com o texto da confirmação.
// "pago" é o valor que vai no PATCH. Nulo quando o pedido ainda não foi aprovado.
export function acaoDePagamento(pedido) {
  // Pedido pago e depois cancelado (ou reprovado) ainda pode ter o pagamento desfeito; marcar como pago, não
  if (!COM_PAGAMENTO.includes(pedido.status) && !estaPago(pedido)) return null
  if (estaPago(pedido)) {
    return {
      pago: false,
      botao: 'Desfazer pagamento',
      titulo: 'Desfazer o pagamento do pedido nº ' + pedido.id + '?',
      texto: 'O pedido volta a ficar como "pagamento a combinar".',
      sucesso: 'Pagamento desfeito.',
    }
  }
  return {
    pago: true,
    botao: 'Marcar como pago',
    titulo: 'Marcar o pedido nº ' + pedido.id + ' como pago?',
    texto: 'O site só registra a situação. O cliente passa a ver o pedido como pago.',
    sucesso: 'Pedido marcado como pago.',
  }
}

// O comprovante só faz sentido para um pedido aprovado, retirado ou devolvido
export function comprovanteDisponivel(pedido) {
  return COM_PAGAMENTO.includes(pedido.status)
}

// O aviso quando não há comprovante: reprovado e cancelado têm texto próprio
export function avisoSemComprovante(pedido) {
  if (pedido && pedido.status === 'REPROVADO') return 'Este pedido foi reprovado. Não há comprovante de aluguel.'
  if (pedido && pedido.status === 'CANCELADO') return 'Este pedido foi cancelado. Não há comprovante de aluguel.'
  return 'O comprovante fica pronto quando a locadora aprova o pedido.'
}

// Pedido antigo não tem regras gravadas (nulo, ou tudo nulo): não se afirma nada sobre elas
export function regrasGravadas(regras) {
  if (!regras) return null
  const algum = ['combustivel', 'kmLimiteDia', 'valorKmExcedente', 'franquiaSeguro', 'taxaAtrasoHora'].some(
    (campo) => regras[campo] !== null && regras[campo] !== undefined,
  )
  return algum ? regras : null
}

// As frases do comprovante; vazio quando o pedido não tem regras gravadas
export function frasesDoComprovante(regras) {
  const gravadas = regrasGravadas(regras)
  return gravadas ? frasesDasRegras(gravadas) : []
}

// Linhas do comprovante: as do cartão da equipe (datas, diárias, desconto com a faixa, total e caução) e o pagamento
export function linhasDoComprovante(pedido) {
  return [...linhasDoPedido(pedido), ['Pagamento', textoDoPagamento(pedido)]]
}

// Da resposta das configurações para o campo da chave Pix (texto)
export function chavePixDaConfiguracao(configuracoes) {
  return (configuracoes && configuracoes.chavePix) || ''
}

// Do campo para o objeto "pagamento" do PUT; vazio vira nulo, que tira a chave
export function pagamentoDoFormulario(chavePix) {
  const texto = String(chavePix || '').trim()
  return { chavePix: texto === '' ? null : texto }
}
