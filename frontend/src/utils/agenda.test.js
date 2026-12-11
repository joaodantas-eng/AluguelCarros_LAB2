import { describe, expect, it } from 'vitest'
import {
  colunasDosDias,
  distribuirEmLinhas,
  etiquetaDeAtraso,
  hojeComoTexto,
  linkDoPedido,
  periodoComoTexto,
  posicaoDaFaixa,
  rotuloDaFaixa,
  rotuloDoPeriodo,
  somarDias,
  textoDaFaixa,
} from './agenda'

const pedido = (extra) => ({
  tipo: 'PEDIDO',
  pedidoId: 7,
  status: 'APROVADO',
  cliente: 'Maria Souza',
  inicio: '2026-12-12',
  fim: '2026-12-15',
  atrasado: false,
  motivo: null,
  ...extra,
})

const bloqueio = (extra) => ({
  tipo: 'BLOQUEIO',
  pedidoId: null,
  status: null,
  cliente: null,
  inicio: '2026-12-16',
  fim: '2026-12-17',
  atrasado: false,
  motivo: 'Revisão',
  ...extra,
})

describe('datas da agenda', () => {
  it('hoje vira AAAA-MM-DD na hora local', () => {
    expect(hojeComoTexto(new Date(2026, 11, 8, 23, 30))).toBe('2026-12-08')
    expect(hojeComoTexto(new Date(2027, 0, 3, 0, 5))).toBe('2027-01-03')
  })

  it('soma e subtrai dias, virando o mês e o ano', () => {
    expect(somarDias('2026-12-08', 7)).toBe('2026-12-15')
    expect(somarDias('2026-12-28', 7)).toBe('2027-01-04')
    expect(somarDias('2026-03-02', -7)).toBe('2026-02-23')
  })

  it('o período aparece como "8 dez a 21 dez"', () => {
    expect(rotuloDoPeriodo('2026-12-08', 14)).toBe('8 dez a 21 dez')
    expect(rotuloDoPeriodo('2026-12-28', 14)).toBe('28 dez a 10 jan')
  })
})

describe('colunasDosDias', () => {
  it('uma coluna por dia, com o dia da semana e o de hoje marcado', () => {
    const colunas = colunasDosDias('2026-12-08', 14, '2026-12-10')
    expect(colunas).toHaveLength(14)
    expect(colunas[0]).toEqual({ data: '2026-12-08', semana: 'Ter', dia: 8, mes: 'dez', hoje: false, fimDeSemana: false })
    expect(colunas[2].hoje).toBe(true)
    expect(colunas[4]).toMatchObject({ data: '2026-12-12', semana: 'Sáb', fimDeSemana: true })
    expect(colunas[5]).toMatchObject({ semana: 'Dom', fimDeSemana: true })
    expect(colunas[13].data).toBe('2026-12-21')
  })
})

describe('posicaoDaFaixa', () => {
  it('a coluna de início e a de fim (exclusiva) na grade, contando da coluna 1', () => {
    expect(posicaoDaFaixa(pedido(), '2026-12-08', 14)).toEqual({ coluna: 5, ate: 9, dias: 4 })
  })

  it('uma faixa de um dia ocupa uma coluna', () => {
    expect(posicaoDaFaixa(pedido({ inicio: '2026-12-08', fim: '2026-12-08' }), '2026-12-08', 14)).toEqual({
      coluna: 1,
      ate: 2,
      dias: 1,
    })
  })

  it('corta nas bordas o que passar do período (a API já corta, mas a grade não confia)', () => {
    expect(posicaoDaFaixa(pedido({ inicio: '2026-12-01', fim: '2026-12-30' }), '2026-12-08', 14)).toEqual({
      coluna: 1,
      ate: 15,
      dias: 14,
    })
  })

  it('fora do período não tem posição', () => {
    expect(posicaoDaFaixa(pedido({ inicio: '2026-12-01', fim: '2026-12-07' }), '2026-12-08', 14)).toBeNull()
    expect(posicaoDaFaixa(pedido({ inicio: '2026-12-22', fim: '2026-12-23' }), '2026-12-08', 14)).toBeNull()
  })
})

