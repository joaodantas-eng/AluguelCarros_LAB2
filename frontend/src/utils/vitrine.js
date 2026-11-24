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

// "SUVs", "Sedãs", "Hatchs"; sem categoria, "Todos os carros"
export function nomePlural(codigo) {
  const categoria = categoriaPorCodigo(codigo)
  return categoria ? categoria.nome + 's' : 'Todos os carros'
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
