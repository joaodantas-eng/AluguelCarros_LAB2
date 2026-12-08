import { describe, expect, test } from 'vitest'
import { comprovanteDisponivel, linhasDoComprovante, situacaoDoPagamento, acaoDePagamento, textoDoPagamento } from './pagamento'
import { avisoSemComprovante, frasesDoComprovante } from './pagamento'
import { chavePixDaConfiguracao, pagamentoDoFormulario } from './pagamento'
import { acaoDosExtras, situacaoDosExtras, tituloDoPix } from './pagamento'

const nbsp = (v) => (Array.isArray(v) ? v.map(nbsp) : typeof v === 'string' ? v.replaceAll(' ', ' ') : v)

const aprovado = {
  id: 7,
  status: 'APROVADO',
  situacaoPagamento: 'A_COMBINAR',
  pagoEm: null,
  retirada: '2026-12-12T09:00:00',
  devolucao: '2026-12-19T09:00:00',
  devolucaoReal: null,
  quantidadeDiarias: 7,
  valorDiaria: 129,
  valorTotal: 812.7,
  descontoPct: 10,
  valorDesconto: 90.3,
  faixaDescontoDias: 7,
  caucao: 500,
}

describe('situacaoDoPagamento', () => {
  test('só aparece para pedido aprovado, retirado ou devolvido', () => {
    for (const status of ['EM_ANALISE', 'REPROVADO', 'CANCELADO']) {
      expect(situacaoDoPagamento({ ...aprovado, status })).toBeNull()
    }
    for (const status of ['APROVADO', 'RETIRADO', 'DEVOLVIDO']) {
      expect(situacaoDoPagamento({ ...aprovado, status })).not.toBeNull()
    }
  })

  test('a combinar e pago têm texto e ícone, nunca só cor', () => {
    expect(situacaoDoPagamento(aprovado)).toEqual({ texto: 'Pagamento a combinar', icone: 'dinheiro', tom: 'espera' })
    expect(situacaoDoPagamento({ ...aprovado, situacaoPagamento: 'PAGO' })).toEqual({ texto: 'Pago', icone: 'check', tom: 'ok' })
  })

  test('pedido antigo sem o campo conta como a combinar', () => {
    expect(situacaoDoPagamento({ ...aprovado, situacaoPagamento: undefined }).texto).toBe('Pagamento a combinar')
  })
})

describe('acaoDePagamento (equipe)', () => {
  test('a combinar oferece marcar como pago, com confirmação', () => {
    const acao = acaoDePagamento(aprovado)
    expect(acao.pago).toBe(true)
    expect(acao.botao).toBe('Marcar como pago')
    expect(acao.titulo).toBe('Marcar o pedido nº 7 como pago?')
  })

  test('pago oferece desfazer', () => {
    const acao = acaoDePagamento({ ...aprovado, situacaoPagamento: 'PAGO' })
    expect(acao.pago).toBe(false)
    expect(acao.botao).toBe('Desfazer pagamento')
  })

  test('pedido cancelado que está pago ainda mostra desfazer', () => {
    const acao = acaoDePagamento({ ...aprovado, status: 'CANCELADO', situacaoPagamento: 'PAGO' })
    expect(acao.pago).toBe(false)
    expect(acao.botao).toBe('Desfazer pagamento')
  })

  test('sem ação para pedido que não foi aprovado', () => {
    expect(acaoDePagamento({ ...aprovado, status: 'EM_ANALISE' })).toBeNull()
    expect(acaoDePagamento({ ...aprovado, status: 'CANCELADO' })).toBeNull()
  })
})

describe('textoDoPagamento', () => {
  test('pago mostra o dia', () => {
    expect(nbsp(textoDoPagamento({ ...aprovado, situacaoPagamento: 'PAGO', pagoEm: '2026-12-05T10:30:00' }))).toBe('Pago em 5 dez')
  })
  test('pago sem a data só diz pago', () => {
    expect(textoDoPagamento({ ...aprovado, situacaoPagamento: 'PAGO' })).toBe('Pago')
  })
  test('a combinar', () => {
    expect(textoDoPagamento(aprovado)).toBe('Pagamento a combinar')
  })
})

