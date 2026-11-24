// Textos da página do carro, da revisão do pedido e do pedido enviado (sem React, para testar).
import { rotuloData } from './datas'
import { formatarPreco } from './formatar'

// "2 diárias × R$ 219" ou "1 diária × R$ 129,50"
export function contaDiarias(quantidade, valorDiaria) {
  return quantidade + (quantidade === 1 ? ' diária' : ' diárias') + ' × ' + formatarPreco(valorDiaria)
}

// "2 diárias × R$ 219 = R$ 438 no total"
export function textoDisponibilidade(quantidade, valorDiaria, valorTotal) {
  return contaDiarias(quantidade, valorDiaria) + ' = ' + formatarPreco(valorTotal) + ' no total'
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

// Linhas do chaveiro de resumo: datas, a conta das diárias e a caução (fora do total) quando houver
export function linhasDoResumo({ retirada, devolucao, quantidadeDiarias, valorDiaria, valorTotal, caucao }) {
  const linhas = [
    ['Retirada', rotuloData(retirada)],
    ['Devolução', rotuloData(devolucao)],
    [contaDiarias(quantidadeDiarias, valorDiaria), formatarPreco(valorTotal)],
  ]
  if (caucao) linhas.push(['Caução (devolvida no fim)', formatarPreco(caucao)])
  return linhas
}
