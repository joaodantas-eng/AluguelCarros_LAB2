import { rotuloData } from './datas'
import { formatarCpf } from './formatar'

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
