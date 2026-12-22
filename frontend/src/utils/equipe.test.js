import { describe, expect, it } from 'vitest'
import {
  acoesDoPedido,
  mostraLembrete,
  mostraNaoBuscou,
  tituloDaEquipe,
  corpoDaAvaliacao,
  linhasDoPedido,
  mostrarAprovarCliente,
  navegacaoDaEquipe,
  abasDoCelular,
  itensDoMais,
  maisEstaAtivo,
  numeroDaBusca,
  filtroDosPedidos,
  enderecoDosPedidos,
  enderecoComBusca,
  consultaDosPedidos,
  etiquetaDoCliente,
  acaoDoMembro,
  podeGerarSenhaProvisoria,
  situacaoDoCliente,
  botaoDeSituacao,
  textoBloqueio,
  podeCorrigirDevolucao,
} from './equipe'

describe('navegacaoDaEquipe (barra lateral)', () => {
  it('o dono vê tudo, com a Agenda logo depois dos Pedidos', () => {
    expect(navegacaoDaEquipe('DONO').map((item) => item.rotulo)).toEqual([
      'Pedidos',
      'Agenda',
      'Contratos',
      'Clientes',
      'Frota',
      'Equipe',
      'Relatório',
      'Locadora',
    ])
  })

  it('o atendente não vê Equipe, Relatório nem Locadora', () => {
    expect(navegacaoDaEquipe('ATENDENTE').map((item) => item.rotulo)).toEqual([
      'Pedidos',
      'Agenda',
      'Contratos',
      'Clientes',
      'Frota',
    ])
  })

  it('Contratos tem ícone próprio, diferente do de Pedidos', () => {
    const icone = (rotulo) => navegacaoDaEquipe('DONO').find((item) => item.rotulo === rotulo).icone
    expect(icone('Contratos')).toBe('documento')
    expect(icone('Pedidos')).not.toBe(icone('Contratos'))
  })
})

describe('navegação do celular', () => {
  it('quatro abas, na ordem do balcão, iguais para dono e atendente', () => {
    expect(abasDoCelular('DONO').map((item) => item.rotulo)).toEqual(['Pedidos', 'Agenda', 'Frota', 'Clientes'])
    expect(abasDoCelular('ATENDENTE').map((item) => item.rotulo)).toEqual(['Pedidos', 'Agenda', 'Frota', 'Clientes'])
  })

  it('o "Mais" do dono: Contratos, Equipe, Relatório, Locadora, Minha conta e Sair', () => {
    expect(itensDoMais('DONO').map((item) => item.rotulo)).toEqual([
      'Contratos',
      'Equipe',
      'Relatório',
      'Locadora',
      'Minha conta',
      'Sair',
    ])
  })

  it('o "Mais" do atendente: Contratos, Minha conta e Sair; Sair é ação, não endereço', () => {
    const itens = itensDoMais('ATENDENTE')
    expect(itens.map((item) => item.rotulo)).toEqual(['Contratos', 'Minha conta', 'Sair'])
    expect(itens[2]).toMatchObject({ sair: true })
    expect(itens[2].para).toBeUndefined()
  })

  it('toda tela da navegação está numa aba ou no "Mais"', () => {
    const noCelular = [...abasDoCelular('DONO'), ...itensDoMais('DONO')].map((item) => item.para)
    navegacaoDaEquipe('DONO').forEach((item) => expect(noCelular).toContain(item.para))
  })

  it('o "Mais" fica marcado nas telas dele, e não nas das abas', () => {
    expect(maisEstaAtivo('DONO', '/equipe/contratos')).toBe(true)
    expect(maisEstaAtivo('DONO', '/equipe/conta')).toBe(true)
    expect(maisEstaAtivo('DONO', '/equipe/relatorio')).toBe(true)
    expect(maisEstaAtivo('DONO', '/equipe/pedidos')).toBe(false)
    expect(maisEstaAtivo('DONO', '/equipe/pedidos/3/vistoria')).toBe(false)
    expect(maisEstaAtivo('DONO', '/equipe/contratosx')).toBe(false)
  })
})

