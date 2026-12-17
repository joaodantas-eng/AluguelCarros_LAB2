// Revisão do pedido, sem React, para testar: o rascunho guardado no sessionStorage (para o formulário
// sobreviver à ida ao WhatsApp e à volta) e o motivo de o botão "Enviar pedido" estar desligado.

// Um rascunho por locadora e carro
export function chaveDoRascunho(slug, id) {
  return 'ac-revisao:' + slug + ':' + id
}

// O que fica guardado: nunca a senha
export function rascunhoParaGuardar({ dados, escolhidos, aceitou }) {
  return JSON.stringify({
    dados: { nome: dados.nome, cpf: dados.cpf, celular: dados.celular },
    escolhidos,
    aceitou: Boolean(aceitou),
  })
}

// Lê o rascunho guardado; texto vazio, estragado ou com formato estranho volta null
export function lerRascunho(texto) {
  if (!texto) return null
  let lido
  try {
    lido = JSON.parse(texto)
  } catch {
    return null
  }
  if (!lido || typeof lido !== 'object') return null
  const dados = lido.dados && typeof lido.dados === 'object' ? lido.dados : {}
  const comoTexto = (valor) => (typeof valor === 'string' ? valor : '')
  return {
    dados: { nome: comoTexto(dados.nome), cpf: comoTexto(dados.cpf), celular: comoTexto(dados.celular), senha: '' },
    escolhidos: Array.isArray(lido.escolhidos) ? lido.escolhidos.filter((id) => typeof id === 'number') : [],
    aceitou: lido.aceitou === true,
  }
}

// Por que "Enviar pedido" está desligado (null quando pode enviar). Aparece em texto na barra do rodapé.
export function motivoParaNaoEnviar({ conferido, livre, precisaAceite, aceitou }) {
  if (!conferido) return 'Conferindo os valores…'
  if (!livre) return 'Este carro não está livre nessas datas.'
  if (precisaAceite && !aceitou) return 'Marque que leu e aceita as regras para enviar.'
  return null
}
