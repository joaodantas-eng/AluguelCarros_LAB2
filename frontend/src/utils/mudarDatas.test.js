import { describe, expect, test } from 'vitest'
import {
  avisoDatasAlteradas,
  conferirNovasDatas,
  corpoDaMudanca,
  juntarData,
  limiteDaRetirada,
  mudouAsDatas,
  novoTotal,
  separarData,
  textoDiarias,
} from './mudarDatas'

// "Agora" fixo dos testes: segunda, 21 dez 2026, 10:00
const agora = new Date(2026, 11, 21, 10, 0)
const pedido = {
  id: 7,
  automovelId: 3,
  retirada: '2026-12-28T09:00:00',
  devolucao: '2026-12-30T09:00:00',
  observacao: 'Chego de ônibus',
  adicionais: [
    { nome: 'Cadeirinha', valor: 15, cobranca: 'POR_DIA', valorTotal: 30 },
    { nome: 'Entrega', valor: 40.5, cobranca: 'POR_ALUGUEL', valorTotal: 40.5 },
  ],
}

describe('separarData e juntarData', () => {
  test('separa o texto da API (com segundos) em dia e hora', () => {
    expect(separarData('2026-12-28T09:00:00')).toEqual({ dia: '2026-12-28', hora: '09:00' })
  })

  test('separa uma Date', () => {
    expect(separarData(new Date(2027, 0, 5, 14, 30))).toEqual({ dia: '2027-01-05', hora: '14:30' })
  })

  test('texto estranho vira campos vazios', () => {
    expect(separarData('ontem')).toEqual({ dia: '', hora: '' })
  })

  test('junta dia e hora; faltando um deles ou data impossível, null', () => {
    expect(juntarData({ dia: '2026-12-28', hora: '09:00' })).toEqual(new Date(2026, 11, 28, 9, 0))
    expect(juntarData({ dia: '2026-12-28', hora: '' })).toBeNull()
    expect(juntarData({ dia: '', hora: '09:00' })).toBeNull()
    expect(juntarData({ dia: '2027-02-31', hora: '09:00' })).toBeNull()
  })
})

describe('conferirNovasDatas', () => {
  const amanha = new Date(2026, 11, 22, 9, 0)

  test('datas certas: null', () => {
    expect(conferirNovasDatas(amanha, new Date(2026, 11, 24, 9, 0), agora)).toBeNull()
  })

  test('falta data', () => {
    expect(conferirNovasDatas(null, amanha, agora)).toBe('Escolha o dia e a hora da retirada e da devolução.')
    expect(conferirNovasDatas(amanha, null, agora)).toBe('Escolha o dia e a hora da retirada e da devolução.')
  })

  test('retirada no passado ou agora', () => {
    expect(conferirNovasDatas(new Date(2026, 11, 20, 9, 0), amanha, agora)).toBe('A retirada precisa ser depois de agora.')
    expect(conferirNovasDatas(agora, amanha, agora)).toBe('A retirada precisa ser depois de agora.')
  })

  test('retirada até 1 ano à frente: o instante do limite ainda vale, um minuto depois não', () => {
    const limite = limiteDaRetirada(agora)
    expect(limite).toEqual(new Date(2027, 11, 21, 10, 0))
    const depois = new Date(2027, 11, 23, 10, 0)
    expect(conferirNovasDatas(limite, depois, agora)).toBeNull()
    expect(conferirNovasDatas(new Date(2027, 11, 21, 10, 1), depois, agora)).toBe(
      'A retirada pode ser marcada até 1 ano à frente.',
    )
  })

  test('devolução antes ou igual à retirada', () => {
    expect(conferirNovasDatas(amanha, amanha, agora)).toBe('A devolução precisa ser depois da retirada.')
    expect(conferirNovasDatas(amanha, new Date(2026, 11, 21, 23, 0), agora)).toBe(
      'A devolução precisa ser depois da retirada.',
    )
  })

  test('90 diárias passam; 90 e um minuto já é a 91ª e não passa', () => {
    const noventa = new Date(amanha.getTime() + 90 * 24 * 3600000)
    expect(conferirNovasDatas(amanha, noventa, agora)).toBeNull()
    expect(conferirNovasDatas(amanha, new Date(noventa.getTime() + 60000), agora)).toBe(
      'O aluguel pode ter no máximo 90 diárias. Para períodos maiores, fale com a locadora.',
    )
  })
})

