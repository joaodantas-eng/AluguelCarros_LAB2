import { describe, expect, it } from 'vitest'
import {
  acoesDoPedido,
  mostraLembrete,
  tituloDaEquipe,
  corpoDaAvaliacao,
  filtrarClientes,
  linhasDoPedido,
  mostrarAprovarCliente,
  navegacaoDaEquipe,
  numeroDaBusca,
  filtroInicialDosPedidos,
  filtroParaBuscaDoEndereco,
  acaoDoMembro,
  podeGerarSenhaProvisoria,
  situacaoDoCliente,
  botaoDeSituacao,
  textoBloqueio,
  podeCorrigirDevolucao,
} from './equipe'

describe('navegacaoDaEquipe', () => {
  it('o dono vê Pedidos, Contratos, Clientes, Frota, Agenda, Equipe, Relatório e Locadora', () => {
    expect(navegacaoDaEquipe('DONO').map((item) => item.rotulo)).toEqual([
      'Pedidos',
      'Contratos',
      'Clientes',
      'Frota',
      'Agenda',
      'Equipe',
      'Relatório',
      'Locadora',
    ])
  })

  it('o atendente não vê Equipe, Relatório nem Locadora, mas vê Contratos e Agenda', () => {
    expect(navegacaoDaEquipe('ATENDENTE').map((item) => item.rotulo)).toEqual([
      'Pedidos',
      'Contratos',
      'Clientes',
      'Frota',
      'Agenda',
    ])
  })

  it('Agenda e Relatório ficam só na barra lateral (o celular já tem 6 abas)', () => {
    const soLateral = navegacaoDaEquipe('DONO').filter((item) => item.soBarraLateral).map((item) => item.rotulo)
    expect(soLateral).toEqual(['Agenda', 'Relatório'])
    expect(navegacaoDaEquipe('DONO').filter((item) => !item.soBarraLateral)).toHaveLength(6)
  })

  it('cada item aponta para a rota da equipe', () => {
    expect(navegacaoDaEquipe('DONO').map((item) => item.para)).toEqual([
      '/equipe/pedidos',
      '/equipe/contratos',
      '/equipe/clientes',
      '/equipe/frota',
      '/equipe/agenda',
      '/equipe/equipe',
      '/equipe/relatorio',
      '/equipe/locadora',
    ])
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
  it('aprovando com a caixa à mostra, manda o valor dela', () => {
    expect(corpoDaAvaliacao(true, ' ok ', true, true)).toEqual({ aprovado: true, parecer: 'ok', aprovarCliente: true })
    expect(corpoDaAvaliacao(true, '', true, false)).toEqual({ aprovado: true, parecer: '', aprovarCliente: false })
  })

  it('sem a caixa, ou reprovando, não aprova o cliente', () => {
    expect(corpoDaAvaliacao(true, '', false, true)).toEqual({ aprovado: true, parecer: '', aprovarCliente: false })
    expect(corpoDaAvaliacao(false, 'Sem CNH', true, true)).toEqual({
      aprovado: false,
      parecer: 'Sem CNH',
      aprovarCliente: false,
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

describe('filtrarClientes', () => {
  const clientes = [
    { id: 1, situacao: 'APROVADO' },
    { id: 2, situacao: 'AGUARDANDO' },
    { id: 3, situacao: 'BLOQUEADO' },
    { id: 4, situacao: 'AGUARDANDO' },
  ]

  it('sem filtro, todos', () => {
    expect(filtrarClientes(clientes, '')).toHaveLength(4)
  })

  it('só os da situação escolhida', () => {
    expect(filtrarClientes(clientes, 'AGUARDANDO').map((c) => c.id)).toEqual([2, 4])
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

  it('a tela abre filtrada pelo número que vem em ?busca=; sem ele, nos pedidos em análise', () => {
    expect(filtroInicialDosPedidos('42')).toBe('numero:42')
    expect(filtroInicialDosPedidos('abc')).toBe('EM_ANALISE')
    expect(filtroInicialDosPedidos(null)).toBe('EM_ANALISE')
  })

  it('o endereço com outro número filtra por ele; com o mesmo número, nada muda', () => {
    expect(filtroParaBuscaDoEndereco('42', 'EM_ANALISE')).toEqual({ filtro: 'numero:42', texto: '42' })
    expect(filtroParaBuscaDoEndereco('7', 'numero:42')).toEqual({ filtro: 'numero:7', texto: '7' })
    expect(filtroParaBuscaDoEndereco('42', 'numero:42')).toBeNull()
  })

  it('o endereço sem ?busca= volta ao filtro padrão só quando o filtro era por número', () => {
    expect(filtroParaBuscaDoEndereco(null, 'numero:42')).toEqual({ filtro: 'EM_ANALISE', texto: '' })
    expect(filtroParaBuscaDoEndereco(null, 'EM_ANALISE')).toBeNull()
    expect(filtroParaBuscaDoEndereco(null, 'dia:2026-12-11')).toBeNull()
  })

  it('um ?busca= que não é número não mexe no filtro', () => {
    expect(filtroParaBuscaDoEndereco('abc', 'numero:42')).toBeNull()
    expect(filtroParaBuscaDoEndereco('', 'numero:42')).toBeNull()
  })
})
