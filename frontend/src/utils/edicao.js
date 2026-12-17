// Edição com proteção contra perda: saber se há mudança não salva, ler o id do carro no endereço e achar a
// seção da tela Locadora onde está o erro. Sem React, para testar.

// Valor simples como o formulário mostra: vazio e ausente são iguais, 5 e "5" também
function textoDoValor(valor) {
  return valor === null || valor === undefined ? '' : String(valor)
}

function ehObjeto(valor) {
  return valor !== null && typeof valor === 'object'
}

// true quando o formulário de agora difere do original (campos, listas e objetos dentro deles).
// Digitar e apagar volta a não ter mudança; número digitado ("0") vale o mesmo que o número salvo (0).
export function temMudanca(original, atual) {
  if (Array.isArray(original) || Array.isArray(atual)) {
    const a = Array.isArray(original) ? original : []
    const b = Array.isArray(atual) ? atual : []
    return a.length !== b.length || a.some((item, i) => temMudanca(item, b[i]))
  }
  if (ehObjeto(original) || ehObjeto(atual)) {
    const a = ehObjeto(original) ? original : {}
    const b = ehObjeto(atual) ? atual : {}
    const chaves = new Set([...Object.keys(a), ...Object.keys(b)])
    return [...chaves].some((chave) => temMudanca(a[chave], b[chave]))
  }
  return textoDoValor(original) !== textoDoValor(atual)
}

// O pedaço :id de /equipe/frota/:id. "novo" é o cadastro; um número inteiro positivo é um carro;
// qualquer outra coisa não é carro nenhum (a tela diz "Carro não encontrado.").
export function carroDaRota(parametro) {
  if (parametro === undefined || parametro === 'novo') return { novo: true, id: null, valido: true }
  const id = /^\d+$/.test(parametro) ? Number(parametro) : NaN
  if (!Number.isSafeInteger(id) || id <= 0) return { novo: false, id: null, valido: false }
  return { novo: false, id, valido: true }
}

// Seções recolhíveis da tela Locadora, na ordem da tela; a primeira começa aberta
export const SECOES_DA_LOCADORA = ['dados', 'regras', 'contrato', 'adicionais']

// O erro conferido antes de enviar diz em que seção está, para a tela abrir a seção fechada.
// erroRegras: texto de erroDasRegras ou erroDosDescontos (os dois ficam em "Regras e preços").
export function secaoDoErro({ erroRegras } = {}) {
  return erroRegras ? 'regras' : null
}

// Abre a seção (sem fechar as outras): devolve a lista nova de seções abertas
export function abrirSecao(abertas, secao) {
  if (!secao || abertas.includes(secao)) return abertas
  return [...abertas, secao]
}

// Abre ou fecha a seção conforme o <details> avisou
export function marcarSecao(abertas, secao, aberta) {
  if (aberta) return abrirSecao(abertas, secao)
  return abertas.filter((s) => s !== secao)
}
