import { describe, expect, it } from 'vitest'
import { arrumarSlug, corpoDaLocadora, formatarCnpj, limparCnpj, LOCADORA_VAZIA, mensagemDeAcesso, preencherComEmpresa, sugerirSlug } from './plataforma'

describe('endereço da vitrine', () => {
  it('sai do nome, sem acento nem pontuação', () => {
    expect(sugerirSlug('Locadora São João Ltda.')).toBe('locadora-sao-joao-ltda')
    expect(sugerirSlug('  ***  ')).toBe('')
    expect(sugerirSlug(undefined)).toBe('')
  })

  it('cortado em 60 caracteres não termina em hífen', () => {
    const slug = sugerirSlug('a'.repeat(59) + ' bc')
    expect(slug).toBe('a'.repeat(59))
  })

  it('ao digitar, deixa o hífen do fim', () => {
    expect(arrumarSlug('Serra ')).toBe('serra-')
    expect(arrumarSlug('-serra')).toBe('serra')
  })
})

describe('CNPJ', () => {
  it('formata o antigo e o novo, com letras', () => {
    expect(formatarCnpj('11222333000181')).toBe('11.222.333/0001-81')
    expect(formatarCnpj('12abc34501de35')).toBe('12.ABC.345/01DE-35')
    expect(formatarCnpj('112')).toBe('112')
    expect(limparCnpj('12.abc.345/01de-35')).toBe('12ABC34501DE35')
  })
})

describe('cadastro da locadora', () => {
  it('manda CNPJ, telefones e endereço do site limpos', () => {
    const corpo = corpoDaLocadora({
      ...LOCADORA_VAZIA, cnpj: '11.222.333/0001-81', slug: 'serra-', telefone: '(31) 3000-1500', whatsapp: '(31) 98888-7777',
    })
    expect(corpo).toMatchObject({ cnpj: '11222333000181', slug: 'serra', telefone: '3130001500', whatsapp: '31988887777' })
  })

  it('a consulta do CNPJ só preenche o que está vazio', () => {
    const empresa = { razaoSocial: 'SERRA LTDA', nomeFantasia: null, endereco: 'Rua A, 1' }
    expect(preencherComEmpresa(LOCADORA_VAZIA, empresa)).toMatchObject({ nome: 'SERRA LTDA', slug: 'serra-ltda', endereco: 'Rua A, 1' })
    expect(preencherComEmpresa({ ...LOCADORA_VAZIA, nome: 'Serra', slug: 'serra' }, empresa)).toMatchObject({ nome: 'Serra', slug: 'serra' })
    expect(preencherComEmpresa(LOCADORA_VAZIA, {})).toEqual(LOCADORA_VAZIA)
  })

  it('a mensagem ao dono leva os dois endereços, o e-mail e a senha', () => {
    const texto = mensagemDeAcesso({ nome: 'Serra', slug: 'serra', donoNome: 'Carla Dias', donoEmail: 'carla@serra.test' }, 'Ab3dEf7h', 'https://site.test')
    expect(texto).toContain('Olá, Carla!')
    expect(texto).toContain('https://site.test/equipe/entrar')
    expect(texto).toContain('E-mail: carla@serra.test')
    expect(texto).toContain('Senha provisória: Ab3dEf7h')
    expect(texto).toContain('https://site.test/l/serra')
  })
})