describe('acaoDoMembro', () => {
  it('o dono não tem botão', () => {
    expect(acaoDoMembro({ papel: 'DONO', ativo: true })).toBeNull()
  })

  it('atendente ativo: Desativar, com confirmação que avisa que ele sai na hora', () => {
    expect(acaoDoMembro({ nome: 'Beto', papel: 'ATENDENTE', ativo: true })).toEqual({
      rotulo: 'Desativar',
      ativo: false,
      perigo: true,
      titulo: 'Desativar Beto?',
      texto: 'Ele sai do sistema na hora e não consegue mais entrar. Dá para reativar depois.',
    })
  })

  it('atendente desativado: Reativar', () => {
    expect(acaoDoMembro({ nome: 'Beto', papel: 'ATENDENTE', ativo: false })).toEqual({
      rotulo: 'Reativar',
      ativo: true,
      perigo: false,
      titulo: 'Reativar Beto?',
      texto: 'Ele volta a entrar com o mesmo e-mail e a mesma senha.',
    })
  })
})

describe('podeGerarSenhaProvisoria', () => {
  it('só para atendente, ativo ou não', () => {
    expect(podeGerarSenhaProvisoria({ papel: 'ATENDENTE', ativo: true })).toBe(true)
    expect(podeGerarSenhaProvisoria({ papel: 'ATENDENTE', ativo: false })).toBe(true)
  })

  it('nunca para o dono (ele troca a própria senha em Minha conta)', () => {
    expect(podeGerarSenhaProvisoria({ papel: 'DONO', ativo: true })).toBe(false)
  })
})

describe('mostrarAprovarCliente', () => {
  it('aparece para cliente novo nos modos por cliente e misto', () => {
    expect(mostrarAprovarCliente('POR_CLIENTE', 'AGUARDANDO')).toBe(true)
    expect(mostrarAprovarCliente('MISTO', 'AGUARDANDO')).toBe(true)
  })

  it('não aparece no modo por pedido', () => {
    expect(mostrarAprovarCliente('POR_PEDIDO', 'AGUARDANDO')).toBe(false)
  })

  it('não aparece para cliente já aprovado ou bloqueado', () => {
    expect(mostrarAprovarCliente('POR_CLIENTE', 'APROVADO')).toBe(false)
    expect(mostrarAprovarCliente('MISTO', 'BLOQUEADO')).toBe(false)
  })

  it('não aparece enquanto o modo não chegou', () => {
    expect(mostrarAprovarCliente(undefined, 'AGUARDANDO')).toBe(false)
  })
})

describe('corpoDaAvaliacao', () => {
  it('aprovando com a caixa à mostra, manda o valor dela e os documentos marcados', () => {
    expect(corpoDaAvaliacao(true, ' ok ', true, true, ['CNH'])).toEqual({
      aprovado: true,
      parecer: 'ok',
      aprovarCliente: true,
      documentosConferidos: ['CNH'],
    })
    expect(corpoDaAvaliacao(true, '', true, false)).toEqual({
      aprovado: true,
      parecer: '',
      aprovarCliente: false,
      documentosConferidos: [],
    })
  })

  it('sem a caixa, ou reprovando, não aprova o cliente nem manda documentos', () => {
    expect(corpoDaAvaliacao(true, '', false, true, ['CNH'])).toEqual({
      aprovado: true,
      parecer: '',
      aprovarCliente: false,
      documentosConferidos: ['CNH'],
    })
    expect(corpoDaAvaliacao(false, 'Sem CNH', true, true, ['CNH'])).toEqual({
      aprovado: false,
      parecer: 'Sem CNH',
      aprovarCliente: false,
      documentosConferidos: [],
    })
  })
})

describe('acoesDoPedido', () => {
  it('em análise: avaliar', () => {
    expect(acoesDoPedido('EM_ANALISE')).toEqual(['avaliar'])
  })

  it('aprovado: retirada e cancelar', () => {
    expect(acoesDoPedido('APROVADO')).toEqual(['retirada', 'cancelar'])
  })

  it('retirado: devolução e vistoria', () => {
    expect(acoesDoPedido('RETIRADO')).toEqual(['devolver', 'vistoria'])
  })

  it('devolvido: só a vistoria', () => {
    expect(acoesDoPedido('DEVOLVIDO')).toEqual(['vistoria'])
  })

  it('os outros encerrados não têm ação', () => {
    expect(acoesDoPedido('REPROVADO')).toEqual([])
    expect(acoesDoPedido('CANCELADO')).toEqual([])
  })
})

