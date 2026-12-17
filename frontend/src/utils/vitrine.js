// Funções da vitrine nova (início e carros da categoria), sem React, para poder testar.
import { categoriaPorCodigo } from './categorias'
import { paraParametro, rotuloDia } from './datas'

const COMPARAR = {
  menor: (a, b) => Number(a.valorDiaria) - Number(b.valorDiaria),
  maior: (a, b) => Number(b.valorDiaria) - Number(a.valorDiaria),
  novo: (a, b) => (b.ano || 0) - (a.ano || 0) || Number(a.valorDiaria) - Number(b.valorDiaria),
}

// Ordem da lista: os livres primeiro e os ocupados no fim; dentro de cada grupo, a ordem escolhida
// (ordem: 'menor' (padrão) | 'maior' | 'novo'). Devolve uma lista nova.
export function ordenarCarros(carros, ordem = 'menor') {
  const comparar = COMPARAR[ordem] || COMPARAR.menor
  return [...carros].sort((a, b) => Number(a.livre === false) - Number(b.livre === false) || comparar(a, b))
}

// "12 a 14 dez", "30 nov a 2 dez" ou "12 dez" (mesmo dia)
export function rotuloPeriodo(retirada, devolucao) {
  const inicio = rotuloDia(retirada)
  const fim = rotuloDia(devolucao)
  if (inicio === fim) return inicio
  if (retirada.getMonth() === devolucao.getMonth() && retirada.getFullYear() === devolucao.getFullYear()) {
    return retirada.getDate() + ' a ' + fim
  }
  return inicio + ' a ' + fim
}

// Nome da categoria no meio da frase, sem plural inventado: "hatch", "sedã", "SUV" (sigla fica maiúscula)
function nomeNaFrase(categoria) {
  return categoria.nome === categoria.nome.toUpperCase() ? categoria.nome : categoria.nome.toLowerCase()
}

// Título da lista: "Carros hatch", "Carros SUV"; sem categoria, "Todos os carros"
export function tituloDaCategoria(codigo) {
  const categoria = categoriaPorCodigo(codigo)
  return categoria ? 'Carros ' + nomeNaFrase(categoria) : 'Todos os carros'
}

// Botão que abre a lista: "Ver carros hatch"; sem categoria, "Ver todos os carros"
export function rotuloVerCarros(codigo) {
  const categoria = categoriaPorCodigo(codigo)
  return categoria ? 'Ver carros ' + nomeNaFrase(categoria) : 'Ver todos os carros'
}

// Quanto a etiqueta balança antes de abrir a lista: 250 ms; nada com movimento reduzido
export const ATRASO_DO_BALANCO_MS = 250

export function atrasoAntesDeAbrir(movimentoReduzido) {
  return movimentoReduzido ? 0 : ATRASO_DO_BALANCO_MS
}

// A lista tem algum filtro que a pessoa pode limpar (categoria, câmbio ou busca)?
export function temFiltros(parametros) {
  return ['categoria', 'cambio', 'busca'].some((nome) => (parametros.get(nome) || '').trim() !== '')
}

// Os mesmos parâmetros sem os filtros (as datas e a ordem ficam)
export function semFiltros(parametros) {
  const proximos = new URLSearchParams(parametros)
  ;['categoria', 'cambio', 'busca'].forEach((nome) => proximos.delete(nome))
  return proximos
}

export function contagemLivres(quantidade) {
  if (quantidade === 0) return 'Nenhum carro livre nas suas datas'
  if (quantidade === 1) return '1 carro livre nas suas datas'
  return quantidade + ' carros livres nas suas datas'
}

// Endereço de uma tela da vitrine com os filtros (os vazios ficam de fora) e sempre com as datas
export function enderecoVitrine(caminho, retirada, devolucao, filtros = {}) {
  const parametros = new URLSearchParams()
  Object.entries(filtros).forEach(([chave, valor]) => {
    if (valor !== undefined && valor !== null && valor !== '') parametros.set(chave, valor)
  })
  parametros.set('retirada', paraParametro(retirada))
  parametros.set('devolucao', paraParametro(devolucao))
  return caminho + '?' + parametros.toString()
}

export function primeiroNome(nome) {
  return (nome || '').trim().split(/\s+/)[0]
}
