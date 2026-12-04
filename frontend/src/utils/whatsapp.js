import { rotuloData } from './datas'
import { formatarCpf } from './formatar'
import { primeiroNome } from './vitrine'

// Número com DDD (10 ou 11 dígitos) ganha o 55 do Brasil; com país, fica como está
export function linkWhatsApp(numero, texto) {
  const digitos = String(numero || '').replace(/\D/g, '')
  const completo = digitos.length === 10 || digitos.length === 11 ? '55' + digitos : digitos
  return 'https://wa.me/' + completo + '?text=' + encodeURIComponent(texto)
}

// Mensagem pronta do botão "Enviar documentos pelo WhatsApp".
// O pedido da API traz o carro em automovelDescricao; marca e modelo separados têm preferência.
export function mensagemDocumentos(pedido, locadora) {
  const carro = pedido.marca ? pedido.marca + ' ' + pedido.modelo : pedido.automovelDescricao
  return (
    'Olá, ' + locadora.nome + '! Fiz o pedido nº ' + pedido.id + ' do ' + carro +
    ' (' + rotuloData(pedido.retirada) + ' até ' + rotuloData(pedido.devolucao) + '). ' +
    'Vou enviar meus documentos por aqui.'
  )
}

// Mensagem pronta do botão do perfil, para o cliente mandar os documentos e ter o cadastro aprovado
export function mensagemCadastro(perfil, locadora) {
  return (
    'Olá, ' + locadora.nome + '! Sou ' + perfil.nome + ' (CPF ' + formatarCpf(perfil.cpf) + ') e criei minha conta no site. ' +
    'Vou enviar minha CNH e os documentos para aprovar meu cadastro.'
  )
}

// Mensagem do botão "Mandar pelo WhatsApp" depois de gerar a senha provisória em Clientes
export function mensagemSenhaProvisoria(cliente, locadora, senha) {
  return (
    'Olá, ' + primeiroNome(cliente.nome) + '! Sua senha provisória do site da ' + locadora.nome + ' é ' + senha +
    '. Entre e troque em Meu perfil.'
  )
}

// Mensagem do link "Esqueci minha senha" na tela de entrar: não leva CPF nem outro dado
export function mensagemEsqueciSenha(locadora) {
  return 'Olá, ' + locadora.nome + '! Esqueci minha senha do site. Pode me ajudar?'
}

// Mensagem do botão "Lembrar pelo WhatsApp" de um pedido aprovado com a retirada chegando
export function mensagemLembrete(pedido, locadora) {
  return (
    'Olá, ' + primeiroNome(pedido.clienteNome) + '! Lembrete da ' + locadora.nome + ': a retirada do ' +
    pedido.automovelDescricao + ' é ' + rotuloData(pedido.retirada) + '. Qualquer dúvida, é só responder aqui.'
  )
}