// O Intl põe um espaço inseparável depois do "R$"; nos testes fica um espaço comum
function semNbsp(linhas) {
  return linhas.map((linha) => linha.map((valor) => valor.replaceAll('R$\u00a0', 'R$ ')))
}

describe('linhasDoPedido', () => {
  const pedido = {
    retirada: '2026-12-11T09:00:00',
    devolucao: '2026-12-13T09:00:00',
    quantidadeDiarias: 2,
    valorDiaria: 219,
    valorTotal: 438,
    caucao: null,
  }

  it('datas, a conta das diárias e o total', () => {
    expect(semNbsp(linhasDoPedido(pedido))).toEqual([
      ['Retirada', 'Sex, 11 dez · 9h'],
      ['Devolução', 'Dom, 13 dez · 9h'],
      ['2 diárias × R$ 219', 'R$ 438'],
    ])
  })

  it('com desconto: diárias sem desconto, a linha do desconto e o total', () => {
    const comDesconto = { ...pedido, quantidadeDiarias: 7, valorDiaria: 129, valorTotal: 812.7, descontoPct: 10, valorDesconto: 90.3, faixaDescontoDias: 7 }
    expect(semNbsp(linhasDoPedido(comDesconto)).slice(2)).toEqual([
      ['7 diárias × R$ 129', 'R$ 903'],
      ['Desconto de 10% (7 diárias ou mais)', '−R$ 90,30'],
      ['Total', 'R$ 812,70'],
    ])
  })

  it('com adicionais: uma linha por adicional e o total com eles', () => {
    const comAdicionais = {
      ...pedido, quantidadeDiarias: 5, valorDiaria: 200, valorTotal: 1125, valorAdicionais: 125,
      adicionais: [{ nome: 'Cadeirinha infantil', valorTotal: 75 }, { nome: 'Motorista extra', valorTotal: 50 }],
    }
    expect(semNbsp(linhasDoPedido(comAdicionais)).slice(2)).toEqual([
      ['5 diárias × R$ 200', 'R$ 1.000'],
      ['Cadeirinha infantil', 'R$ 75'],
      ['Motorista extra', 'R$ 50'],
      ['Total', 'R$ 1.125'],
    ])
  })

  it('caução e devolução real quando houver', () => {
    const linhas = semNbsp(linhasDoPedido({ ...pedido, caucao: 500, devolucaoReal: '2026-12-13T10:30:00' }))
    expect(linhas).toContainEqual(['Devolvido em', 'Dom, 13 dez · 10h30'])
    expect(linhas).toContainEqual(['Caução (fora do total)', 'R$ 500'])
  })
})

describe('situacaoDoCliente', () => {
  it('texto e ícone para cada situação', () => {
    expect(situacaoDoCliente('APROVADO')).toMatchObject({ texto: 'Aprovado', icone: 'check' })
    expect(situacaoDoCliente('AGUARDANDO')).toMatchObject({ texto: 'Aguardando aprovação', icone: 'relogio' })
    expect(situacaoDoCliente('BLOQUEADO')).toMatchObject({ texto: 'Bloqueado', icone: 'alerta' })
  })
})

describe('textoBloqueio', () => {
  it('pergunta com o nome do cliente', () => {
    expect(textoBloqueio('Ana Souza')).toBe('Bloquear Ana Souza? Ele não vai conseguir fazer pedidos.')
  })
})

