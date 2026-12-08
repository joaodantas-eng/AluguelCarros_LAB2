// Textos da página do carro, da revisão do pedido e do pedido enviado (sem React, para testar).
import { rotuloData } from './datas'
import { formatarMoeda, formatarPreco } from './formatar'

// "2 diárias × R$ 219" ou "1 diária × R$ 129,50"
export function contaDiarias(quantidade, valorDiaria) {
  return quantidade + (quantidade === 1 ? ' diária' : ' diárias') + ' × ' + formatarPreco(valorDiaria)
}

// O total sem o desconto e sem os adicionais (diárias × diária), em centavos para não somar errado
export function subtotalDe(valorTotal, valorDesconto, valorAdicionais = 0) {
  const centavos = (valor) => Math.round(Number(valor || 0) * 100)
  return (centavos(valorTotal) + centavos(valorDesconto) - centavos(valorAdicionais)) / 100
}

// Rótulo e valor da linha do desconto por período, ou null sem desconto:
// ["Desconto de 10% (7 diárias ou mais)", "−R$ 90,30"]. A faixa (7 ou 30) é a que deu o desconto, vinda do back.
export function linhaDoDesconto({ descontoPct, valorDesconto, faixaDescontoDias }) {
  if (!descontoPct) return null
  return [
    'Desconto de ' + descontoPct + '% (' + faixaDescontoDias + ' diárias ou mais)',
    '−' + formatarMoeda(valorDesconto),
  ]
}

// "Desconto de 10% (7 diárias ou mais): −R$ 90,30", ou null sem desconto
export function textoDoDesconto(pedido) {
  const linha = linhaDoDesconto(pedido)
  return linha ? linha[0] + ': ' + linha[1] : null
}

// "2 diárias × R$ 219 = R$ 438 no total"; com desconto:
// "7 diárias × R$ 129 = R$ 903. Desconto de 10% (7 diárias ou mais): −R$ 90,30. R$ 812,70 no total"
export function textoDisponibilidade(quantidade, valorDiaria, valorTotal, descontoPct, valorDesconto, faixaDescontoDias) {
  const desconto = textoDoDesconto({ descontoPct, valorDesconto, faixaDescontoDias })
  if (!desconto) return contaDiarias(quantidade, valorDiaria) + ' = ' + formatarPreco(valorTotal) + ' no total'
  return contaDiarias(quantidade, valorDiaria) + ' = ' + formatarPreco(subtotalDe(valorTotal, valorDesconto)) + '. '
    + desconto + '. ' + formatarPreco(valorTotal) + ' no total'
}

// Linhas do valor: a conta das diárias (sem o desconto e sem os adicionais), a linha do desconto quando há e uma
// linha por adicional escolhido (["Cadeirinha infantil", "R$ 75"]). Com mais de uma linha, o total vai à parte.
export function linhasDoValor(pedido) {
  const desconto = linhaDoDesconto(pedido)
  const adicionais = pedido.adicionais || []
  const linhas = [[
    contaDiarias(pedido.quantidadeDiarias, pedido.valorDiaria),
    formatarPreco(subtotalDe(pedido.valorTotal, desconto ? pedido.valorDesconto : 0,
      adicionais.length > 0 ? pedido.valorAdicionais : 0)),
  ]]
  if (desconto) linhas.push(desconto)
  for (const adicional of adicionais) linhas.push([adicional.nome, formatarPreco(adicional.valorTotal)])
  return linhas
}

// O total tem linha própria quando há desconto ou adicionais (senão, a conta das diárias já é o total)
export function temTotalAParte(pedido) {
  return linhasDoValor(pedido).length > 1
}

// Aviso da revisão: aprovado vem de saiAprovado(...); a caução entra no texto só quando o carro tem
export function avisoDoPedido(aprovado, caucao) {
  const pagamento = 'o pagamento' + (caucao ? ' e a caução de ' + formatarPreco(caucao) : '') + ' na retirada.'
  if (aprovado) {
    return { titulo: 'Seu pedido já sai aprovado.', texto: 'Você combina ' + pagamento }
  }
  return {
    titulo: 'Você ainda não paga nada.',
    texto: 'A locadora confere seus documentos, responde pelo WhatsApp se aprova, e combina ' + pagamento,
  }
}

// "12345678909" (ou com pontuação) -> "***.456.789-**"
export function mascararCpf(cpf) {
  const d = String(cpf || '').replace(/\D/g, '')
  return '***.' + d.slice(3, 6) + '.' + d.slice(6, 9) + '-**'
}

const DOCUMENTOS = {
  CNH: { icone: 'cnh', texto: 'CNH válida (frente e verso)' },
  COMPROVANTE_RESIDENCIA: { icone: 'documento', texto: 'Comprovante de residência' },
  COMPROVANTE_RENDA: { icone: 'documento', texto: 'Comprovante de renda' },
}

// Documentos que a pessoa manda pelo WhatsApp. A caução não é documento (aparece à parte, com o valor);
// "outro" usa a observação da locadora quando ela escreveu uma.
export function documentosDoCarro(carro) {
  return (carro.documentosExigidos || [])
    .filter((codigo) => codigo !== 'CAUCAO')
    .map((codigo) => {
      if (codigo !== 'OUTRO') return DOCUMENTOS[codigo]
      const texto = (carro.observacaoDocumentos || '').trim()
      return { icone: 'documento', texto: texto || 'Outro documento (a locadora explica pelo WhatsApp)' }
    })
    .filter(Boolean)
}

// Linhas do chaveiro de resumo: datas, a conta das diárias, o desconto, os adicionais e a caução (fora do total)
// quando houver
export function linhasDoResumo(pedido) {
  const linhas = [
    ['Retirada', rotuloData(pedido.retirada)],
    ['Devolução', rotuloData(pedido.devolucao)],
    ...linhasDoValor(pedido),
  ]
  if (pedido.caucao) linhas.push(['Caução (devolvida no fim)', formatarPreco(pedido.caucao)])
  return linhas
}
