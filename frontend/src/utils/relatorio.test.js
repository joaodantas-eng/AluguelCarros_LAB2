import { describe, expect, it } from 'vitest'
import {
  diasDoMes,
  formatarPercentual,
  larguraDaBarra,
  opcoesDeAno,
  opcoesDeMes,
  rotuloDoMes,
  legendaDosAlugueis,
  textoDosDias,
} from './relatorio'

describe('relatório do mês', () => {
  it('lista os 12 meses em português, de janeiro a dezembro', () => {
    const meses = opcoesDeMes()
    expect(meses).toHaveLength(12)
    expect(meses[0]).toEqual({ valor: 1, rotulo: 'janeiro' })
    expect(meses[2].rotulo).toBe('março')
    expect(meses[11]).toEqual({ valor: 12, rotulo: 'dezembro' })
  })

  it('oferece o ano atual e os 4 anteriores', () => {
    expect(opcoesDeAno(new Date(2026, 11, 5))).toEqual([2026, 2025, 2024, 2023, 2022])
  })

  it('escreve o mês por extenso', () => {
    expect(rotuloDoMes(2026, 11)).toBe('novembro de 2026')
  })

  it('conta os dias do mês, com fevereiro de ano bissexto', () => {
    expect(diasDoMes(2026, 11)).toBe(30)
    expect(diasDoMes(2026, 12)).toBe(31)
    expect(diasDoMes(2028, 2)).toBe(29)
    expect(diasDoMes(2027, 2)).toBe(28)
  })

  it('mostra o percentual com vírgula e sem casa inútil', () => {
    expect(formatarPercentual(36.7)).toBe('36,7%')
    expect(formatarPercentual(0)).toBe('0%')
    expect(formatarPercentual(100)).toBe('100%')
    expect(formatarPercentual(10)).toBe('10%')
  })

  it('escreve os dias alugados contra os dias do mês', () => {
    expect(textoDosDias(11, 2026, 11)).toBe('11 de 30 dias')
  })

  it('limita a barra entre 0 e 100', () => {
    expect(larguraDaBarra(-5)).toBe(0)
    expect(larguraDaBarra(42.5)).toBe(42.5)
    expect(larguraDaBarra(130)).toBe(100)
  })

  it('concorda a palavra aluguel com o número', () => {
    expect(legendaDosAlugueis(0)).toBe('aluguéis devolvidos')
    expect(legendaDosAlugueis(1)).toBe('aluguel devolvido')
    expect(legendaDosAlugueis(3)).toBe('aluguéis devolvidos')
  })
})
