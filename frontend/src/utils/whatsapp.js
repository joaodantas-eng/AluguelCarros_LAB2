import { documentosDaAprovacao } from './aprovacao'
import { rotuloData } from './datas'
import { formatarPreco } from './dinheiro'
import { formatarCpf, formatarDataHora } from './formatar'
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

// Mensagem do botão "Perguntar se ainda quer": pedido aprovado, com o dia da retirada já passado
export function mensagemNaoBuscou(pedido, locadora) {
  return (
    'Olá, ' + primeiroNome(pedido.clienteNome) + '! Aqui é da ' + locadora.nome + '. A retirada do ' +
    pedido.automovelDescricao + ' estava marcada para ' + rotuloData(pedido.retirada) +
    ' e você não veio buscar o carro. Ainda vai querer?'
  )
}

// Mensagem do botão "Avisar pelo WhatsApp" de uma multa ligada a um pedido (o cliente não vê as multas no site).
// Sem o nome da locadora (configurações ainda carregando), a mensagem sai sem o "Aqui é da ...".
export function mensagemMulta(multa, locadora) {
  const nome = String(locadora?.nome || '').trim()
  return (
    'Olá, ' + primeiroNome(multa.clienteNome) + '! ' + (nome ? 'Aqui é da ' + nome + '. ' : '') +
    'Chegou uma multa do período ' +
    'em que o carro estava com você (pedido nº ' + multa.pedidoId + '): ' + multa.descricao + ', em ' +
    formatarDataHora(multa.dataInfracao) + ', no valor de ' + formatarPreco(multa.valor) + '. ' +
    'Podemos combinar o pagamento por aqui?'
  )
}

// "a", "a e b", "a, b e c"
function listar(itens) {
  if (itens.length <= 1) return itens.join('')
  return itens.slice(0, -1).join(', ') + ' e ' + itens[itens.length - 1]
}

// Mensagem do botão "Pedir documentos pelo WhatsApp" da caixa de aprovar: lista os documentos que o carro pede
// (a caução vai à parte, para combinar). Os documentos só passam pelo WhatsApp; o site não guarda nada (LGPD).
// Sem o nome da locadora (configurações ainda carregando), sai sem o "Aqui é da ...".
export function mensagemPedirDocumentos(pedido, locadora) {
  const nomeLocadora = String(locadora?.nome || '').trim()
  const documentos = documentosDaAprovacao(pedido.documentosExigidos)
  const enviar = documentos.filter((d) => d.codigo !== 'CAUCAO').map((d) => d.nome)
  const caucao = documentos.some((d) => d.codigo === 'CAUCAO')
  const texto =
    'Olá, ' + primeiroNome(pedido.clienteNome) + '! ' + (nomeLocadora ? 'Aqui é da ' + nomeLocadora + '. ' : '') +
    'Para aprovar o seu pedido nº ' + pedido.id + ' (' + pedido.automovelDescricao + ')'
  if (enviar.length === 0) return texto + (caucao ? ', vamos combinar a caução por aqui?' : ', vamos conversar por aqui?')
  return texto + ', mande por aqui: ' + listar(enviar) + '.' + (caucao ? ' Também vamos combinar a caução.' : '')
}
