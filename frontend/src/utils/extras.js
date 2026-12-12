// Km, combustível e extras da retirada e da devolução (sem React, para testar).
// O cálculo dos extras é do back (regras/Extras.java, com as regras gravadas no pedido); aqui só se mostra.
import { formatarMoedaComEspaco } from './dinheiro'

export const NIVEIS_COMBUSTIVEL = [
  { codigo: 'VAZIO', nome: 'Vazio' },
  { codigo: 'UM_QUARTO', nome: '1/4' },
  { codigo: 'METADE', nome: '1/2' },
  { codigo: 'TRES_QUARTOS', nome: '3/4' },
  { codigo: 'CHEIO', nome: 'Cheio' },
]

export function nomeDoNivel(codigo) {
  const nivel = NIVEIS_COMBUSTIVEL.find((n) => n.codigo === codigo)
  return nivel ? nivel.nome : ''
}

const temValor = (valor) => valor !== null && valor !== undefined

// "10000" -> 10000; vazio -> null
function lerKm(texto) {
  const limpo = String(texto ?? '').trim()
  return limpo === '' ? null : Number(limpo)
}

// Corpo do PATCH da retirada: os dois campos são opcionais (vazio vai nulo)
export function corpoDaRetirada(km, combustivel) {
  return { km: lerKm(km), combustivel: combustivel || null }
}

// Corpo do PATCH da devolução
export function corpoDaDevolucao(devolucaoReal, km, combustivel) {
  return { devolucaoReal, ...corpoDaRetirada(km, combustivel) }
}

// Erro do campo de km ('' quando está certo). Vazio pode; na devolução, não pode ser menor que o da retirada.
export function erroDoKm(texto, kmRetirada) {
  const limpo = String(texto ?? '').trim()
  if (limpo === '') return ''
  if (!/^\d{1,7}$/.test(limpo)) return 'Informe o km só com números.'
  if (temValor(kmRetirada) && Number(limpo) < kmRetirada) {
    return 'O km da devolução não pode ser menor que o da retirada'
  }
  return ''
}

// 10520 -> "10.520 km"
function km(valor) {
  return Number(valor).toLocaleString('pt-BR') + ' km'
}

// O que a equipe anotou na retirada e na devolução; só o que foi informado aparece
export function linhasDaRetiradaEDevolucao(pedido) {
  const linhas = []
  if (temValor(pedido.kmRetirada)) linhas.push(['Km na retirada', km(pedido.kmRetirada)])
  if (temValor(pedido.kmDevolucao)) {
    const rodado = temValor(pedido.kmRetirada) ? ' (' + km(pedido.kmDevolucao - pedido.kmRetirada) + ' rodados)' : ''
    linhas.push(['Km na devolução', km(pedido.kmDevolucao) + rodado])
  }
  if (pedido.combustivelRetirada) linhas.push(['Combustível na retirada', nomeDoNivel(pedido.combustivelRetirada)])
  if (pedido.combustivelDevolucao) linhas.push(['Combustível na devolução', nomeDoNivel(pedido.combustivelDevolucao)])
  return linhas
}

// Os extras gravados na devolução: "Km excedente: 120 km = R$ 96,00", "Atraso: 3 h = R$ 75,00",
// o total dos extras e o total geral. Sem extras, nada.
export function linhasDosExtras(pedido) {
  const linhas = []
  if (pedido.kmExcedente > 0) linhas.push(['Km excedente', km(pedido.kmExcedente) + ' = ' + formatarMoedaComEspaco(pedido.valorKmExtra)])
  if (pedido.horasAtraso > 0) linhas.push(['Atraso', pedido.horasAtraso + ' h = ' + formatarMoedaComEspaco(pedido.valorAtraso)])
  if (Number(pedido.valorExtras) > 0) {
    linhas.push(['Total dos extras', formatarMoedaComEspaco(pedido.valorExtras)])
    linhas.push(['Total geral', formatarMoedaComEspaco(pedido.totalGeral)])
  }
  return linhas
}

// As mesmas linhas como frases ("Km excedente: 120 km = R$ 96,00")
export function frasesDosExtras(pedido) {
  return linhasDosExtras(pedido).map(([rotulo, valor]) => rotulo + ': ' + valor)
}

// Há algo para mostrar no resumo (km, combustível, extras ou o aviso)? O fluxo sem nada anotado não mostra nada.
export function temResumoDeExtras(pedido) {
  return linhasDaRetiradaEDevolucao(pedido).length > 0 || linhasDosExtras(pedido).length > 0
    || Boolean(avisoDoCombustivel(pedido))
}

// O aviso de combustível vem calculado do back (regra gravada no pedido); não há cobrança automática
export function avisoDoCombustivel(pedido) {
  return pedido.combustivelAbaixoDoCombinado ? 'Combustível abaixo do combinado' : null
}

// Texto do aviso depois de registrar a devolução
export function textoDaDevolucao(pedido) {
  const partes = frasesDosExtras(pedido).filter((frase) => !frase.startsWith('Total dos extras'))
  const aviso = avisoDoCombustivel(pedido)
  if (aviso) partes.push(aviso)
  return partes.length ? partes.join('. ') + '.' : undefined
}

// ===================== PRÉVIA E CORREÇÃO DA DEVOLUÇÃO =====================

// Corpo da prévia (o mesmo da devolução), ou null enquanto falta a data ou o km está errado
export function corpoDaPrevia(devolucaoReal, km, combustivel, kmRetirada) {
  if (!devolucaoReal || erroDoKm(km, kmRetirada)) return null
  return corpoDaDevolucao(devolucaoReal, km, combustivel)
}

// As linhas da prévia que a equipe vê antes de confirmar: "Km rodado: 520 km", os extras e o total deles
export function linhasDaPrevia(previa) {
  const linhas = []
  if (temValor(previa.kmRodado)) linhas.push('Km rodado: ' + km(previa.kmRodado))
  if (previa.kmExcedente > 0) linhas.push('Km excedente: ' + km(previa.kmExcedente) + ' = ' + formatarMoedaComEspaco(previa.valorKmExtra))
  if (previa.horasAtraso > 0) linhas.push('Atraso: ' + previa.horasAtraso + ' h = ' + formatarMoedaComEspaco(previa.valorAtraso))
  linhas.push(Number(previa.valorExtras) > 0 ? 'Total dos extras: ' + formatarMoedaComEspaco(previa.valorExtras) : 'Sem extras')
  return linhas
}

// A segunda confirmação quando há extras; null sem extras (a devolução sai no primeiro toque)
export function perguntaDosExtras(previa) {
  if (!previa || !(Number(previa.valorExtras) > 0)) return null
  return 'Confirmar a devolução com ' + formatarMoedaComEspaco(previa.valorExtras) + ' de extras?'
}

// Os campos da caixa: na correção (só o dono), o que foi gravado; na devolução, vazios (a data vem de fora)
export function camposDaDevolucao(pedido, corrigindo) {
  if (!corrigindo) return { quando: '', km: '', combustivel: '' }
  return {
    quando: String(pedido.devolucaoReal || '').slice(0, 16),
    km: temValor(pedido.kmDevolucao) ? String(pedido.kmDevolucao) : '',
    combustivel: pedido.combustivelDevolucao || '',
  }
}
