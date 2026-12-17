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
  const celular = erroDoCelular(dados.celular)
  if (celular) erros.celular = celular
  return erros
}

// O celular precisa do DDD e do número: 10 ou 11 dígitos (null quando está certo). Usado também no Perfil.
export function erroDoCelular(celular) {
  const digitos = soDigitos(celular).length
  return digitos === 10 || digitos === 11 ? null : 'Digite o DDD e o número (10 ou 11 números).'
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
