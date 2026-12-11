// Adicionais do pedido (cadeirinha, motorista extra, entrega...), sem React, para testar.
// O cálculo é o mesmo do back-end (RegrasAluguel.valorDoAdicional): valor × diárias (POR_DIA) ou o valor uma vez
// (POR_ALUGUEL), e o desconto por período não vale para os adicionais.
import { formatarMoeda, lerReais } from './formatar'

export const MAXIMO_ADICIONAIS = 10

const COBRANCAS = { POR_DIA: 'por dia', POR_ALUGUEL: 'por aluguel' }

export const OPCOES_COBRANCA = [
  { codigo: 'POR_DIA', nome: 'Por dia' },
  { codigo: 'POR_ALUGUEL', nome: 'Por aluguel' },
]

// "Cadeirinha infantil · R$ 15,00 por dia"
export function rotuloDoAdicional(adicional) {
  return adicional.nome + ' · ' + formatarMoeda(adicional.valor) + ' ' + (COBRANCAS[adicional.cobranca] || '')
}

const centavos = (valor) => Math.round(Number(valor || 0) * 100)

// Quanto o adicional custa no aluguel, em reais (a conta é feita em centavos para não somar errado)
export function valorDoAdicional(adicional, diarias) {
  const vezes = adicional.cobranca === 'POR_DIA' ? diarias : 1
  return (centavos(adicional.valor) * vezes) / 100
}

// Marca ou desmarca o adicional na lista de ids escolhidos
export function alternarAdicional(ids, id) {
  return ids.includes(id) ? ids.filter((outro) => outro !== id) : [...ids, id]
}

// O carro da vitrine (sem adicionais no total) com os adicionais escolhidos: as linhas { nome, valorTotal } na ordem
// da locadora, a soma e o total. É o mesmo total que o back-end grava no pedido.
export function comAdicionais(carro, ids) {
  const escolhidos = (carro.adicionais || []).filter((a) => ids.includes(a.id))
  const linhas = escolhidos.map((a) => ({ nome: a.nome, valorTotal: valorDoAdicional(a, carro.quantidadeDiarias) }))
  const soma = linhas.reduce((total, linha) => total + centavos(linha.valorTotal), 0)
  return {
    ...carro,
    adicionais: linhas,
    valorAdicionais: soma / 100,
    valorTotal: (centavos(carro.valorTotal) + soma) / 100,
  }
}

// Mesmas regras e mensagens do back-end (AdicionalService); null quando está tudo certo
export function erroDoAdicional({ nome, valor, cobranca }) {
  const nomeLimpo = String(nome || '').trim()
  if (nomeLimpo.length < 2 || nomeLimpo.length > 40) return 'O nome do adicional precisa ter de 2 a 40 caracteres'
  // lerReais dá NaN para mais de duas casas ou texto que não é valor
  const numero = lerReais(valor)
  if (!(numero >= 0.01 && numero <= 9999.99)) return 'O valor vai de R$ 0,01 a R$ 9.999,99'
  if (!COBRANCAS[cobranca]) return 'Escolha se a cobrança é por dia ou por aluguel'
  return null
}

// Do formulário para o corpo do POST/PUT de /locadora/adicionais
export function adicionalDoFormulario({ nome, valor, cobranca, ativo }) {
  return { nome: String(nome || '').trim(), valor: lerReais(valor), cobranca, ativo: Boolean(ativo) }
}

// Do adicional salvo para o formulário de edição
export function adicionalParaFormulario(adicional) {
  return { nome: adicional.nome, valor: String(adicional.valor), cobranca: adicional.cobranca, ativo: adicional.ativo }
}

// O limite conta todos os adicionais da locadora, ativos e inativos
export function podeCriarAdicional(lista) {
  return (lista || []).length < MAXIMO_ADICIONAIS
}

// Corpo do PUT para ativar ou desativar: o mesmo caminho do formulário, com o valor como número
export function corpoDoAdicional(adicional, ativo) {
  return adicionalDoFormulario({ ...adicionalParaFormulario(adicional), ativo })
}
