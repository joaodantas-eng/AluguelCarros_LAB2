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

// ===================== EQUIPE E MODELO DA LOCADORA =====================

export const LIMITE_MODELO = 50000
export const URL_VALIDADOR = 'https://validar.iti.gov.br'

// Idêntica a ModeloContrato.CAMPOS no back-end (mesma ordem)
export const CAMPOS_CONTRATO = [
  'locadora.nome', 'locadora.cnpj', 'locadora.endereco', 'locadora.regras',
  'carro.marca', 'carro.modelo', 'carro.ano', 'carro.cor', 'carro.placa', 'carro.numeroFrota',
  'pedido.numero', 'pedido.retirada', 'pedido.devolucao', 'pedido.diarias', 'pedido.valorDiaria',
  'pedido.subtotal', 'pedido.desconto', 'pedido.total', 'pedido.caucao', 'pedido.itensIncluidos',
  'pedido.adicionais', 'regras.combustivel', 'regras.km', 'regras.franquia', 'regras.atraso',
  'cliente.nome', 'cliente.cpf', 'cliente.endereco', 'cliente.cnh', 'cliente.rg',
  'contrato.codigo', 'contrato.data',
]

// Dados de exemplo da prévia do modelo (nada disso é de gente de verdade)
export const EXEMPLO_PREVIA = {
  'locadora.nome': 'Locadora Exemplo',
  'locadora.cnpj': '12.345.678/0001-90',
  'locadora.endereco': 'Av. Exemplo, 1000, Centro, Belo Horizonte',
  'locadora.regras': 'Devolver com o tanque no mesmo nível.',
  'carro.marca': 'Fiat',
  'carro.modelo': 'Argo',
  'carro.ano': '2023',
  'carro.cor': 'Branco',
  'carro.placa': 'ABC1D23',
  'carro.numeroFrota': '12',
  'pedido.numero': '1234',
  'pedido.retirada': '10/12/2026 às 09:00',
  'pedido.devolucao': '13/12/2026 às 09:00',
  'pedido.diarias': '3',
  'pedido.valorDiaria': 'R$ 150,00',
  'pedido.subtotal': 'R$ 450,00',
  'pedido.desconto': 'Sem desconto',
  'pedido.total': 'R$ 545,00',
  'pedido.caucao': 'R$ 500,00',
  'pedido.itensIncluidos': 'Cadeirinha de bebê',
  'pedido.adicionais': 'Cadeirinha infantil (R$ 45,00); Motorista extra (R$ 50,00)',
  'regras.combustivel': 'Devolva com o mesmo nível de combustível',
  'regras.km': 'Até 200 km por dia; acima disso, R$ 0,80 por km',
  'regras.franquia': 'Franquia do seguro: R$ 2.000,00',
  'regras.atraso': 'Atraso: R$ 25,00 por hora',
  'cliente.nome': 'Maria Exemplo',
  'cliente.cpf': '123.456.789-09',
  'cliente.endereco': 'Rua das Flores, 100, Centro, Belo Horizonte',
  'cliente.cnh': '12345678901',
  'cliente.rg': 'MG1234567',
  'contrato.codigo': 'AC-EXEMPLO-0001',
  'contrato.data': '03/12/2026',
}

// Troca cada {campo} pelo valor do exemplo; valor vazio ou campo sem valor vira "não se aplica"
// (como o back-end faz). Espaços e quebras de linha do texto ficam como estão.
export function preencherPrevia(texto, exemplo) {
  return texto.replace(/\{([^{}]*)\}/g, (_, campo) => {
    const valor = exemplo[campo]
    return valor == null || String(valor).trim() === '' ? 'não se aplica' : valor
  })
}

// Modelo próprio (não o padrão) que não cita {pedido.adicionais}, com algum adicional ativo: o total do contrato
// inclui os adicionais, mas o texto não diz quais são. Devolve o aviso, ou null.
export function avisoContratoSemAdicionais({ modelo, padrao, adicionais }) {
  if (padrao) return null
  if (String(modelo || '').includes('{pedido.adicionais}')) return null
  if (!(adicionais || []).some((a) => a.ativo)) return null
  return 'Seu contrato não cita os adicionais. Insira o campo {pedido.adicionais} para o total fechar no papel.'
}

const ROTULOS_EQUIPE = {
  AGUARDANDO_CLIENTE: { texto: 'Aguardando o cliente', tom: 'espera' },
  ASSINADO_CLIENTE: { texto: 'Assinado pelo cliente — falta a locadora', tom: 'atencao' },
  COMPLETO: { texto: 'Contrato completo', tom: 'ok' },
  ASSINADO_BALCAO: { texto: 'Assinado no balcão', tom: 'ok' },
}

// Etiqueta do contrato no cartão do pedido da equipe; sem situação conhecida, nada
export function rotuloContratoEquipe(situacao) {
  return ROTULOS_EQUIPE[situacao] || null
}

// A retirada só sai com o contrato assinado pelas duas partes (ou no balcão); o back-end também confere
export function retiradaLiberada(situacao) {
  return situacao === 'COMPLETO' || situacao === 'ASSINADO_BALCAO'
}

// Pedido antigo, já retirado ou devolvido sem contrato, não mostra nada sobre contrato (e não trava nada)
export function mostrarContratoNoPedido(pedido) {
  if (!pedido.situacaoContrato) return false
  const encerrado = pedido.status === 'RETIRADO' || pedido.status === 'DEVOLVIDO'
  return !(encerrado && pedido.situacaoContrato === 'AGUARDANDO_CLIENTE')
}

export const AVISO_CONFERIDO_POR_CODIGO =
  'Atenção: o site não conseguiu confirmar que este arquivo é idêntico ao contrato gerado. Confira o texto antes de assinar.'

// O arquivo do cliente só bateu pelo código do contrato (não pelos bytes): a equipe precisa ler antes de assinar
export function avisoConferenciaEquipe(pedido) {
  const situacao = pedido.situacaoContrato
  if (!pedido.contratoConferidoPorCodigo) return null
  return situacao === 'ASSINADO_CLIENTE' || situacao === 'COMPLETO' ? AVISO_CONFERIDO_POR_CODIGO : null
}