describe('mostraLembrete', () => {
  const agora = new Date(2026, 11, 10, 15, 0) // 10 dez, 15h
  const pedido = (extra) => ({ status: 'APROVADO', clienteCelular: '31988887777', retirada: '2026-12-12T09:00:00', ...extra })

  it('aparece para aprovado com retirada até 2 dias à frente', () => {
    expect(mostraLembrete(pedido({ retirada: '2026-12-10T09:00:00' }), agora)).toBe(true) // hoje
    expect(mostraLembrete(pedido({ retirada: '2026-12-11T09:00:00' }), agora)).toBe(true)
    expect(mostraLembrete(pedido({ retirada: '2026-12-12T23:30:00' }), agora)).toBe(true) // 2 dias, qualquer hora
  })

  it('não aparece com a retirada a mais de 2 dias nem com ela já passada', () => {
    expect(mostraLembrete(pedido({ retirada: '2026-12-13T08:00:00' }), agora)).toBe(false)
    expect(mostraLembrete(pedido({ retirada: '2026-12-09T09:00:00' }), agora)).toBe(false)
  })

  it('não aparece sem celular (conta excluída)', () => {
    expect(mostraLembrete(pedido({ clienteCelular: null }), agora)).toBe(false)
    expect(mostraLembrete(pedido({ clienteCelular: '' }), agora)).toBe(false)
  })

  it('não aparece fora do status aprovado', () => {
    for (const status of ['EM_ANALISE', 'RETIRADO', 'DEVOLVIDO', 'CANCELADO', 'REPROVADO']) {
      expect(mostraLembrete(pedido({ status }), agora)).toBe(false)
    }
  })
})

describe('tituloDaEquipe', () => {
  it('sem pedidos novos, o título da aba da equipe', () => {
    expect(tituloDaEquipe('Locadora Estrela', 0)).toBe('Locadora Estrela · Equipe')
  })

  it('com pedidos novos, ganha o prefixo "(N) " sem duplicar', () => {
    expect(tituloDaEquipe('Locadora Estrela', 3)).toBe('(3) Locadora Estrela · Equipe')
  })

  it('sem nome da locadora, o prefixo vai sobre AlugaCar', () => {
    expect(tituloDaEquipe('', 2)).toBe('(2) AlugaCar')
  })
})

describe('podeCorrigirDevolucao', () => {
  it('só o dono, e só em pedido devolvido', () => {
    expect(podeCorrigirDevolucao({ status: 'DEVOLVIDO' }, 'DONO')).toBe(true)
    expect(podeCorrigirDevolucao({ status: 'DEVOLVIDO' }, 'ATENDENTE')).toBe(false)
    expect(podeCorrigirDevolucao({ status: 'RETIRADO' }, 'DONO')).toBe(false)
  })
})

describe('situacaoDoCliente (tons)', () => {
  it('Bloqueado fica em erro e Aguardando em espera, tons diferentes', () => {
    expect(situacaoDoCliente('BLOQUEADO').tom).toBe('erro')
    expect(situacaoDoCliente('AGUARDANDO').tom).toBe('espera')
    expect(situacaoDoCliente('APROVADO').tom).toBe('ok')
  })
})

describe('botaoDeSituacao', () => {
  it('cliente aguardando mostra "Aprovar"', () => {
    expect(botaoDeSituacao({ nome: 'Ana', situacao: 'AGUARDANDO' })).toEqual({ rotulo: 'Aprovar', confirmacao: null })
  })

  it('cliente bloqueado mostra "Desbloquear", com a confirmação "Desbloquear {nome}?"', () => {
    expect(botaoDeSituacao({ nome: 'Ana', situacao: 'BLOQUEADO' })).toEqual({
      rotulo: 'Desbloquear',
      confirmacao: 'Desbloquear Ana?',
    })
  })

  it('cliente aprovado não tem botão', () => {
    expect(botaoDeSituacao({ nome: 'Ana', situacao: 'APROVADO' })).toBeNull()
  })
})

describe('busca pelo número do pedido', () => {
  it('aceita só o número, com ou sem "#" e "nº"', () => {
    expect(numeroDaBusca('42')).toBe('42')
    expect(numeroDaBusca(' #42 ')).toBe('42')
    expect(numeroDaBusca('nº 42')).toBe('42')
    expect(numeroDaBusca('Maria')).toBeNull()
    expect(numeroDaBusca('')).toBeNull()
    expect(numeroDaBusca(null)).toBeNull()
    expect(numeroDaBusca('0')).toBeNull()
  })

  it('até 6 dígitos é número de pedido; mais que isso, ou com pontuação, é CPF', () => {
    expect(numeroDaBusca('123456')).toBe('123456')
    expect(numeroDaBusca('1234567')).toBeNull()
    expect(numeroDaBusca('71460238001')).toBeNull()
    expect(numeroDaBusca('714.602')).toBeNull()
  })
})

// Imita o URLSearchParams do navegador, só com o get
function params(objeto) {
  return { get: (chave) => (chave in objeto ? objeto[chave] : null) }
}

