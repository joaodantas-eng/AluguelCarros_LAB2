// Pagamento do pedido e comprovante (sem React, para testar). O site só registra a situação.
import { rotuloDia } from './datas'
import { linhasDoPedido } from './equipe'
import { formatarMoedaComEspaco } from './dinheiro'
import { frasesDasRegras } from './regras'

// Pedido que já foi aprovado: é a partir daí que existe pagamento e comprovante
const COM_PAGAMENTO = ['APROVADO', 'RETIRADO', 'DEVOLVIDO']

const estaPago = (pedido) => pedido.situacaoPagamento === 'PAGO'

// Extras da devolução (km excedente e atraso): o pagamento deles é separado do pagamento do aluguel
const temExtras = (pedido) => Number(pedido.valorExtras) > 0

// Etiqueta do cartão ({ texto, icone, tom }), ou null enquanto o pedido não foi aprovado.
// Todo estado tem ícone e texto, nunca só cor.
export function situacaoDoPagamento(pedido) {
  if (!COM_PAGAMENTO.includes(pedido.status)) return null
  if (estaPago(pedido)) return { texto: 'Pago', icone: 'check', tom: 'ok' }
  return { texto: 'Pagamento a combinar', icone: 'dinheiro', tom: 'espera' }
}

// "Pago em 5 dez" (ou só "Pago") e "Pagamento a combinar". Com extras, deixa claro que é o do aluguel
// ("Aluguel pago em 5 dez", "Aluguel a combinar"); os extras têm a etiqueta deles (situacaoDosExtras).
export function textoDoPagamento(pedido) {
  const dia = estaPago(pedido) ? rotuloDia(pedido.pagoEm) : null
  if (temExtras(pedido)) {
    if (!estaPago(pedido)) return 'Aluguel a combinar'
    return dia ? 'Aluguel pago em ' + dia : 'Aluguel pago'
  }
  if (!estaPago(pedido)) return 'Pagamento a combinar'
  return dia ? 'Pago em ' + dia : 'Pago'
}

// Etiqueta dos extras ({ texto, icone, tom }): "Extras de R$ 81,00 a combinar" ou "Extras pagos"; null sem extras
export function situacaoDosExtras(pedido) {
  if (!temExtras(pedido)) return null
  if (pedido.extrasPagos) return { texto: 'Extras pagos', icone: 'check', tom: 'ok' }
  return { texto: 'Extras de ' + formatarMoedaComEspaco(pedido.valorExtras) + ' a combinar', icone: 'dinheiro', tom: 'espera' }
}

// O botão da equipe para os extras, como acaoDePagamento; null sem extras
export function acaoDosExtras(pedido) {
  if (!temExtras(pedido)) return null
  const valor = formatarMoedaComEspaco(pedido.valorExtras)
  if (pedido.extrasPagos) {
    return {
      pago: false,
      botao: 'Desfazer pagamento dos extras',
      titulo: 'Desfazer o pagamento dos extras do pedido nº ' + pedido.id + '?',
      texto: 'Os extras de ' + valor + ' voltam a ficar "a combinar".',
      sucesso: 'Pagamento dos extras desfeito.',
    }
  }
  return {
    pago: true,
    botao: 'Marcar extras como pagos',
    titulo: 'Marcar os extras de ' + valor + ' do pedido nº ' + pedido.id + ' como pagos?',
    texto: 'O site só registra a situação. O cliente passa a ver os extras como pagos.',
    sucesso: 'Extras marcados como pagos.',
  }
}

// Título da caixa Pix: com o aluguel já pago e extras em aberto, a chave é para os extras
export function tituloDoPix(pedido) {
  if (pedido.status === 'DEVOLVIDO' && temExtras(pedido) && !pedido.extrasPagos && estaPago(pedido)) {
    return 'Pague os extras de ' + formatarMoedaComEspaco(pedido.valorExtras) + ' pelo Pix'
  }
  return 'Pague pelo Pix'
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

// Linhas do comprovante: as do cartão da equipe (datas, diárias, desconto com a faixa, total e caução), o pagamento
// e, com extras, a situação deles
export function linhasDoComprovante(pedido) {
  const linhas = [...linhasDoPedido(pedido), ['Pagamento', textoDoPagamento(pedido)]]
  const extras = situacaoDosExtras(pedido)
  if (extras) linhas.push(['Extras', extras.texto])
  return linhas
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
