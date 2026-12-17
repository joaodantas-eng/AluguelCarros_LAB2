import { describe, expect, it } from 'vitest'
import {
  rotuloDaFrota,
  contadorDeRegras,
  corpoDoCarro,
  erroDoArquivo,
  mostrarAprovacaoPropria,
  moverFoto,
  textoModoAprovacao,
} from './frota'

const MB = 1024 * 1024

describe('erroDoArquivo', () => {
  it('aceita foto de até 5 MB', () => {
    expect(erroDoArquivo({ size: 5 * MB }, 'foto')).toBeNull()
  })

  it('recusa foto acima de 5 MB com a mensagem do servidor', () => {
    expect(erroDoArquivo({ size: 5 * MB + 1 }, 'foto')).toBe('A foto pode ter no máximo 5 MB')
  })

  it('aceita logo de até 1 MB e recusa acima disso', () => {
    expect(erroDoArquivo({ size: MB }, 'logo')).toBeNull()
    expect(erroDoArquivo({ size: MB + 1 }, 'logo')).toBe('O logo pode ter no máximo 1 MB')
  })
})

describe('moverFoto', () => {
  const fotos = [{ id: 1 }, { id: 2 }, { id: 3 }]

  it('troca de lugar com a vizinha e não mexe na lista original', () => {
    expect(moverFoto(fotos, 1, -1).map((f) => f.id)).toEqual([2, 1, 3])
    expect(moverFoto(fotos, 1, 1).map((f) => f.id)).toEqual([1, 3, 2])
    expect(fotos.map((f) => f.id)).toEqual([1, 2, 3])
  })

  it('nas pontas não muda nada', () => {
    expect(moverFoto(fotos, 0, -1).map((f) => f.id)).toEqual([1, 2, 3])
    expect(moverFoto(fotos, 2, 1).map((f) => f.id)).toEqual([1, 2, 3])
  })
})

describe('mostrarAprovacaoPropria', () => {
  it('só no modo misto', () => {
    expect(mostrarAprovacaoPropria('MISTO')).toBe(true)
    expect(mostrarAprovacaoPropria('POR_PEDIDO')).toBe(false)
    expect(mostrarAprovacaoPropria('POR_CLIENTE')).toBe(false)
  })
})

describe('textoModoAprovacao', () => {
  it('traz o nome e a explicação de cada modo', () => {
    expect(textoModoAprovacao('POR_PEDIDO')).toEqual({
      nome: 'Pedido por pedido',
      frase: 'a equipe aprova cada pedido.',
    })
    expect(textoModoAprovacao('POR_CLIENTE').frase).toBe('depois de aprovado, os pedidos dele já saem aprovados.')
    expect(textoModoAprovacao('MISTO').frase).toBe('como o anterior, mas carros marcados pedem aprovação toda vez.')
  })
})

describe('contadorDeRegras', () => {
  it('mostra quantos caracteres de 5000', () => {
    expect(contadorDeRegras('abc')).toBe('3 de 5000')
    expect(contadorDeRegras(null)).toBe('0 de 5000')
  })
})

describe('corpoDoCarro', () => {
  const base = {
    marca: 'Fiat', modelo: 'Argo', ano: '2024', cor: 'Branco', placa: ' abc1d23 ', numeroFrota: '3',
    categoria: 'HATCH', cambio: 'MANUAL', lugares: '5', malas: '2', valorDiaria: '150.5',
    documentosExigidos: [], observacaoDocumentos: '', codigoFipe: '', combustivel: '',
    caucao: '', itensIncluidos: [' Tanque cheio ', '', '  '], arCondicionado: true, aprovacaoPropria: false,
  }

  it('converte números, limpa a placa e os itens', () => {
    const corpo = corpoDoCarro(base)
    expect(corpo.ano).toBe(2024)
    expect(corpo.numeroFrota).toBe(3)
    expect(corpo.valorDiaria).toBe(150.5)
    expect(corpo.placa).toBe('ABC1D23')
    expect(corpo.itensIncluidos).toEqual(['Tanque cheio'])
  })

  it('caução vazia vai como nula e caução preenchida vai como número', () => {
    expect(corpoDoCarro(base).caucao).toBeNull()
    expect(corpoDoCarro({ ...base, caucao: '800' }).caucao).toBe(800)
  })

  it('não leva o que o servidor devolve e o formulário não edita', () => {
    const corpo = corpoDoCarro({ ...base, id: 9, ativo: true, fotos: [{ id: 1 }] })
    expect(corpo).not.toHaveProperty('id')
    expect(corpo).not.toHaveProperty('ativo')
    expect(corpo).not.toHaveProperty('fotos')
  })
})

describe('rotuloDaFrota', () => {
  it('sempre "Nº" com dois dígitos', () => {
    expect(rotuloDaFrota(1)).toBe('Nº 01')
    expect(rotuloDaFrota(12)).toBe('Nº 12')
    expect(rotuloDaFrota(123)).toBe('Nº 123')
  })
})
