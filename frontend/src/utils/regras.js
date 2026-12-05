// Regras claras do aluguel (combustível, km, franquia e atraso), sem React, para testar.
// As frases são as mesmas de RegrasDoAluguel.frases() no back-end.

export const OPCOES_COMBUSTIVEL = [
  { codigo: 'MESMO_NIVEL', nome: 'Mesmo nível da retirada' },
  { codigo: 'TANQUE_CHEIO', nome: 'Tanque cheio' },
  { codigo: 'SEM_REGRA', nome: 'Sem regra de combustível' },
]

const FRASE_COMBUSTIVEL = {
  MESMO_NIVEL: 'Devolva com o mesmo nível de combustível',
  TANQUE_CHEIO: 'Devolva com o tanque cheio',
}

const temValor = (valor) => valor !== null && valor !== undefined && valor !== ''

// 2000 -> "R$ 2.000,00" (sempre com centavos, e com espaço comum, como no back-end e no contrato)
export function dinheiro(valor) {
  return Number(valor)
    .toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })
    .replace(/\s/g, ' ')
}

// Os itens da caixa "Regras do aluguel" ({ icone, texto }); uma regra sem valor não aparece
export function itensDasRegras(regras) {
  if (!regras) return []
  const itens = []
  if (FRASE_COMBUSTIVEL[regras.combustivel]) {
    itens.push({ icone: 'combustivel', texto: FRASE_COMBUSTIVEL[regras.combustivel] })
  }
  if (regras.kmLivre || !temValor(regras.kmLimiteDia) || !temValor(regras.valorKmExcedente)) {
    itens.push({ icone: 'local', texto: 'Quilometragem livre' })
  } else {
    itens.push({
      icone: 'local',
      texto: 'Até ' + regras.kmLimiteDia + ' km por dia; acima disso, ' + dinheiro(regras.valorKmExcedente) + ' por km',
    })
  }
  if (temValor(regras.franquiaSeguro)) {
    itens.push({ icone: 'cadeado', texto: 'Franquia do seguro: ' + dinheiro(regras.franquiaSeguro) })
  }
  if (temValor(regras.taxaAtrasoHora)) {
    itens.push({ icone: 'relogio', texto: 'Atraso: ' + dinheiro(regras.taxaAtrasoHora) + ' por hora' })
  }
  return itens
}

// Só as frases, na mesma ordem
export function frasesDasRegras(regras) {
  return itensDasRegras(regras).map((item) => item.texto)
}

const texto = (valor) => (temValor(valor) ? String(valor) : '')

// Da resposta das configurações para os campos do formulário (texto); sem regras, o padrão
export function regrasParaFormulario(regras) {
  const r = regras || {}
  return {
    combustivel: r.combustivel || 'MESMO_NIVEL',
    kmLivre: r.kmLivre !== false,
    kmLimiteDia: texto(r.kmLimiteDia),
    valorKmExcedente: texto(r.valorKmExcedente),
    franquiaSeguro: texto(r.franquiaSeguro),
    taxaAtrasoHora: texto(r.taxaAtrasoHora),
  }
}

const numero = (valor) => (String(valor ?? '').trim() === '' ? null : Number(valor))

// Do formulário para o corpo do PUT: números, nulo no vazio; com km livre, sem limite nem valor
export function regrasDoFormulario(campos) {
  return {
    combustivel: campos.combustivel,
    kmLivre: campos.kmLivre,
    kmLimiteDia: campos.kmLivre ? null : numero(campos.kmLimiteDia),
    valorKmExcedente: campos.kmLivre ? null : numero(campos.valorKmExcedente),
    franquiaSeguro: numero(campos.franquiaSeguro),
    taxaAtrasoHora: numero(campos.taxaAtrasoHora),
  }
}

// Até R$ 99.999.999,99 e com no máximo 2 casas (o @Digits do back-end)
const MAIOR_VALOR = 99999999.99
function foraDoTamanho(texto, valor) {
  return valor !== null && (valor > MAIOR_VALOR || /\.\d{3,}/.test(String(texto).trim()))
}
const mensagemDoTamanho = (nome) => nome + ' pode ir até R$ 99.999.999,99, com no máximo 2 casas decimais'

// Mesmas regras e mensagens do back-end; null quando está tudo certo
export function erroDasRegras(campos) {
  const r = regrasDoFormulario(campos)
  if (!r.kmLivre) {
    if (r.kmLimiteDia === null) return 'Informe o limite de km por dia'
    if (!Number.isInteger(r.kmLimiteDia) || r.kmLimiteDia < 50 || r.kmLimiteDia > 2000) {
      return 'O limite de km por dia deve ficar entre 50 e 2000'
    }
    if (r.valorKmExcedente === null) return 'Informe o valor por km excedente'
    if (!(r.valorKmExcedente >= 0)) return 'O valor por km excedente não pode ser negativo'
    if (foraDoTamanho(campos.valorKmExcedente, r.valorKmExcedente)) return mensagemDoTamanho('O valor por km excedente')
  }
  if (r.franquiaSeguro !== null && !(r.franquiaSeguro >= 0)) return 'A franquia do seguro não pode ser negativa'
  if (foraDoTamanho(campos.franquiaSeguro, r.franquiaSeguro)) return mensagemDoTamanho('A franquia do seguro')
  if (r.taxaAtrasoHora !== null && !(r.taxaAtrasoHora >= 0)) return 'A taxa por hora de atraso não pode ser negativa'
  if (foraDoTamanho(campos.taxaAtrasoHora, r.taxaAtrasoHora)) return mensagemDoTamanho('A taxa por hora de atraso')
  return null
}

// Desconto por período (% a partir de 7 e de 30 diárias). Na resposta das configurações, nulo = sem desconto.
export function descontosParaFormulario(configuracoes) {
  const c = configuracoes || {}
  return { semana: texto(c.descontoSemanaPct), mes: texto(c.descontoMesPct) }
}

// Do formulário para o objeto "descontos" do PUT; vazio vira nulo (sem desconto)
export function descontosDoFormulario(campos) {
  return { descontoSemanaPct: numero(campos.semana), descontoMesPct: numero(campos.mes) }
}

// Mesma regra e mensagem do back-end; null quando está tudo certo
export function erroDosDescontos(campos) {
  const d = descontosDoFormulario(campos)
  const foraDaFaixa = (pct) => pct !== null && (!Number.isInteger(pct) || pct < 0 || pct > 50)
  if (foraDaFaixa(d.descontoSemanaPct) || foraDaFaixa(d.descontoMesPct)) return 'O desconto deve ficar entre 0 e 50%'
  return null
}
