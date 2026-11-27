import { dimensoesReduzidas, LADO_MAXIMO } from './imagem'

// Decodifica, redesenha num canvas menor e grava de novo (a lógica de tamanho está em imagem.js).
// Se o arquivo não for uma imagem que o navegador decodifica (um PDF renomeado, por exemplo),
// ou se algo falhar, devolve o original: quem recusa é o servidor, com a mensagem de sempre.
//
// tipo 'foto': lado maior até 1600 px, JPEG 0,85 (WebP se tiver transparência).
// tipo 'logo': lado maior até 512 px, sempre com transparência preservada (WebP, ou PNG se o navegador não gravar WebP).
export async function reduzirImagem(arquivo, tipo) {
  let bitmap
  try {
    bitmap = await createImageBitmap(arquivo)
    const { largura, altura } = dimensoesReduzidas(bitmap.width, bitmap.height, LADO_MAXIMO[tipo])
    const canvas = document.createElement('canvas')
    canvas.width = largura
    canvas.height = altura
    const contexto = canvas.getContext('2d')
    contexto.drawImage(bitmap, 0, 0, largura, altura)

    const redimensionou = largura !== bitmap.width || altura !== bitmap.height
    const formato = tipo === 'logo' ? 'image/webp' : temTransparencia(arquivo, contexto, largura, altura) ? 'image/webp' : 'image/jpeg'
    const blob = await paraBlob(canvas, formato, tipo === 'logo' ? 0.9 : 0.85)
    if (!blob) return arquivo
    // Sem redução de tamanho e sem ganho de bytes, o original serve
    if (!redimensionou && blob.size >= arquivo.size) return arquivo
    return new File([blob], nomeComExtensao(arquivo.name, blob.type), { type: blob.type })
  } catch {
    return arquivo
  } finally {
    bitmap?.close?.()
  }
}

function paraBlob(canvas, tipo, qualidade) {
  return new Promise((resolve) => canvas.toBlob(resolve, tipo, qualidade))
}

// Só PNG e WebP têm transparência; confere se algum pixel não é opaco
function temTransparencia(arquivo, contexto, largura, altura) {
  if (arquivo.type !== 'image/png' && arquivo.type !== 'image/webp') return false
  const pixels = contexto.getImageData(0, 0, largura, altura).data
  for (let i = 3; i < pixels.length; i += 4) {
    if (pixels[i] < 255) return true
  }
  return false
}

function nomeComExtensao(nome, tipo) {
  const extensao = { 'image/jpeg': 'jpg', 'image/webp': 'webp', 'image/png': 'png' }[tipo] || 'jpg'
  return nome.replace(/\.[^.]+$/, '') + '.' + extensao
}
