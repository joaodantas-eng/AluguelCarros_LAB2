import { describe, expect, it } from 'vitest'
import { acoesDoAluguel, situacaoDoCadastro, statusDoAluguel } from './aluguel'

describe('statusDoAluguel', () => {
  it('dá texto e ícone a cada status', () => {
    expect(statusDoAluguel('EM_ANALISE')).toMatchObject({ texto: 'Em análise', icone: 'relogio' })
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
  it('em análise: documentos e cancelar', () => {
    expect(acoesDoAluguel('EM_ANALISE')).toEqual({ documentos: true, cancelar: true })
  })

  it('aprovado: só documentos, porque a API só cancela pedido em análise', () => {
    expect(acoesDoAluguel('APROVADO')).toEqual({ documentos: true, cancelar: false })
  })

  it('os outros status não têm ação', () => {
    for (const status of ['REPROVADO', 'CANCELADO', 'RETIRADO', 'DEVOLVIDO']) {
      expect(acoesDoAluguel(status)).toEqual({ documentos: false, cancelar: false })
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