describe('distribuirEmLinhas', () => {
  it('faixas que dividem um dia (devolve de manhã, retira à tarde) vão para linhas diferentes', () => {
    const a = pedido({ pedidoId: 1, inicio: '2026-12-08', fim: '2026-12-10' })
    const b = pedido({ pedidoId: 2, inicio: '2026-12-10', fim: '2026-12-12' })
    const c = pedido({ pedidoId: 3, inicio: '2026-12-13', fim: '2026-12-14' })
    const { linhas, itens } = distribuirEmLinhas([a, b, c])
    expect(linhas).toBe(2)
    expect(itens.map((item) => [item.faixa.pedidoId, item.linha])).toEqual([
      [1, 1],
      [2, 2],
      [3, 1],
    ])
  })

  it('sem faixas, uma linha só', () => {
    expect(distribuirEmLinhas([])).toEqual({ linhas: 1, itens: [] })
  })
})

describe('textoDaFaixa (lista do celular)', () => {
  it('pedido: datas, cliente e status', () => {
    expect(textoDaFaixa(pedido())).toBe('12/12 a 15/12 · Maria Souza · Aprovado')
    expect(textoDaFaixa(pedido({ status: 'EM_ANALISE' }))).toBe('12/12 a 15/12 · Maria Souza · Em análise')
    expect(textoDaFaixa(pedido({ status: 'RETIRADO' }))).toBe('12/12 a 15/12 · Maria Souza · Retirado')
    expect(textoDaFaixa(pedido({ status: 'DEVOLVIDO' }))).toBe('12/12 a 15/12 · Maria Souza · Devolvido')
  })

  it('um dia só mostra uma data', () => {
    expect(textoDaFaixa(pedido({ inicio: '2026-12-12', fim: '2026-12-12' }))).toBe('12/12 · Maria Souza · Aprovado')
  })

  it('devolução atrasada ganha "Atrasado"', () => {
    expect(textoDaFaixa(pedido({ status: 'RETIRADO', atrasado: true }))).toBe(
      '12/12 a 15/12 · Maria Souza · Retirado · Atrasado',
    )
  })

  it('bloqueio mostra o motivo', () => {
    expect(textoDaFaixa(bloqueio())).toBe('16/12 a 17/12 · Bloqueado · Revisão')
  })

  it('conta excluída não tem nome', () => {
    expect(textoDaFaixa(pedido({ cliente: null }))).toBe('12/12 a 15/12 · Conta excluída · Aprovado')
  })
})

describe('rotuloDaFaixa (grade)', () => {
  it('pedido: o cliente e o status; em análise escrito por extenso', () => {
    expect(rotuloDaFaixa(pedido())).toEqual({ titulo: 'Maria Souza', detalhe: 'aprovado' })
    expect(rotuloDaFaixa(pedido({ status: 'EM_ANALISE' }))).toEqual({ titulo: 'Maria Souza', detalhe: 'em análise' })
  })

  it('bloqueio: o motivo', () => {
    expect(rotuloDaFaixa(bloqueio())).toEqual({ titulo: 'Bloqueado', detalhe: 'Revisão' })
  })
})

describe('linkDoPedido', () => {
  it('abre os pedidos com a busca pelo número', () => {
    expect(linkDoPedido(42)).toBe('/equipe/pedidos?busca=42')
  })
})

describe('etiquetaDeAtraso', () => {
  it('sem atraso, nenhuma etiqueta', () => {
    expect(etiquetaDeAtraso(pedido(), 4)).toBeNull()
  })

  it('faixa estreita (1 ou 2 dias, como o atrasado cortado em hoje): marca curta "!", com o texto para leitor de tela', () => {
    const atrasado = pedido({ status: 'RETIRADO', atrasado: true })
    expect(etiquetaDeAtraso(atrasado, 1)).toEqual({ compacta: true, texto: '!', rotulo: 'Atrasado' })
    expect(etiquetaDeAtraso(atrasado, 2)).toEqual({ compacta: true, texto: '!', rotulo: 'Atrasado' })
  })

  it('faixa de 3 dias ou mais: o texto "Atrasado" por inteiro', () => {
    const atrasado = pedido({ status: 'RETIRADO', atrasado: true })
    expect(etiquetaDeAtraso(atrasado, 3)).toEqual({ compacta: false, texto: 'Atrasado', rotulo: 'Atrasado' })
  })
})

describe('periodoComoTexto', () => {
  it('dentro do mesmo mês', () => {
    expect(periodoComoTexto('2026-12-10', 14)).toBe('10 a 23 de dezembro')
  })

  it('atravessando o mês', () => {
    expect(periodoComoTexto('2026-12-25', 14)).toBe('25 de dezembro a 7 de janeiro')
  })

  it('um dia só', () => {
    expect(periodoComoTexto('2026-12-10', 1)).toBe('10 de dezembro')
  })
})