describe('filtroDosPedidos (o endereço da tela de pedidos)', () => {
  it('sem nada, os que esperam resposta, primeira página', () => {
    expect(filtroDosPedidos(params({}))).toEqual({ selecao: 'EM_ANALISE', busca: '', numero: null, pagina: 0 })
  })

  it('status, "TODOS", dia do painel e página', () => {
    expect(filtroDosPedidos(params({ status: 'APROVADO', pagina: '3' }))).toMatchObject({ selecao: 'APROVADO', pagina: 2 })
    expect(filtroDosPedidos(params({ status: 'TODOS' }))).toMatchObject({ selecao: '' })
    expect(filtroDosPedidos(params({ dia: 'retirada' }))).toMatchObject({ selecao: 'dia:retirada' })
  })

  it('valores estranhos voltam ao padrão', () => {
    expect(filtroDosPedidos(params({ status: 'XYZ', pagina: '-1', dia: 'ontem' }))).toEqual({
      selecao: 'EM_ANALISE',
      busca: '',
      numero: null,
      pagina: 0,
    })
    expect(filtroDosPedidos(params({ pagina: '1.5' })).pagina).toBe(0)
  })

  it('?busca=42 (o link da agenda) filtra só pelo número', () => {
    expect(filtroDosPedidos(params({ busca: '42', status: 'APROVADO', pagina: '2' }))).toEqual({
      selecao: null,
      busca: '42',
      numero: '42',
      pagina: 0,
    })
  })

  it('buscando um cliente sem escolher status, mostra todos; com status, combina', () => {
    expect(filtroDosPedidos(params({ busca: ' Maria ' }))).toEqual({ selecao: '', busca: 'Maria', numero: null, pagina: 0 })
    expect(filtroDosPedidos(params({ busca: 'Maria', status: 'EM_ANALISE' }))).toMatchObject({ selecao: 'EM_ANALISE' })
  })
})

describe('enderecoDosPedidos', () => {
  it('o padrão não vai para o endereço', () => {
    expect(enderecoDosPedidos({ selecao: 'EM_ANALISE', busca: '', pagina: 0 })).toEqual({})
    expect(enderecoDosPedidos({ selecao: '', busca: 'Maria', pagina: 0 })).toEqual({ busca: 'Maria' })
  })

  it('status, todos, dia e página (a partir de 1)', () => {
    expect(enderecoDosPedidos({ selecao: 'APROVADO', busca: '', pagina: 1 })).toEqual({ status: 'APROVADO', pagina: '2' })
    expect(enderecoDosPedidos({ selecao: '', busca: '', pagina: 0 })).toEqual({ status: 'TODOS' })
    expect(enderecoDosPedidos({ selecao: 'dia:devolucao', busca: '', pagina: 0 })).toEqual({ dia: 'devolucao' })
    expect(enderecoDosPedidos({ selecao: 'EM_ANALISE', busca: 'Maria', pagina: 0 })).toEqual({
      busca: 'Maria',
      status: 'EM_ANALISE',
    })
  })

  it('busca por número leva só o número', () => {
    expect(enderecoDosPedidos({ selecao: 'APROVADO', busca: '42', pagina: 3 })).toEqual({ busca: '42' })
  })

  it('ida e volta: o que se grava é o que se lê', () => {
    const casos = [
      { selecao: 'EM_ANALISE', busca: '', pagina: 0 },
      { selecao: '', busca: '', pagina: 4 },
      { selecao: 'CANCELADO', busca: '714.602.380', pagina: 1 },
      { selecao: 'dia:retirada', busca: '', pagina: 0 },
      { selecao: '', busca: 'Ana', pagina: 0 },
    ]
    casos.forEach((caso) => {
      const lido = filtroDosPedidos(params(enderecoDosPedidos(caso)))
      expect({ selecao: lido.selecao, busca: lido.busca, pagina: lido.pagina }).toEqual(caso)
    })
  })
})

