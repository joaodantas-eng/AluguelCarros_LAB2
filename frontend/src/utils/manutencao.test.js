import { describe, expect, test } from 'vitest'
import {
  avisoDaFrota,
  corpoDaMulta,
  corpoDoLembrete,
  diaLocal,
  estaVencendo,
  nomeDoLembrete,
  ordenarLembretes,
  textoDoPedidoDaMulta,
  textosDoVencimento,
  etiquetasDoCarro,
} from './manutencao'

const HOJE = '2026-12-10'

describe('manutenção', () => {
  test('vence pela data a 15 dias ou menos, ou já passada', () => {
    expect(estaVencendo({ dataLimite: '2026-12-25' }, HOJE, null)).toBe(true)
    expect(estaVencendo({ dataLimite: '2026-12-26' }, HOJE, null)).toBe(false)
    expect(estaVencendo({ dataLimite: '2026-12-02' }, HOJE, null)).toBe(true)
    // Na virada do ano também
    expect(estaVencendo({ dataLimite: '2027-01-04' }, '2026-12-20', null)).toBe(true)
    expect(estaVencendo({ dataLimite: '2027-01-05' }, '2026-12-20', null)).toBe(false)
  })

  test('vence pelo km a 500 km ou menos, ou já passado; km desconhecido não vence', () => {
    expect(estaVencendo({ kmLimite: 42000 }, HOJE, 41500)).toBe(true)
    expect(estaVencendo({ kmLimite: 42001 }, HOJE, 41500)).toBe(false)
    expect(estaVencendo({ kmLimite: 41000 }, HOJE, 41500)).toBe(true)
    expect(estaVencendo({ kmLimite: 1000 }, HOJE, null)).toBe(false)
  })

  test('concluído nunca está vencendo', () => {
    expect(estaVencendo({ dataLimite: '2026-12-02', concluidoEm: '2026-12-09T10:00:00' }, HOJE, null)).toBe(false)
  })

  test('textos do vencimento', () => {
    expect(textosDoVencimento({ dataLimite: '2027-01-12' }, HOJE, null)).toEqual(['Vence em 12/01/2027'])
    expect(textosDoVencimento({ dataLimite: '2026-12-10' }, HOJE, null)).toEqual(['Vence em 10/12/2026'])
    expect(textosDoVencimento({ dataLimite: '2026-12-02' }, HOJE, null)).toEqual(['Venceu em 02/12/2026'])
    expect(textosDoVencimento({ kmLimite: 42000 }, HOJE, 41680)).toEqual(['Faltam 320 km'])
    expect(textosDoVencimento({ kmLimite: 42000 }, HOJE, 41999)).toEqual(['Falta 1 km'])
    expect(textosDoVencimento({ kmLimite: 42000 }, HOJE, 42000)).toEqual(['Venceu no km 42.000'])
    expect(textosDoVencimento({ kmLimite: 42000 }, HOJE, null)).toEqual(['No km 42.000 (km atual desconhecido)'])
    expect(textosDoVencimento({ dataLimite: '2027-01-12', kmLimite: 42000 }, HOJE, 41680)).toEqual([
      'Vence em 12/01/2027',
      'Faltam 320 km',
    ])
    expect(textosDoVencimento({ dataLimite: '2026-12-02', concluidoEm: '2026-12-09T10:00:00' }, HOJE, null)).toEqual([
      'Concluído em 09/12/2026',
    ])
  })

  test('nome do lembrete com a descrição', () => {
    expect(nomeDoLembrete({ tipo: 'TROCA_OLEO' })).toBe('Troca de óleo')
    expect(nomeDoLembrete({ tipo: 'OUTRO', descricao: 'Pneus' })).toBe('Outro · Pneus')
  })

  test('corpo do lembrete: vazio vira nulo e o km vira número', () => {
    expect(corpoDoLembrete({ tipo: 'REVISAO', descricao: '  ', dataLimite: '', kmLimite: '42000' })).toEqual({
      tipo: 'REVISAO',
      descricao: null,
      dataLimite: null,
      kmLimite: 42000,
    })
    expect(corpoDoLembrete({ tipo: 'SEGURO', descricao: ' Porto ', dataLimite: '2027-01-12', kmLimite: '' })).toEqual({
      tipo: 'SEGURO',
      descricao: 'Porto',
      dataLimite: '2027-01-12',
      kmLimite: null,
    })
  })

  test('corpo da multa: valor com vírgula vira número', () => {
    expect(corpoDaMulta({ dataInfracao: '2026-12-09T14:30', descricao: ' Radar ', valor: '195,23' })).toEqual({
      dataInfracao: '2026-12-09T14:30',
      descricao: 'Radar',
      valor: 195.23,
    })
  })

  test('corpo da multa: aceita ponto de milhar e ponto decimal', () => {
    expect(corpoDaMulta({ dataInfracao: '2026-12-09T14:30', descricao: 'Radar', valor: '2.934,70' }).valor).toBe(2934.7)
    expect(corpoDaMulta({ dataInfracao: '2026-12-09T14:30', descricao: 'Radar', valor: '1.000,00' }).valor).toBe(1000)
    expect(corpoDaMulta({ dataInfracao: '2026-12-09T14:30', descricao: 'Radar', valor: '15.5' }).valor).toBe(15.5)
    expect(corpoDaMulta({ dataInfracao: '2026-12-09T14:30', descricao: 'Radar', valor: 'xyz' }).valor).toBeNaN()
  })

  test('com quem estava o carro na multa', () => {
    expect(textoDoPedidoDaMulta({ pedidoId: 42, clienteNome: 'Ana Souza' })).toBe(
      'Com o carro: Ana Souza, pedido nº 42',
    )
    expect(textoDoPedidoDaMulta({ pedidoId: null })).toBe('Nenhum aluguel nessa data: o carro estava com a locadora')
    expect(textoDoPedidoDaMulta({ pedidoId: 42, clienteNome: null })).toBe(
      'Com o carro: cliente que excluiu a conta, pedido nº 42',
    )
  })

  test('aviso da frota em Pedidos', () => {
    expect(avisoDaFrota({ manutencoesVencendo: 2, multasPendentes: 1 })).toBe(
      '2 lembretes de manutenção vencendo · 1 multa pendente',
    )
    expect(avisoDaFrota({ manutencoesVencendo: 1, multasPendentes: 0 })).toBe('1 lembrete de manutenção vencendo')
    expect(avisoDaFrota({ manutencoesVencendo: 0, multasPendentes: 3 })).toBe('3 multas pendentes')
    expect(avisoDaFrota({ manutencoesVencendo: 0, multasPendentes: 0 })).toBeNull()
    expect(avisoDaFrota(null)).toBeNull()
  })

  test('dia local de uma data', () => {
    expect(diaLocal(new Date(2026, 0, 5, 23, 30))).toBe('2026-01-05')
  })
})

