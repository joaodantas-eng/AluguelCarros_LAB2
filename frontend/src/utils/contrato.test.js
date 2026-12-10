import { describe, expect, test } from 'vitest'
import {
  AVISO_CONFERIDO_POR_CODIGO,
  avisoConferenciaEquipe,
  avisoContratoSemAdicionais,
  CAMPOS_CONTRATO,
  EXEMPLO_PREVIA,
  chaveContrato,
  conferirArquivoContrato,
  etapaDoContratoCliente,
  LIMITE_CONTRATO,
  mostrarContratoNoPedido,
  preencherPrevia,
  retiradaLiberada,
  rotuloContratoEquipe,
  validarDadosContrato,
} from './contrato'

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

describe('rotuloContratoEquipe', () => {
  test.each([
    ['AGUARDANDO_CLIENTE', 'Aguardando o cliente', 'espera'],
    ['ASSINADO_CLIENTE', 'Assinado pelo cliente — falta a locadora', 'atencao'],
    ['COMPLETO', 'Contrato completo', 'ok'],
    ['ASSINADO_BALCAO', 'Assinado no balcão', 'ok'],
  ])('%s', (situacao, texto, tom) => {
    expect(rotuloContratoEquipe(situacao)).toEqual({ texto, tom })
  })

  test('situação desconhecida não tem etiqueta', () => {
    expect(rotuloContratoEquipe(null)).toBeNull()
  })
})

describe('preencherPrevia', () => {
  test('troca os campos pelos valores do exemplo', () => {
    const texto = 'Cliente {cliente.nome}, placa {carro.placa}. {cliente.nome} assina.'
    expect(preencherPrevia(texto, { 'cliente.nome': 'Maria Exemplo', 'carro.placa': 'ABC1D23' })).toBe(
      'Cliente Maria Exemplo, placa ABC1D23. Maria Exemplo assina.',
    )
  })

  test('campo vazio, em branco ou que falta no exemplo vira "não se aplica"', () => {
    expect(preencherPrevia('{a.b}|{c.d}|{e.f}', { 'a.b': '', 'c.d': '   ' })).toBe(
      'não se aplica|não se aplica|não se aplica',
    )
  })

  test('mantém espaços, quebras de linha e chaves soltas; o $ do valor vale como texto', () => {
    expect(preencherPrevia('a  {x}\n\n{ y', { x: 'R$ 1,00 $&' })).toBe('a  R$ 1,00 $&\n\n{ y')
  })
})

describe('CAMPOS_CONTRATO', () => {
  test('é a lista inteira de ModeloContrato.CAMPOS do back-end, na mesma ordem', () => {
    expect(CAMPOS_CONTRATO).toEqual([
    'locadora.nome',
    'locadora.cnpj',
    'locadora.endereco',
    'locadora.regras',
    'carro.marca',
    'carro.modelo',
    'carro.ano',
    'carro.cor',
    'carro.placa',
    'carro.numeroFrota',
    'pedido.numero',
    'pedido.retirada',
    'pedido.devolucao',
    'pedido.diarias',
    'pedido.valorDiaria',
    'pedido.subtotal',
    'pedido.desconto',
    'pedido.total',
    'pedido.caucao',
    'pedido.itensIncluidos',
    'pedido.adicionais',
    'regras.combustivel',
    'regras.km',
    'regras.franquia',
    'regras.atraso',
    'cliente.nome',
    'cliente.cpf',
    'cliente.endereco',
    'cliente.cnh',
    'cliente.rg',
    'contrato.codigo',
    'contrato.data',
    ])
  })
})

describe('EXEMPLO_PREVIA', () => {
  test('tem um valor de exemplo para cada campo', () => {
    for (const campo of CAMPOS_CONTRATO) expect(EXEMPLO_PREVIA[campo], campo).toBeTruthy()
  })
})

describe('retiradaLiberada', () => {
  test('só com o contrato completo ou assinado no balcão', () => {
    expect(retiradaLiberada('COMPLETO')).toBe(true)
    expect(retiradaLiberada('ASSINADO_BALCAO')).toBe(true)
    expect(retiradaLiberada('AGUARDANDO_CLIENTE')).toBe(false)
    expect(retiradaLiberada('ASSINADO_CLIENTE')).toBe(false)
  })
})