describe('comprovante', () => {
  test('só para pedido aprovado, retirado ou devolvido', () => {
    expect(comprovanteDisponivel(aprovado)).toBe(true)
    expect(comprovanteDisponivel({ ...aprovado, status: 'DEVOLVIDO' })).toBe(true)
    expect(comprovanteDisponivel({ ...aprovado, status: 'EM_ANALISE' })).toBe(false)
    expect(comprovanteDisponivel({ ...aprovado, status: 'CANCELADO' })).toBe(false)
  })

  test('linhas com desconto e a faixa, caução e pagamento', () => {
    expect(nbsp(linhasDoComprovante(aprovado))).toEqual([
      ['Retirada', 'Sáb, 12 dez · 9h'],
      ['Devolução', 'Sáb, 19 dez · 9h'],
      ['7 diárias × R$ 129', 'R$ 903'],
      ['Desconto de 10% (7 diárias ou mais)', '−R$ 90,30'],
      ['Total', 'R$ 812,70'],
      ['Caução (fora do total)', 'R$ 500'],
      ['Pagamento', 'Pagamento a combinar'],
    ])
  })

  test('com adicionais: as linhas deles antes do total', () => {
    const comAdicional = { ...aprovado, valorTotal: 917.7, valorAdicionais: 105,
      adicionais: [{ nome: 'Cadeirinha infantil', valorTotal: 105 }] }
    expect(nbsp(linhasDoComprovante(comAdicional)).slice(2, 6)).toEqual([
      ['7 diárias × R$ 129', 'R$ 903'],
      ['Desconto de 10% (7 diárias ou mais)', '−R$ 90,30'],
      ['Cadeirinha infantil', 'R$ 105'],
      ['Total', 'R$ 917,70'],
    ])
  })

  test('sem desconto nem caução, e com a devolução real', () => {
    const simples = { ...aprovado, descontoPct: 0, valorDesconto: 0, faixaDescontoDias: null, caucao: null,
      quantidadeDiarias: 2, valorDiaria: 219, valorTotal: 438, status: 'DEVOLVIDO', devolucaoReal: '2026-12-19T08:00:00' }
    const linhas = nbsp(linhasDoComprovante(simples))
    expect(linhas.map((l) => l[0])).toEqual(['Retirada', 'Devolução', 'Devolvido em', '2 diárias × R$ 219', 'Pagamento'])
    expect(linhas[3][1]).toBe('R$ 438')
  })
})

describe('chave Pix nas configurações', () => {
  test('da resposta para o campo', () => {
    expect(chavePixDaConfiguracao({ chavePix: 'a@b.com' })).toBe('a@b.com')
    expect(chavePixDaConfiguracao({ chavePix: null })).toBe('')
    expect(chavePixDaConfiguracao(null)).toBe('')
  })

  test('do campo para o PUT: vazio vira nulo (tira a chave) e o texto vai sem espaços nas pontas', () => {
    expect(pagamentoDoFormulario('  a@b.com ')).toEqual({ chavePix: 'a@b.com' })
    expect(pagamentoDoFormulario('   ')).toEqual({ chavePix: null })
    expect(pagamentoDoFormulario('')).toEqual({ chavePix: null })
  })
})