describe('etiquetasDoCarro', () => {
  test('carro com lembrete vencendo e multa pendente: as duas etiquetas, com ícone e texto', () => {
    expect(etiquetasDoCarro({ lembretesVencendo: 2, multasPendentes: 1 })).toEqual([
      { chave: 'manutencao', texto: 'Manutenção vencendo', icone: 'relogio', rotulo: '2 lembretes de manutenção vencendo' },
      { chave: 'multa', texto: 'Multa pendente', icone: 'alerta', rotulo: '1 multa pendente' },
    ])
  })

  test('só uma das duas', () => {
    expect(etiquetasDoCarro({ lembretesVencendo: 1, multasPendentes: 0 }).map((e) => e.chave)).toEqual(['manutencao'])
    expect(etiquetasDoCarro({ lembretesVencendo: 0, multasPendentes: 3 }).map((e) => e.rotulo)).toEqual(['3 multas pendentes'])
  })

  test('sem avisos, ou resposta antiga sem os campos: nenhuma', () => {
    expect(etiquetasDoCarro({ lembretesVencendo: 0, multasPendentes: 0 })).toEqual([])
    expect(etiquetasDoCarro({})).toEqual([])
  })
})

describe('ordenarLembretes', () => {
  const ids = (lista) => lista.map((l) => l.id)

  test('lembrete novo com data anterior entra antes dos existentes', () => {
    const existentes = [
      { id: 1, dataLimite: '2026-12-20', concluidoEm: null },
      { id: 2, dataLimite: '2027-02-01', concluidoEm: null },
    ]
    const novo = { id: 3, dataLimite: '2026-12-15', concluidoEm: null }
    expect(ids(ordenarLembretes([...existentes, novo]))).toEqual([3, 1, 2])
  })

  test('abertos antes dos concluídos; sem data depois das datas; empate pelo id', () => {
    const lista = [
      { id: 5, dataLimite: null, kmLimite: 90000, concluidoEm: null },
      { id: 4, dataLimite: '2026-12-20', concluidoEm: '2026-12-01T10:00:00' },
      { id: 3, dataLimite: '2026-12-20', concluidoEm: null },
      { id: 2, dataLimite: '2026-12-20', concluidoEm: null },
    ]
    expect(ids(ordenarLembretes(lista))).toEqual([2, 3, 5, 4])
  })

  test('concluídos: o concluído mais recente primeiro, depois do critério da data', () => {
    const lista = [
      { id: 1, dataLimite: null, concluidoEm: '2026-11-01T10:00:00' },
      { id: 2, dataLimite: null, concluidoEm: '2026-12-01T10:00:00' },
    ]
    expect(ids(ordenarLembretes(lista))).toEqual([2, 1])
  })

  test('não muda a lista recebida', () => {
    const lista = [
      { id: 2, dataLimite: '2026-12-20', concluidoEm: null },
      { id: 1, dataLimite: '2026-12-10', concluidoEm: null },
    ]
    ordenarLembretes(lista)
    expect(ids(lista)).toEqual([2, 1])
  })
})