describe('mostrarContratoNoPedido', () => {
  test('sem situação, nada', () => {
    expect(mostrarContratoNoPedido({ status: 'APROVADO', situacaoContrato: null })).toBe(false)
  })

  test('pedido aprovado mostra o contrato', () => {
    expect(mostrarContratoNoPedido({ status: 'APROVADO', situacaoContrato: 'AGUARDANDO_CLIENTE' })).toBe(true)
  })

  test('pedido antigo retirado ou devolvido sem contrato não mostra nada', () => {
    expect(mostrarContratoNoPedido({ status: 'RETIRADO', situacaoContrato: 'AGUARDANDO_CLIENTE' })).toBe(false)
    expect(mostrarContratoNoPedido({ status: 'DEVOLVIDO', situacaoContrato: 'AGUARDANDO_CLIENTE' })).toBe(false)
  })

  test('retirado com contrato completo mostra', () => {
    expect(mostrarContratoNoPedido({ status: 'RETIRADO', situacaoContrato: 'COMPLETO' })).toBe(true)
  })
})

describe('avisoConferenciaEquipe', () => {
  test('conferido pelo código mostra o aviso em ASSINADO_CLIENTE e em COMPLETO', () => {
    for (const situacao of ['ASSINADO_CLIENTE', 'COMPLETO']) {
      expect(avisoConferenciaEquipe({ situacaoContrato: situacao, contratoConferidoPorCodigo: true }))
        .toBe('Atenção: o site não conseguiu confirmar que este arquivo é idêntico ao contrato gerado. Confira o texto antes de assinar.')
    }
    expect(AVISO_CONFERIDO_POR_CODIGO).toContain('Confira o texto antes de assinar.')
  })

  test('conferido pelos bytes não mostra nada', () => {
    expect(avisoConferenciaEquipe({ situacaoContrato: 'ASSINADO_CLIENTE', contratoConferidoPorCodigo: false })).toBeNull()
    expect(avisoConferenciaEquipe({ situacaoContrato: 'COMPLETO' })).toBeNull()
  })

  test('nas outras situações não mostra nada', () => {
    for (const situacao of ['AGUARDANDO_CLIENTE', 'ASSINADO_BALCAO', null]) {
      expect(avisoConferenciaEquipe({ situacaoContrato: situacao, contratoConferidoPorCodigo: true })).toBeNull()
    }
  })
})

describe('avisoContratoSemAdicionais', () => {
  const ativos = [{ id: 1, ativo: true }, { id: 2, ativo: false }]
  const AVISO = 'Seu contrato não cita os adicionais. Insira o campo {pedido.adicionais} para o total fechar no papel.'

  test('modelo próprio sem o campo e com adicional ativo: avisa', () => {
    expect(avisoContratoSemAdicionais({ modelo: 'Total: {pedido.total}', padrao: false, adicionais: ativos })).toBe(AVISO)
  })

  test('modelo próprio com o campo: nada', () => {
    const modelo = 'Adicionais: {pedido.adicionais}. Total: {pedido.total}'
    expect(avisoContratoSemAdicionais({ modelo, padrao: false, adicionais: ativos })).toBeNull()
  })

  test('sem adicional ativo (nenhum, ou só desativados): nada', () => {
    expect(avisoContratoSemAdicionais({ modelo: 'Total', padrao: false, adicionais: [] })).toBeNull()
    expect(avisoContratoSemAdicionais({ modelo: 'Total', padrao: false, adicionais: [{ id: 2, ativo: false }] })).toBeNull()
    expect(avisoContratoSemAdicionais({ modelo: 'Total', padrao: false, adicionais: undefined })).toBeNull()
  })

  test('modelo padrão: nada', () => {
    expect(avisoContratoSemAdicionais({ modelo: 'Total', padrao: true, adicionais: ativos })).toBeNull()
  })
})
