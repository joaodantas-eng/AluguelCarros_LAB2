import { describe, expect, it } from 'vitest'
import {
  MAXIMO_FOTOS_VISTORIA,
  fotosDoMomento,
  podeApagarFoto,
  podeTentarDeNovo,
  podeEnviarNoMomento,
  temVistoria,
  textoDoPrazo,
  vistoriaFechada,
  aceitaFotos,
  textoSemFotos,
} from './vistoria'

const retirado = { status: 'RETIRADO', devolucaoReal: null, apagarDevolucaoAte: null, fotos: [] }
const devolvido = {
  status: 'DEVOLVIDO',
  devolucaoReal: '2026-12-10T10:00:00',
  apagarDevolucaoAte: '2026-12-12T10:00:00',
  fotos: [],
}
const daRetirada = { id: 1, momento: 'RETIRADA', ordem: 0 }
const daDevolucao = { id: 2, momento: 'DEVOLUCAO', ordem: 0 }

describe('podeApagarFoto', () => {
  const agora = new Date(2026, 11, 11, 9, 0)

  it('a da retirada pode enquanto o carro está retirado', () => {
    expect(podeApagarFoto(daRetirada, retirado, agora)).toBe(true)
  })

  it('a da retirada também pode até 48 horas depois de registrada a devolução, o próprio limite incluído', () => {
    expect(podeApagarFoto(daRetirada, devolvido, agora)).toBe(true)
    expect(podeApagarFoto(daRetirada, devolvido, new Date(2026, 11, 12, 10, 0))).toBe(true)
    expect(podeApagarFoto(daRetirada, devolvido, new Date(2026, 11, 12, 10, 1))).toBe(false)
  })

  it('a da retirada de pedido devolvido sem a hora do registro fica fixa', () => {
    expect(podeApagarFoto(daRetirada, { ...devolvido, apagarDevolucaoAte: null }, agora)).toBe(false)
  })

  it('a da devolução pode até 48 horas depois da devolução, o próprio limite incluído', () => {
    expect(podeApagarFoto(daDevolucao, devolvido, agora)).toBe(true)
    expect(podeApagarFoto(daDevolucao, devolvido, new Date(2026, 11, 12, 10, 0))).toBe(true)
    expect(podeApagarFoto(daDevolucao, devolvido, new Date(2026, 11, 12, 10, 1))).toBe(false)
  })

  it('sem o prazo (dado estranho) não pode', () => {
    expect(podeApagarFoto(daDevolucao, { ...devolvido, apagarDevolucaoAte: null }, agora)).toBe(false)
    expect(podeApagarFoto(daDevolucao, retirado, agora)).toBe(false)
  })
})

describe('textoDoPrazo', () => {
  it('retirado: as fotos da retirada podem ser apagadas até 48 horas depois de registrar a devolução', () => {
    expect(textoDoPrazo(retirado, new Date(2026, 11, 11, 9, 0))).toBe(
      'As fotos da retirada podem ser apagadas até 48 horas depois de registrada a devolução.',
    )
  })

  it('devolvido dentro do prazo: diz até quando', () => {
    expect(textoDoPrazo(devolvido, new Date(2026, 11, 11, 9, 0))).toBe(
      'As fotos da retirada e da devolução podem ser apagadas até Sáb, 12 dez · 10h. Depois disso a vistoria fica fixa.',
    )
  })

  it('depois do prazo: vistoria fixa', () => {
    expect(textoDoPrazo(devolvido, new Date(2026, 11, 12, 10, 1))).toBe(
      'A vistoria está fechada: as fotos não podem mais ser apagadas.',
    )
  })
})

describe('podeEnviarNoMomento', () => {
  it('retirada com o carro retirado ou devolvido', () => {
    expect(podeEnviarNoMomento('RETIRADA', 'RETIRADO')).toBe(true)
    expect(podeEnviarNoMomento('RETIRADA', 'DEVOLVIDO')).toBe(true)
    expect(podeEnviarNoMomento('RETIRADA', 'APROVADO')).toBe(false)
  })

  it('devolução só com o carro devolvido', () => {
    expect(podeEnviarNoMomento('DEVOLUCAO', 'RETIRADO')).toBe(false)
    expect(podeEnviarNoMomento('DEVOLUCAO', 'DEVOLVIDO')).toBe(true)
  })
})

describe('fotosDoMomento e temVistoria', () => {
  it('separa por momento, na ordem', () => {
    const fotos = [daDevolucao, { id: 3, momento: 'RETIRADA', ordem: 1 }, daRetirada]
    expect(fotosDoMomento(fotos, 'RETIRADA').map((f) => f.id)).toEqual([1, 3])
    expect(fotosDoMomento(fotos, 'DEVOLUCAO').map((f) => f.id)).toEqual([2])
    expect(fotosDoMomento(null, 'RETIRADA')).toEqual([])
  })

  it('o cliente só vê a seção com o pedido retirado ou devolvido', () => {
    expect(temVistoria('RETIRADO')).toBe(true)
    expect(temVistoria('DEVOLVIDO')).toBe(true)
    expect(temVistoria('APROVADO')).toBe(false)
  })

  it('o limite é o do servidor', () => {
    expect(MAXIMO_FOTOS_VISTORIA).toBe(12)
  })
})

describe('podeTentarDeNovo', () => {
  it('erro de rede (sem status) e 5xx podem tentar de novo; 4xx não', () => {
    expect(podeTentarDeNovo(new Error('sem rede'))).toBe(true)
    expect(podeTentarDeNovo({ status: 500 })).toBe(true)
    expect(podeTentarDeNovo({ status: 503 })).toBe(true)
    expect(podeTentarDeNovo({ status: 404 })).toBe(false)
    expect(podeTentarDeNovo({ status: 403 })).toBe(false)
  })
})

describe('vistoria fechada', () => {
  const dentro = new Date(2026, 11, 12, 10, 0)
  const depois = new Date(2026, 11, 12, 10, 1)

  it('fecha só depois do prazo de 48 horas da devolução', () => {
    expect(vistoriaFechada(retirado, depois)).toBe(false)
    expect(vistoriaFechada(devolvido, dentro)).toBe(false)
    expect(vistoriaFechada(devolvido, depois)).toBe(true)
    expect(vistoriaFechada({ ...devolvido, apagarDevolucaoAte: null }, dentro)).toBe(true)
  })

  it('fechada, não oferece "Tirar ou escolher fotos" em nenhum momento', () => {
    expect(aceitaFotos('RETIRADA', devolvido, dentro)).toBe(true)
    expect(aceitaFotos('DEVOLUCAO', devolvido, dentro)).toBe(true)
    expect(aceitaFotos('RETIRADA', devolvido, depois)).toBe(false)
    expect(aceitaFotos('DEVOLUCAO', devolvido, depois)).toBe(false)
    expect(aceitaFotos('RETIRADA', retirado, depois)).toBe(true)
    expect(aceitaFotos('DEVOLUCAO', retirado, depois)).toBe(false)
  })

  it('o texto do momento sem fotos', () => {
    expect(textoSemFotos('RETIRADA', retirado, dentro)).toBe('Nenhuma foto ainda.')
    expect(textoSemFotos('DEVOLUCAO', retirado, dentro)).toBe(
      'As fotos da devolução entram depois de registrar a devolução do carro.',
    )
    expect(textoSemFotos('DEVOLUCAO', devolvido, depois)).toBe('Nenhuma foto foi registrada.')
  })
})
