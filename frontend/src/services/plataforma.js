// Chamadas do painel da plataforma (/plataforma). A sessão do administrador é separada da sessão da equipe e dos
// clientes: fica no sessionStorage, some ao fechar a aba e não vai em nenhuma outra chamada do site.
import { lerResposta } from './api'

const CHAVE = 'sessaoDaPlataforma'
const SEM_SERVIDOR = 'Não foi possível falar com o servidor. Tente de novo em instantes.'

export function temSessaoDaPlataforma() {
  return Boolean(lerToken())
}

export function sairDaPlataforma() {
  try {
    window.sessionStorage.removeItem(CHAVE)
  } catch {
    // sem acesso ao armazenamento: nada para apagar
  }
}

function lerToken() {
  try {
    return window.sessionStorage.getItem(CHAVE)
  } catch {
    return null
  }
}

async function chamar(caminho, metodo = 'GET', corpo = null, token = lerToken()) {
  const headers = { 'Content-Type': 'application/json' }
  if (token) headers.Authorization = 'Bearer ' + token
  let resposta
  try {
    resposta = await fetch('/api/plataforma' + caminho, {
      method: metodo,
      headers,
      body: corpo ? JSON.stringify(corpo) : undefined,
    })
  } catch {
    throw new Error(SEM_SERVIDOR)
  }
  return lerResposta(resposta)
}

export async function entrarNaPlataforma(email, senha) {
  const { token } = await chamar('/login', 'POST', { email: email.trim(), senha }, null)
  window.sessionStorage.setItem(CHAVE, token)
}

export function locadorasDaPlataforma() {
  return chamar('/locadoras')
}

// Devolve { locadora, senha }: a senha provisória do dono só aparece nesta resposta
export function cadastrarLocadora(dados) {
  return chamar('/locadoras', 'POST', dados)
}

export function mudarAtivoDaLocadora(id, ativo) {
  return chamar('/locadoras/' + id + '/ativo', 'PATCH', { ativo })
}

export function gerarSenhaDoDono(id) {
  return chamar('/locadoras/' + id + '/senha-do-dono', 'POST')
}

export function empresaDoCnpj(cnpj) {
  return chamar('/cnpj/' + encodeURIComponent(cnpj))
}