describe('aviso sem comprovante e regras de pedido antigo', () => {
  test('textos de reprovado, cancelado e em análise', () => {
    expect(avisoSemComprovante({ status: 'REPROVADO' })).toBe('Este pedido foi reprovado. Não há comprovante de aluguel.')
    expect(avisoSemComprovante({ status: 'CANCELADO' })).toBe('Este pedido foi cancelado. Não há comprovante de aluguel.')
    expect(avisoSemComprovante({ status: 'EM_ANALISE' })).toBe('O comprovante fica pronto quando a locadora aprova o pedido.')
  })

  test('sem regras gravadas não há frases (nem "Quilometragem livre")', () => {
    expect(frasesDoComprovante(null)).toEqual([])
    expect(frasesDoComprovante({ combustivel: null, kmLivre: true, kmLimiteDia: null, valorKmExcedente: null, franquiaSeguro: null, taxaAtrasoHora: null })).toEqual([])
  })

  test('com alguma regra gravada, mostra as frases', () => {
    const frases = frasesDoComprovante({ combustivel: 'MESMO_NIVEL', kmLivre: true, kmLimiteDia: null, valorKmExcedente: null, franquiaSeguro: null, taxaAtrasoHora: null })
    expect(frases).toEqual(['Devolva com o mesmo nível de combustível', 'Quilometragem livre'])
  })
})

describe('extras pagos à parte', () => {
  const comExtras = { ...aprovado, status: 'DEVOLVIDO', situacaoPagamento: 'PAGO', pagoEm: '2026-12-05T10:00:00', valorExtras: 81, extrasPagos: false }

  test('extras em aberto aparecem como "a combinar", com o valor', () => {
    expect(nbsp(situacaoDosExtras(comExtras))).toEqual({ texto: 'Extras de R$ 81,00 a combinar', icone: 'dinheiro', tom: 'espera' })
    expect(situacaoDosExtras({ ...comExtras, extrasPagos: true })).toEqual({ texto: 'Extras pagos', icone: 'check', tom: 'ok' })
  })

  test('sem extras, nada sobre extras', () => {
    expect(situacaoDosExtras({ ...comExtras, valorExtras: 0 })).toBeNull()
    expect(situacaoDosExtras(aprovado)).toBeNull()
    expect(acaoDosExtras({ ...comExtras, valorExtras: 0 })).toBeNull()
  })

  test('com extras, o pagamento do aluguel diz que é do aluguel', () => {
    expect(textoDoPagamento(comExtras)).toBe('Aluguel pago em 5 dez')
    expect(textoDoPagamento({ ...comExtras, situacaoPagamento: 'A_COMBINAR', pagoEm: null })).toBe('Aluguel a combinar')
  })

  test('a equipe marca e desfaz o pagamento dos extras', () => {
    const marcar = acaoDosExtras(comExtras)
    expect(marcar.pago).toBe(true)
    expect(marcar.botao).toBe('Marcar extras como pagos')
    expect(nbsp(marcar.titulo)).toBe('Marcar os extras de R$ 81,00 do pedido nº 7 como pagos?')
    const desfazer = acaoDosExtras({ ...comExtras, extrasPagos: true })
    expect(desfazer.pago).toBe(false)
    expect(desfazer.botao).toBe('Desfazer pagamento dos extras')
  })

  test('a caixa Pix diz que é para os extras quando o aluguel já foi pago', () => {
    expect(nbsp(tituloDoPix(comExtras))).toBe('Pague os extras de R$ 81,00 pelo Pix')
    expect(tituloDoPix(aprovado)).toBe('Pague pelo Pix')
    expect(tituloDoPix({ ...comExtras, situacaoPagamento: 'A_COMBINAR' })).toBe('Pague pelo Pix')
  })

  test('o comprovante mostra a situação dos extras', () => {
    const linhas = nbsp(linhasDoComprovante(comExtras))
    expect(linhas.at(-2)).toEqual(['Pagamento', 'Aluguel pago em 5 dez'])
    expect(linhas.at(-1)).toEqual(['Extras', 'Extras de R$ 81,00 a combinar'])
    expect(nbsp(linhasDoComprovante({ ...comExtras, extrasPagos: true })).at(-1)).toEqual(['Extras', 'Extras pagos'])
    expect(linhasDoComprovante(aprovado).at(-1)[0]).toBe('Pagamento')
  })
})
