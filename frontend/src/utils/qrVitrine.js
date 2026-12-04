import QRCode from 'qrcode'

// Endereço da vitrine da locadora, para onde o QR code aponta
export function urlDaVitrine(origem, slug) {
  return origem + '/l/' + slug
}

// PNG (data URL) grande o bastante para imprimir; margem de 2 módulos para a câmera achar o código
export function gerarQrVitrine(url) {
  return QRCode.toDataURL(url, { width: 640, margin: 2, errorCorrectionLevel: 'M' })
}
