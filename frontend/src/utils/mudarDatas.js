// Mudar as datas de um pedido em análise (Meus aluguéis), sem React, para testar.
// As regras são as mesmas do back-end (RegrasAluguel): retirada no futuro e até 1 ano à frente, devolução depois da
// retirada e no máximo 90 diárias. O servidor confere tudo de novo (e a agenda do carro) ao salvar.
import { valorDoAdicional } from './adicionais'
import { centavos } from './dinheiro'
import { diarias, lerData, paraParametro, rotuloData } from './datas'

export const MAXIMO_DE_DIARIAS = 90
export const ANTECEDENCIA_MAXIMA_DIAS = 365

// Date (ou o texto da API) -> { dia: "2026-12-11", hora: "09:00" }, para os campos de data e hora
export function separarData(valor) {
  const data = valor instanceof Date ? valor : lerData(valor)
  if (!data) return { dia: '', hora: '' }
  const [dia, hora] = paraParametro(data).split('T')
  return { dia, hora }
}

// { dia, hora } -> Date, ou null se faltar algo ou a data não existir
export function juntarData({ dia, hora }) {
  if (!dia || !hora) return null
  return lerData(dia + 'T' + hora)
}

// O último instante em que a retirada ainda pode ser marcada: agora + 365 dias (como o plusDays do back-end)
export function limiteDaRetirada(agora) {
  const limite = new Date(agora)
  limite.setDate(limite.getDate() + ANTECEDENCIA_MAXIMA_DIAS)
  return limite
}

// O problema das datas escolhidas, com as mesmas palavras do servidor quando dá; null quando estão certas
export function conferirNovasDatas(retirada, devolucao, agora) {
  if (!retirada || !devolucao) return 'Escolha o dia e a hora da retirada e da devolução.'
  if (retirada <= agora) return 'A retirada precisa ser depois de agora.'
  if (retirada > limiteDaRetirada(agora)) return 'A retirada pode ser marcada até 1 ano à frente.'
  if (devolucao <= retirada) return 'A devolução precisa ser depois da retirada.'
  if (diarias(retirada, devolucao) > MAXIMO_DE_DIARIAS) {
    return 'O aluguel pode ter no máximo ' + MAXIMO_DE_DIARIAS + ' diárias. Para períodos maiores, fale com a locadora.'
  }
  return null
}

// As datas escolhidas são diferentes das do pedido? (a comparação é por minuto, como nos campos)
export function mudouAsDatas(pedido, retirada, devolucao) {
  if (!retirada || !devolucao) return false
  const atual = { retirada: lerData(pedido.retirada), devolucao: lerData(pedido.devolucao) }
  if (!atual.retirada || !atual.devolucao) return true
  return paraParametro(retirada) !== paraParametro(atual.retirada) || paraParametro(devolucao) !== paraParametro(atual.devolucao)
}

// O novo total: a cotação da vitrine para as novas datas (diárias com o desconto por período, sem adicionais) mais
// os adicionais já escolhidos no pedido, com o preço gravado nele, refeitos para a nova quantidade de diárias.
// É a mesma conta que o servidor grava ao salvar sem mandar a lista de adicionais.
export function novoTotal(cotacao, adicionaisDoPedido) {
  const quantidade = cotacao.quantidadeDiarias
  const soma = (adicionaisDoPedido || []).reduce((total, a) => total + centavos(valorDoAdicional(a, quantidade)), 0)
  return {
    quantidadeDiarias: quantidade,
    valorTotal: (centavos(cotacao.valorTotal) + soma) / 100,
  }
}

// "3 diárias" ou "1 diária"
export function textoDiarias(quantidade) {
  return quantidade + (quantidade === 1 ? ' diária' : ' diárias')
}

// Corpo do PUT /cliente/pedidos/{id}: o mesmo carro e a mesma observação; sem "adicionais", o servidor mantém os do
// pedido (com o preço gravado)
export function corpoDaMudanca(pedido, retirada, devolucao) {
  return {
    automovelId: pedido.automovelId,
    retirada: paraParametro(retirada),
    devolucao: paraParametro(devolucao),
    observacao: pedido.observacao ?? null,
  }
}

// Aviso depois de salvar: "Datas alteradas." e o novo período do pedido
export function avisoDatasAlteradas(pedido) {
  return {
    tom: 'ok',
    titulo: 'Datas alteradas.',
    texto:
      'O pedido nº ' + pedido.id + ' agora vai de ' + rotuloData(pedido.retirada) + ' a ' + rotuloData(pedido.devolucao) + '.',
  }
}
