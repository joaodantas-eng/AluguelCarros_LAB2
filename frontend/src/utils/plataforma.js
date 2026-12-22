// Regras e textos do painel da plataforma, sem React, para testar.
import { soDigitos } from './mascaras'
import { primeiroNome } from './vitrine'

export const LOCADORA_VAZIA = {
  cnpj: '',
  nome: '',
  slug: '',
  endereco: '',
  telefone: '',
  whatsapp: '',
  donoNome: '',
  donoEmail: '',
}

// "Locadora São João Ltda." -> "locadora-sao-joao-ltda": o endereço da vitrine sugerido a partir do nome
export function sugerirSlug(nome) {
  return arrumarSlug(nome).slice(0, 60).replace(/^-+|-+$/g, '')
}

// Enquanto a pessoa digita: sem acento, espaço vira hífen. O hífen do fim fica (ela pode estar no meio da palavra).
export function arrumarSlug(texto) {
  return String(texto || '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+/, '')
    .slice(0, 60)
}

// Só letras e números, em maiúsculas: desde julho de 2026 o CNPJ pode ter letras
export function limparCnpj(texto) {
  return String(texto || '')
    .replace(/[^0-9a-z]/gi, '')
    .toUpperCase()
}

// "11222333000181" -> "11.222.333/0001-81"; incompleto fica como veio
export function formatarCnpj(cnpj) {
  const c = limparCnpj(cnpj)
  return c.length === 14 ? c.replace(/(.{2})(.{3})(.{3})(.{4})(.{2})/, '$1.$2.$3/$4-$5') : String(cnpj || '')
}

export function corpoDaLocadora(dados) {
  return {
    ...dados,
    cnpj: limparCnpj(dados.cnpj),
    slug: sugerirSlug(dados.slug),
    telefone: soDigitos(dados.telefone),
    whatsapp: soDigitos(dados.whatsapp),
  }
}

// O que o CNPJ encontrado preenche: só os campos que ainda estão vazios, para não apagar o que foi digitado
export function preencherComEmpresa(dados, empresa) {
  const nome = dados.nome || empresa.nomeFantasia || empresa.razaoSocial || ''
  return { ...dados, nome, slug: dados.slug || sugerirSlug(nome), endereco: dados.endereco || empresa.endereco || '' }
}

// Mensagem para o dono com tudo que ele precisa para começar
export function mensagemDeAcesso(locadora, senha, origem) {
  return (
    'Olá, ' + primeiroNome(locadora.donoNome) + '! O site da ' + locadora.nome + ' está pronto.\n\n' +
    'Área da equipe: ' + origem + '/equipe/entrar\n' +
    'E-mail: ' + locadora.donoEmail + '\n' +
    'Senha provisória: ' + senha + '\n\n' +
    'Troque a senha em Minha conta. O endereço para seus clientes é ' + origem + '/l/' + locadora.slug
  )
}