describe('mudouAsDatas', () => {
  test('as mesmas datas (a API manda com segundos): não mudou', () => {
    expect(mudouAsDatas(pedido, new Date(2026, 11, 28, 9, 0), new Date(2026, 11, 30, 9, 0))).toBe(false)
  })

  test('outra hora na devolução: mudou', () => {
    expect(mudouAsDatas(pedido, new Date(2026, 11, 28, 9, 0), new Date(2026, 11, 30, 10, 0))).toBe(true)
  })

  test('outra retirada: mudou', () => {
    expect(mudouAsDatas(pedido, new Date(2026, 11, 27, 9, 0), new Date(2026, 11, 30, 9, 0))).toBe(true)
  })

  test('sem data escolhida: não conta como mudança', () => {
    expect(mudouAsDatas(pedido, null, new Date(2026, 11, 30, 9, 0))).toBe(false)
  })
})

describe('novoTotal', () => {
  test('cotação mais os adicionais do pedido refeitos para as novas diárias', () => {
    // 4 diárias: cadeirinha 15 × 4 = 60, entrega 40,50 uma vez
    expect(novoTotal({ quantidadeDiarias: 4, valorTotal: 812.7 }, pedido.adicionais)).toEqual({
      quantidadeDiarias: 4,
      valorTotal: 913.2,
    })
  })

  test('sem adicionais, o total é o da cotação', () => {
    expect(novoTotal({ quantidadeDiarias: 2, valorTotal: 438 }, [])).toEqual({ quantidadeDiarias: 2, valorTotal: 438 })
    expect(novoTotal({ quantidadeDiarias: 2, valorTotal: 438 }, undefined).valorTotal).toBe(438)
  })

  test('soma em centavos, sem erro de vírgula', () => {
    const adicionais = [{ valor: 0.1, cobranca: 'POR_DIA' }, { valor: 0.2, cobranca: 'POR_ALUGUEL' }]
    expect(novoTotal({ quantidadeDiarias: 1, valorTotal: 0.1 }, adicionais).valorTotal).toBe(0.4)
  })
})

test('textoDiarias', () => {
  expect(textoDiarias(1)).toBe('1 diária')
  expect(textoDiarias(3)).toBe('3 diárias')
})

describe('corpoDaMudanca', () => {
  test('mesmo carro e observação, datas novas e sem a lista de adicionais (o servidor mantém os do pedido)', () => {
    const corpo = corpoDaMudanca(pedido, new Date(2027, 0, 5, 9, 0), new Date(2027, 0, 8, 18, 30))
    expect(corpo).toEqual({
      automovelId: 3,
      retirada: '2027-01-05T09:00',
      devolucao: '2027-01-08T18:30',
      observacao: 'Chego de ônibus',
    })
    expect('adicionais' in corpo).toBe(false)
  })

  test('sem observação manda null', () => {
    const corpo = corpoDaMudanca({ ...pedido, observacao: undefined }, new Date(2027, 0, 5, 9, 0), new Date(2027, 0, 8, 9, 0))
    expect(corpo.observacao).toBeNull()
  })
})

test('avisoDatasAlteradas', () => {
  expect(avisoDatasAlteradas({ id: 7, retirada: '2027-01-05T09:00:00', devolucao: '2027-01-08T18:30:00' })).toEqual({
    tom: 'ok',
    titulo: 'Datas alteradas.',
    texto: 'O pedido nº 7 agora vai de Ter, 5 jan · 9h a Sex, 8 jan · 18h30.',
  })
})
