// Cadastro do cliente (tela de cadastro e revisão do pedido), sem React, para testar.
import { soDigitos } from './mascaras'

export const DADOS_VAZIOS = { nome: '', cpf: '', celular: '', senha: '' }

// O que vai para a API: CPF e celular só com os dígitos (a tela mostra com pontuação)
export function corpoDoCadastro(dados) {
  return { ...dados, cpf: soDigitos(dados.cpf), celular: soDigitos(dados.celular) }
}

// Conferência antes de enviar (o navegador já confere os vazios e a senha curta).
// { campo: mensagem } — vazio quando está tudo certo.
export function errosDoCadastro(dados) {
  const erros = {}
  if (soDigitos(dados.cpf).length !== 11) erros.cpf = 'O CPF tem 11 números.'
  const celular = soDigitos(dados.celular).length
  if (celular !== 10 && celular !== 11) erros.celular = 'Digite o DDD e o número (10 ou 11 números).'
  return erros
}

// Em qual campo a mensagem de erro da API aparece (null quando não é de um campo só)
export function campoDoErro(mensagem) {
  const texto = String(mensagem || '').toLowerCase()
  if (texto.includes('cpf')) return 'cpf'
  if (texto.includes('celular')) return 'celular'
  if (texto.includes('senha')) return 'senha'
  if (texto.includes('nome')) return 'nome'
  return null
}