describe('enderecoComBusca', () => {
  it('buscando a partir do padrão, mostra todos; limpando, volta aos que esperam resposta', () => {
    expect(enderecoComBusca(params({}), 'Maria')).toEqual({ busca: 'Maria' })
    expect(enderecoComBusca(params({ busca: 'Maria' }), '')).toEqual({})
  })

  it('o status escolhido continua e a página volta à primeira', () => {
    expect(enderecoComBusca(params({ status: 'APROVADO', pagina: '3' }), 'Ana')).toEqual({ busca: 'Ana', status: 'APROVADO' })
    expect(enderecoComBusca(params({ dia: 'retirada' }), 'Ana')).toEqual({ busca: 'Ana', dia: 'retirada' })
    expect(enderecoComBusca(params({ status: 'TODOS' }), '')).toEqual({ status: 'TODOS' })
  })

  it('saindo de uma busca por número, volta ao padrão', () => {
    expect(enderecoComBusca(params({ busca: '42' }), '')).toEqual({})
    expect(enderecoComBusca(params({ busca: '42' }), 'Ana')).toEqual({ busca: 'Ana' })
  })
})

describe('consultaDosPedidos', () => {
  it('número vale sozinho', () => {
    expect(consultaDosPedidos({ selecao: null, busca: '42', numero: '42', pagina: 0 })).toEqual({ numero: '42', pagina: 0 })
  })

  it('status ou dia, combinados com a busca', () => {
    expect(consultaDosPedidos({ selecao: 'APROVADO', busca: 'Ana', numero: null, pagina: 1 })).toEqual({
      status: 'APROVADO',
      dia: undefined,
      busca: 'Ana',
      pagina: 1,
    })
    expect(consultaDosPedidos({ selecao: 'dia:retirada', busca: '', numero: null, pagina: 0 })).toEqual({
      status: undefined,
      dia: 'retirada',
      busca: undefined,
      pagina: 0,
    })
    expect(consultaDosPedidos({ selecao: '', busca: '', numero: null, pagina: 0 }).status).toBeUndefined()
  })
})

describe('etiquetaDoCliente', () => {
  it('"Cliente novo" só com o pedido esperando resposta', () => {
    expect(etiquetaDoCliente({ situacaoCliente: 'AGUARDANDO', status: 'EM_ANALISE' })).toMatchObject({ texto: 'Cliente novo' })
    expect(etiquetaDoCliente({ situacaoCliente: 'AGUARDANDO', status: 'APROVADO' })).toBeNull()
  })

  it('cliente aprovado nunca tem etiqueta; bloqueado sempre', () => {
    expect(etiquetaDoCliente({ situacaoCliente: 'APROVADO', status: 'EM_ANALISE' })).toBeNull()
    expect(etiquetaDoCliente({ situacaoCliente: 'BLOQUEADO', status: 'DEVOLVIDO' })).toMatchObject({
      texto: 'Cliente bloqueado',
    })
    expect(etiquetaDoCliente({ situacaoCliente: null, status: 'EM_ANALISE' })).toBeNull()
  })
})

describe('mostraNaoBuscou', () => {
  const agora = new Date(2026, 11, 10, 8, 0) // 10 dez, 8h
  const pedido = (extra) => ({ status: 'APROVADO', clienteCelular: '31988887777', retirada: '2026-12-09T23:00:00', ...extra })

  it('aparece a partir do dia seguinte ao da retirada', () => {
    expect(mostraNaoBuscou(pedido(), agora)).toBe(true)
    expect(mostraNaoBuscou(pedido({ retirada: '2026-11-01T09:00:00' }), agora)).toBe(true)
  })

  it('não aparece no dia da retirada nem antes: aí vale o lembrete', () => {
    expect(mostraNaoBuscou(pedido({ retirada: '2026-12-10T07:00:00' }), agora)).toBe(false)
    expect(mostraNaoBuscou(pedido({ retirada: '2026-12-20T09:00:00' }), agora)).toBe(false)
  })

  it('não aparece sem celular, sem data ou fora do status aprovado', () => {
    expect(mostraNaoBuscou(pedido({ clienteCelular: null }), agora)).toBe(false)
    expect(mostraNaoBuscou(pedido({ retirada: null }), agora)).toBe(false)
    for (const status of ['EM_ANALISE', 'RETIRADO', 'DEVOLVIDO', 'CANCELADO', 'REPROVADO']) {
      expect(mostraNaoBuscou(pedido({ status }), agora)).toBe(false)
    }
  })
})
