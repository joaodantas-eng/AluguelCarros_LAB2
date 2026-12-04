// Regras e textos do contrato de locação do cliente (sem React, para testar).

export const LIMITE_CONTRATO = 10 * 1024 * 1024

// Mesmas regras e mensagens do back-end: o texto depois de aparar os espaços, a CNH só com dígitos
export function validarDadosContrato({ endereco, cnh, rg }) {
  const enderecoLimpo = (endereco || '').trim()
  if (enderecoLimpo.length < 10 || enderecoLimpo.length > 200) return 'Informe o endereço completo'
  if ((cnh || '').replace(/\D/g, '').length !== 11) return 'O número da CNH tem 11 dígitos'
  const rgLimpo = (rg || '').trim()
  if (rgLimpo.length < 3 || rgLimpo.length > 20) return 'Informe o RG'
  return null
}

// Confere antes de enviar; o back-end confere de novo pelos bytes do arquivo
export function conferirArquivoContrato(arquivo) {
  if (arquivo.size > LIMITE_CONTRATO) return 'O contrato pode ter no máximo 10 MB'
  const ehPdf = arquivo.type === 'application/pdf' || /\.pdf$/i.test(arquivo.name || '')
  if (!ehPdf) return 'Envie o contrato em PDF'
  return null
}

const ETAPAS = {
  AGUARDANDO_CLIENTE: { texto: 'Falta assinar o contrato', acao: 'Assinar contrato' },
  ASSINADO_CLIENTE: { texto: 'Contrato assinado por você. Falta a assinatura da locadora.', acao: null },
  COMPLETO: { texto: 'Contrato assinado', acao: 'Baixar contrato' },
  ASSINADO_BALCAO: { texto: 'Contrato assinado na locadora', acao: null },
}

// O que o cartão do aluguel mostra sobre o contrato; sem situação, nada
export function etapaDoContratoCliente(situacao) {
  return ETAPAS[situacao] || null
}

// Baixa o arquivo pelo navegador: link temporário com download, e libera a URL em seguida
export function baixarArquivo(blob, nome) {
  if (!blob) return // sessão vencida: o redirecionamento para o login já aconteceu
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = nome
  document.body.appendChild(link)
  link.click()
  link.remove()
  // Safari do iPhone corta o download se a URL for liberada na hora
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

// Chave do localStorage por cliente: o id é o "sub" do token JWT. Sem token legível, sem chave.
export function chaveContrato(slug, token) {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    const { sub } = JSON.parse(atob(payload))
    return sub ? 'alugacar.contrato.' + slug + '.' + sub : null
  } catch {
    return null
  }
}
