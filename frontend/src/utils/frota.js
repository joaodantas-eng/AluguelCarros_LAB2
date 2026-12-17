// Regras e textos da frota e da configuração da locadora (área da equipe), sem React, para testar.

// Os mesmos limites e mensagens do servidor (MidiaService): conferimos antes de enviar
const LIMITES = {
  foto: { bytes: 5 * 1024 * 1024, mensagem: 'A foto pode ter no máximo 5 MB' },
  logo: { bytes: 1024 * 1024, mensagem: 'O logo pode ter no máximo 1 MB' },
}

export const MAXIMO_FOTOS = 8
export const MAXIMO_ITENS = 10
export const MAXIMO_REGRAS = 5000
export const TIPOS_DE_IMAGEM = 'image/jpeg,image/png,image/webp'

// Número do carro como a equipe e o cliente leem: 7 -> "Nº 07"
export function rotuloDaFrota(numero) {
  return 'Nº ' + String(numero).padStart(2, '0')
}

// tipo: 'foto' | 'logo'. Devolve a mensagem de erro ou null quando o tamanho está certo.
// O tipo do arquivo quem confere é o servidor, pelos bytes.
export function erroDoArquivo(arquivo, tipo) {
  const limite = LIMITES[tipo]
  return arquivo.size > limite.bytes ? limite.mensagem : null
}

// Nova ordem das fotos, trocando a foto de lugar com a vizinha (direcao: -1 esquerda, 1 direita)
export function moverFoto(fotos, indice, direcao) {
  const destino = indice + direcao
  if (destino < 0 || destino >= fotos.length) return [...fotos]
  const nova = [...fotos]
  ;[nova[indice], nova[destino]] = [nova[destino], nova[indice]]
  return nova
}

// A caixa "Precisa de aprovação própria" só faz sentido quando a locadora aprova de jeito misto
export function mostrarAprovacaoPropria(modoAprovacao) {
  return modoAprovacao === 'MISTO'
}

const MODOS = {
  POR_PEDIDO: { nome: 'Pedido por pedido', frase: 'a equipe aprova cada pedido.' },
  POR_CLIENTE: { nome: 'Aprovar o cliente uma vez', frase: 'depois de aprovado, os pedidos dele já saem aprovados.' },
  MISTO: { nome: 'Misto', frase: 'como o anterior, mas carros marcados pedem aprovação toda vez.' },
}

export const CODIGOS_DE_MODO = Object.keys(MODOS)

export function textoModoAprovacao(modo) {
  return MODOS[modo]
}

export function contadorDeRegras(texto) {
  return (texto || '').length + ' de ' + MAXIMO_REGRAS
}

// Corpo do AutomovelRequest a partir do formulário (valores de campo viram números; caução vazia vira nula)
export function corpoDoCarro(carro) {
  const caucao = String(carro.caucao ?? '').trim()
  return {
    marca: carro.marca,
    modelo: carro.modelo,
    ano: Number(carro.ano),
    cor: carro.cor,
    placa: carro.placa.trim().toUpperCase(),
    numeroFrota: Number(carro.numeroFrota),
    categoria: carro.categoria,
    cambio: carro.cambio,
    lugares: Number(carro.lugares),
    malas: Number(carro.malas),
    valorDiaria: Number(carro.valorDiaria),
    documentosExigidos: carro.documentosExigidos,
    observacaoDocumentos: carro.observacaoDocumentos,
    codigoFipe: carro.codigoFipe,
    combustivel: carro.combustivel,
    caucao: caucao === '' ? null : Number(caucao),
    itensIncluidos: carro.itensIncluidos.map((item) => item.trim()).filter(Boolean),
    arCondicionado: Boolean(carro.arCondicionado),
    aprovacaoPropria: Boolean(carro.aprovacaoPropria),
  }
}
