// Textos e regras da tela "Meus aluguéis" e do perfil (sem React, para testar).

const STATUS = {
  EM_ANALISE: { texto: 'Esperando resposta', icone: 'relogio', tom: 'espera' },
  APROVADO: { texto: 'Aprovado', icone: 'check', tom: 'ok' },
  REPROVADO: { texto: 'Reprovado', icone: 'fechar', tom: 'espera' },
  CANCELADO: { texto: 'Cancelado', icone: 'fechar', tom: 'neutro' },
  RETIRADO: { texto: 'Retirado', icone: 'chave', tom: 'ok' },
  DEVOLVIDO: { texto: 'Devolvido', icone: 'check', tom: 'neutro' },
}

// Todo status tem ícone e texto, nunca só cor
export function statusDoAluguel(status) {
  return STATUS[status] || { texto: status, icone: 'info', tom: 'neutro' }
}

// O que a pessoa pode fazer no cartão. O cancelamento pelo site é só em análise (a API recusa
// o resto); depois de aprovado, o cancelamento se combina com a locadora pelo WhatsApp. Mudar as datas
// também só em análise (a API responde "Só é possível modificar pedidos em análise").
export function acoesDoAluguel(status) {
  const aberto = status === 'EM_ANALISE' || status === 'APROVADO'
  const emAnalise = status === 'EM_ANALISE'
  return { documentos: aberto, cancelar: emAnalise, mudarDatas: emAnalise }
}

const SITUACAO = {
  APROVADO: { texto: 'Cadastro aprovado', icone: 'check', tom: 'ok' },
  AGUARDANDO: { texto: 'Aguardando aprovação da locadora', icone: 'relogio', tom: 'espera' },
  BLOQUEADO: { texto: 'Cadastro bloqueado: fale com a locadora', icone: 'alerta', tom: 'espera' },
}

export function situacaoDoCadastro(situacao) {
  return SITUACAO[situacao] || SITUACAO.AGUARDANDO
}

const PROXIMOS = ['EM_ANALISE', 'APROVADO', 'RETIRADO']

// Divide os pedidos: "proximos" (em análise, aprovado, retirado) com a retirada mais próxima primeiro;
// "anteriores" (devolvido, cancelado, reprovado) com a retirada mais recente primeiro, empate pelo maior id.
// As datas são ISO, então a comparação de texto ordena certo; retirada nula conta como a menor data.
export function separarAlugueis(pedidos) {
  const lista = pedidos || []
  const data = (p) => p.retirada || ''
  const proximos = lista
    .filter((p) => PROXIMOS.includes(p.status))
    .sort((a, b) => data(a).localeCompare(data(b)) || a.id - b.id)
  const anteriores = lista
    .filter((p) => !PROXIMOS.includes(p.status))
    .sort((a, b) => data(b).localeCompare(data(a)) || b.id - a.id)
  return { proximos, anteriores }
}
