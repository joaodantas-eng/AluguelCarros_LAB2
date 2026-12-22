import { describe, expect, test } from 'vitest'
import { linkWhatsApp, mensagemCadastro, mensagemDocumentos, mensagemEsqueciSenha, mensagemLembrete, mensagemMulta, mensagemNaoBuscou, mensagemPedirDocumentos, mensagemSenhaProvisoria } from './whatsapp'

describe('whatsapp', () => {
  test('acrescenta 55 em número brasileiro', () => {
    expect(linkWhatsApp('31999990000', 'Oi')).toBe('https://wa.me/5531999990000?text=Oi')
    expect(linkWhatsApp('3133330000', 'Oi').startsWith('https://wa.me/553133330000?text=')).toBe(true)
  })

  test('mantém número que já tem país', () => {
    expect(linkWhatsApp('5531999990000', 'Oi').startsWith('https://wa.me/5531999990000?text=')).toBe(true)
  })

  test('ignora pontuação do número e codifica o texto', () => {
    expect(linkWhatsApp('(31) 99999-0000', 'Olá! Pedido nº 7 & tal')).toBe(
      'https://wa.me/5531999990000?text=' + encodeURIComponent('Olá! Pedido nº 7 & tal'),
    )
  })

  test('mensagem de documentos', () => {
    const pedido = {
      id: 42,
      marca: 'Hyundai',
      modelo: 'Creta',
      retirada: '2026-12-11T09:00:00',
      devolucao: '2026-12-14T09:30:00',
    }
    const locadora = { nome: 'Locadora Estrela' }
    expect(mensagemDocumentos(pedido, locadora)).toBe(
      'Olá, Locadora Estrela! Fiz o pedido nº 42 do Hyundai Creta (Sex, 11 dez · 9h até Seg, 14 dez · 9h30). ' +
        'Vou enviar meus documentos por aqui.',
    )
  })

  test('mensagem de documentos com o pedido como a API devolve', () => {
    // PedidoResponse traz o carro em automovelDescricao, sem marca e modelo separados
    const pedido = {
      id: 7,
      automovelDescricao: 'Chevrolet Onix',
      retirada: '2026-12-11T09:00:00',
      devolucao: '2026-12-14T09:00:00',
    }
    expect(mensagemDocumentos(pedido, { nome: 'Estrela' })).toBe(
      'Olá, Estrela! Fiz o pedido nº 7 do Chevrolet Onix (Sex, 11 dez · 9h até Seg, 14 dez · 9h). ' +
        'Vou enviar meus documentos por aqui.',
    )
  })

  test('mensagemCadastro pede a aprovação do cadastro com nome e CPF', () => {
    const texto = mensagemCadastro({ nome: 'Ana Souza', cpf: '71460238001' }, { nome: 'Locadora Estrela' })
    expect(texto).toBe(
      'Olá, Locadora Estrela! Sou Ana Souza (CPF 714.602.380-01) e criei minha conta no site. ' +
        'Vou enviar minha CNH e os documentos para aprovar meu cadastro.',
    )
  })

  test('mensagem da senha provisória, com o primeiro nome do cliente', () => {
    expect(mensagemSenhaProvisoria({ nome: 'Ana Souza' }, { nome: 'Locadora Estrela' }, 'Ab3dEf7h')).toBe(
      'Olá, Ana! Sua senha provisória do site da Locadora Estrela é Ab3dEf7h. Entre e troque em Meu perfil.',
    )
  })

  test('mensagem de esqueci a senha, sem CPF nem outro dado', () => {
    expect(mensagemEsqueciSenha({ nome: 'Locadora Estrela' })).toBe(
      'Olá, Locadora Estrela! Esqueci minha senha do site. Pode me ajudar?',
    )
  })

  test('mensagem do lembrete de retirada, com o primeiro nome, o carro e a data', () => {
    const pedido = { clienteNome: 'Ana Souza', automovelDescricao: 'Chevrolet Onix', retirada: '2026-12-11T09:30:00' }
    expect(mensagemLembrete(pedido, { nome: 'Locadora Estrela' })).toBe(
      'Olá, Ana! Lembrete da Locadora Estrela: a retirada do Chevrolet Onix é Sex, 11 dez · 9h30. ' +
        'Qualquer dúvida, é só responder aqui.',
    )
  })

  test('mensagem de quem não veio buscar o carro', () => {
    const pedido = { clienteNome: 'Ana Souza', automovelDescricao: 'Chevrolet Onix', retirada: '2026-12-11T09:30:00' }
    expect(mensagemNaoBuscou(pedido, { nome: 'Locadora Estrela' })).toBe(
      'Olá, Ana! Aqui é da Locadora Estrela. A retirada do Chevrolet Onix estava marcada para Sex, 11 dez · 9h30 ' +
        'e você não veio buscar o carro. Ainda vai querer?',
    )
  })

  test('mensagem da multa, com o primeiro nome, a data da infração, a descrição e o valor', () => {
    const multa = {
      pedidoId: 42,
      clienteNome: 'Ana Souza',
      dataInfracao: '2026-12-09T14:30:00',
      descricao: 'Excesso de velocidade',
      valor: 195.23,
    }
    expect(mensagemMulta(multa, { nome: 'Locadora Estrela' })).toBe(
      'Olá, Ana! Aqui é da Locadora Estrela. Chegou uma multa do período em que o carro estava com você ' +
        '(pedido nº 42): Excesso de velocidade, em 09/12/2026 às 14:30, no valor de R$\u00a0195,23. ' +
        'Podemos combinar o pagamento por aqui?',
    )
  })

  test('mensagem da multa sem o nome da locadora (configurações ainda carregando) omite o "Aqui é da"', () => {
    const multa = {
      clienteNome: 'Ana Souza',
      pedidoId: 42,
      descricao: 'Radar',
      dataInfracao: '2026-12-09T14:30',
      valor: 100,
    }
    const esperado =
      'Olá, Ana! Chegou uma multa do período em que o carro estava com você (pedido nº 42): Radar, em ' +
      '09/12/2026 às 14:30, no valor de R$\u00a0100. Podemos combinar o pagamento por aqui?'
    expect(mensagemMulta(multa, { nome: '' })).toBe(esperado)
    expect(mensagemMulta(multa, { nome: '   ' })).toBe(esperado)
    expect(mensagemMulta(multa, undefined)).toBe(esperado)
    expect(mensagemMulta(multa, null)).toBe(esperado)
  })

  test('mensagem para pedir os documentos da aprovação', () => {
    const pedido = { id: 12, clienteNome: 'Ana Souza', automovelDescricao: 'Chevrolet Onix', documentosExigidos: ['COMPROVANTE_RESIDENCIA', 'CNH'] }
    expect(mensagemPedirDocumentos(pedido, { nome: 'Estrela' })).toBe(
      'Olá, Ana! Aqui é da Estrela. Para aprovar o seu pedido nº 12 (Chevrolet Onix), mande por aqui: CNH e comprovante de residência.',
    )
    const comCaucao = { ...pedido, documentosExigidos: ['CNH', 'COMPROVANTE_RENDA', 'OUTRO', 'CAUCAO'] }
    expect(mensagemPedirDocumentos(comCaucao, null)).toBe(
      'Olá, Ana! Para aprovar o seu pedido nº 12 (Chevrolet Onix), mande por aqui: CNH, comprovante de renda e ' +
        'outro documento (explicamos a seguir). Também vamos combinar a caução.',
    )
    expect(mensagemPedirDocumentos({ ...pedido, documentosExigidos: ['CAUCAO'] }, { nome: 'Estrela' })).toBe(
      'Olá, Ana! Aqui é da Estrela. Para aprovar o seu pedido nº 12 (Chevrolet Onix), vamos combinar a caução por aqui?',
    )
  })
})
