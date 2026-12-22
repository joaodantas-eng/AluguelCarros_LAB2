// Mesma regra de Aprovacao.saiAprovado, no back-end: diz se o pedido novo já nasce aprovado.
// situacao: AGUARDANDO | APROVADO | BLOQUEADO; cliente sem login conta como AGUARDANDO.
export function saiAprovado(modo, situacao, aprovacaoPropria) {
  const situacaoReal = situacao || 'AGUARDANDO'
  if (modo === 'POR_CLIENTE') return situacaoReal === 'APROVADO'
  if (modo === 'MISTO') return situacaoReal === 'APROVADO' && !aprovacaoPropria
  return false
}

// Nos modos "aprovar o cliente uma vez" e "misto" a equipe aprova o cadastro; no "pedido por pedido", não
export function aprovaPorCliente(modo) {
  return modo === 'POR_CLIENTE' || modo === 'MISTO'
}

// Documentos que o carro pede (documentosExigidos do pedido), na ordem da caixa de aprovar:
// [código, texto da caixa de marcar, nome na mensagem do WhatsApp]. A caução não é documento: é combinada.
const DOCUMENTOS = [
  ['CNH', 'CNH recebida', 'CNH'],
  ['COMPROVANTE_RESIDENCIA', 'Comprovante de residência recebido', 'comprovante de residência'],
  ['COMPROVANTE_RENDA', 'Comprovante de renda recebido', 'comprovante de renda'],
  ['CAUCAO', 'Caução combinada', 'caução'],
  ['OUTRO', 'Outro documento recebido', 'outro documento (explicamos a seguir)'],
]

// Uma caixa de marcar por documento pedido, sempre na mesma ordem: [{ codigo, rotulo, nome }].
// Código desconhecido fica de fora (e não trava a aprovação).
export function documentosDaAprovacao(documentosExigidos) {
  const exigidos = documentosExigidos || []
  return DOCUMENTOS.filter(([codigo]) => exigidos.includes(codigo)).map(([codigo, rotulo, nome]) => ({
    codigo,
    rotulo,
    nome,
  }))
}

// "Aprovar" só libera com todos os documentos que o carro pede marcados como recebidos (decisão do dono).
// marcados: lista dos códigos marcados. Carro que não pede nada: libera.
export function podeAprovar(documentosExigidos, marcados) {
  const recebidos = marcados || []
  return documentosDaAprovacao(documentosExigidos).every(({ codigo }) => recebidos.includes(codigo))
}
