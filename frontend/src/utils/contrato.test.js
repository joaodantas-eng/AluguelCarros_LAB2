import { describe, expect, test } from 'vitest'
import { chaveContrato, conferirArquivoContrato, etapaDoContratoCliente, LIMITE_CONTRATO, validarDadosContrato } from './contrato'

const dadosOk = { endereco: 'Rua das Flores, 100, Centro, Belo Horizonte', cnh: '12345678901', rg: 'MG1234567' }

describe('validarDadosContrato', () => {
  test('dados válidos dão null', () => {
    expect(validarDadosContrato(dadosOk)).toBeNull()
  })

  test('CNH com menos de 11 dígitos dá a mensagem da CNH', () => {
    expect(validarDadosContrato({ ...dadosOk, cnh: '123' })).toBe('O número da CNH tem 11 dígitos')
  })

  test('a CNH ignora pontuação e espaços', () => {
    expect(validarDadosContrato({ ...dadosOk, cnh: '123 456 789-01' })).toBeNull()
  })

  test('endereço curto ou só com espaços pede o endereço completo', () => {
    expect(validarDadosContrato({ ...dadosOk, endereco: 'Rua A' })).toBe('Informe o endereço completo')
    expect(validarDadosContrato({ ...dadosOk, endereco: '            ' })).toBe('Informe o endereço completo')
  })

  test('endereço com mais de 200 caracteres é recusado', () => {
    expect(validarDadosContrato({ ...dadosOk, endereco: 'x'.repeat(201) })).toBe('Informe o endereço completo')
  })

  test('RG vazio, curto ou longo demais pede o RG', () => {
    expect(validarDadosContrato({ ...dadosOk, rg: '' })).toBe('Informe o RG')
    expect(validarDadosContrato({ ...dadosOk, rg: 'ab' })).toBe('Informe o RG')
    expect(validarDadosContrato({ ...dadosOk, rg: 'x'.repeat(21) })).toBe('Informe o RG')
  })
})

describe('conferirArquivoContrato', () => {
  test('PDF pequeno passa', () => {
    expect(conferirArquivoContrato(new File(['%PDF-1.7'], 'contrato.pdf', { type: 'application/pdf' }))).toBeNull()
  })

  test('arquivo de 11 MB dá a mensagem de tamanho', () => {
    const grande = { name: 'contrato.pdf', type: 'application/pdf', size: 11 * 1024 * 1024 }
    expect(conferirArquivoContrato(grande)).toBe('O contrato pode ter no máximo 10 MB')
  })

  test('exatamente 10 MB ainda passa', () => {
    expect(conferirArquivoContrato({ name: 'a.pdf', type: 'application/pdf', size: LIMITE_CONTRATO })).toBeNull()
  })

  test('um .jpg dá "Envie o contrato em PDF"', () => {
    expect(conferirArquivoContrato(new File(['x'], 'foto.jpg', { type: 'image/jpeg' }))).toBe('Envie o contrato em PDF')
  })

  test('PDF sem tipo informado passa pelo nome .pdf (maiúsculo também)', () => {
    expect(conferirArquivoContrato(new File(['x'], 'CONTRATO.PDF', { type: '' }))).toBeNull()
  })
})

describe('etapaDoContratoCliente', () => {
  test('uma etapa para cada situação', () => {
    expect(etapaDoContratoCliente('AGUARDANDO_CLIENTE')).toEqual({ texto: 'Falta assinar o contrato', acao: 'Assinar contrato' })
    expect(etapaDoContratoCliente('ASSINADO_CLIENTE')).toEqual({
      texto: 'Contrato assinado por você. Falta a assinatura da locadora.',
      acao: null,
    })
    expect(etapaDoContratoCliente('COMPLETO')).toEqual({ texto: 'Contrato assinado', acao: 'Baixar contrato' })
    expect(etapaDoContratoCliente('ASSINADO_BALCAO')).toEqual({ texto: 'Contrato assinado na locadora', acao: null })
  })

  test('sem situação ou situação desconhecida não mostra nada', () => {
    expect(etapaDoContratoCliente(null)).toBeNull()
    expect(etapaDoContratoCliente(undefined)).toBeNull()
    expect(etapaDoContratoCliente('OUTRA')).toBeNull()
  })
})

describe('chaveContrato', () => {
  const token = (sub) => 'cab.' + btoa(JSON.stringify({ sub })).replace(/=/g, '') + '.assinatura'

  test('a chave é por locadora e por cliente (sub do token)', () => {
    expect(chaveContrato('estrela', token('7'))).toBe('alugacar.contrato.estrela.7')
    expect(chaveContrato('estrela', token('9'))).not.toBe(chaveContrato('estrela', token('7')))
  })

  test('token ilegível ou ausente não dá chave', () => {
    expect(chaveContrato('estrela', 'lixo')).toBeNull()
    expect(chaveContrato('estrela', undefined)).toBeNull()
  })
})
