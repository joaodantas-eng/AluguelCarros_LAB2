import { describe, expect, it } from 'vitest'
import { acoesDoAluguel, separarAlugueis, situacaoDoCadastro, statusDoAluguel } from './aluguel'

describe('statusDoAluguel', () => {
  it('dá texto e ícone a cada status', () => {
    expect(statusDoAluguel('EM_ANALISE')).toMatchObject({ texto: 'Esperando resposta', icone: 'relogio' })
    expect(statusDoAluguel('APROVADO')).toMatchObject({ texto: 'Aprovado', icone: 'check' })
    expect(statusDoAluguel('REPROVADO').texto).toBe('Reprovado')
    expect(statusDoAluguel('CANCELADO').texto).toBe('Cancelado')
    expect(statusDoAluguel('RETIRADO').texto).toBe('Retirado')
    expect(statusDoAluguel('DEVOLVIDO').texto).toBe('Devolvido')
  })

  it('não quebra com um status desconhecido', () => {
    expect(statusDoAluguel('OUTRO')).toMatchObject({ texto: 'OUTRO', icone: 'info' })
  })
})

describe('acoesDoAluguel', () => {
  it('em análise: documentos, cancelar e mudar as datas', () => {
    expect(acoesDoAluguel('EM_ANALISE')).toEqual({ documentos: true, cancelar: true, mudarDatas: true })
  })

  it('aprovado: só documentos, porque a API só cancela e muda pedido em análise', () => {
    expect(acoesDoAluguel('APROVADO')).toEqual({ documentos: true, cancelar: false, mudarDatas: false })
  })

  it('os outros status não têm ação', () => {
    for (const status of ['REPROVADO', 'CANCELADO', 'RETIRADO', 'DEVOLVIDO']) {
      expect(acoesDoAluguel(status)).toEqual({ documentos: false, cancelar: false, mudarDatas: false })
    }
  })
})

describe('situacaoDoCadastro', () => {
  it('traduz a situação do cliente', () => {
    expect(situacaoDoCadastro('APROVADO').texto).toBe('Cadastro aprovado')
    expect(situacaoDoCadastro('AGUARDANDO').texto).toBe('Aguardando aprovação da locadora')
    expect(situacaoDoCadastro('BLOQUEADO').texto).toBe('Cadastro bloqueado: fale com a locadora')
  })
})

describe('separarAlugueis', () => {
  const p = (id, status, retirada, devolucao) => ({ id, status, retirada, devolucao })

  it('próximos: em análise, aprovado e retirado, retirada mais próxima primeiro', () => {
    const { proximos } = separarAlugueis([
      p(1, 'APROVADO', '2026-12-20', '2026-12-22'),
      p(2, 'EM_ANALISE', '2026-12-10', '2026-12-12'),
      p(3, 'RETIRADO', '2026-12-04', '2026-12-06'),
    ])
    expect(proximos.map((x) => x.id)).toEqual([3, 2, 1])
  })

  it('anteriores: devolvido, cancelado e reprovado, o mais recente primeiro', () => {
    const { anteriores, proximos } = separarAlugueis([
      p(1, 'DEVOLVIDO', '2026-10-01', '2026-10-03'),
      p(2, 'CANCELADO', '2026-11-10', '2026-11-12'),
      p(3, 'REPROVADO', '2026-11-20', '2026-11-22'),
    ])
    expect(proximos).toEqual([])
    expect(anteriores.map((x) => x.id)).toEqual([3, 2, 1])
  })

  it('anteriores: ordena pela retirada decrescente, com desempate pelo id decrescente', () => {
    const { anteriores } = separarAlugueis([
      p(9, 'DEVOLVIDO', '2026-09-01', '2026-09-03'),
      p(2, 'CANCELADO', '2026-11-10', '2026-11-12'),
      p(5, 'REPROVADO', '2026-11-10', '2026-11-12'),
      p(3, 'DEVOLVIDO', '2026-10-01', '2026-10-03'),
    ])
    expect(anteriores.map((x) => x.id)).toEqual([5, 2, 3, 9])
  })

  it('retirada nula não quebra e conta como a menor data', () => {
    const r = separarAlugueis([
      p(1, 'APROVADO', '2026-12-20', '2026-12-22'),
      p(2, 'EM_ANALISE', null, null),
      p(3, 'CANCELADO', '2026-11-10', '2026-11-12'),
      p(4, 'REPROVADO', null, null),
    ])
    expect(r.proximos.map((x) => x.id)).toEqual([2, 1])
    expect(r.anteriores.map((x) => x.id)).toEqual([3, 4])
  })

  it('lista vazia ou ausente', () => {
    expect(separarAlugueis([])).toEqual({ proximos: [], anteriores: [] })
    expect(separarAlugueis(null)).toEqual({ proximos: [], anteriores: [] })
  })
})
