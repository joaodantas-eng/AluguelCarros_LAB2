import { describe, expect, it } from 'vitest'
import { aplicarMascara, mascararCelular, mascararCpf, posicaoDoCursor, soDigitos } from './mascaras'

describe('mascararCpf', () => {
  it('formata os 11 dígitos', () => {
    expect(mascararCpf('52998224725')).toBe('529.982.247-25')
  })

  it('formata enquanto digita, sem pontuação sobrando no fim', () => {
    expect(mascararCpf('')).toBe('')
    expect(mascararCpf('529')).toBe('529')
    expect(mascararCpf('5299')).toBe('529.9')
    expect(mascararCpf('529982')).toBe('529.982')
    expect(mascararCpf('5299822')).toBe('529.982.2')
    expect(mascararCpf('5299822472')).toBe('529.982.247-2')
  })

  it('descarta o que não é dígito e corta em 11', () => {
    expect(mascararCpf('529.982.247-25')).toBe('529.982.247-25')
    expect(mascararCpf('abc529x98')).toBe('529.98')
    expect(mascararCpf('529982247251234')).toBe('529.982.247-25')
  })
})

describe('mascararCelular', () => {
  it('celular de 11 dígitos', () => {
    expect(mascararCelular('31987654321')).toBe('(31) 98765-4321')
  })

  it('fixo de 10 dígitos', () => {
    expect(mascararCelular('3133334444')).toBe('(31) 3333-4444')
  })

  it('formata enquanto digita', () => {
    expect(mascararCelular('')).toBe('')
    expect(mascararCelular('3')).toBe('(3')
    expect(mascararCelular('31')).toBe('(31')
    expect(mascararCelular('319')).toBe('(31) 9')
    expect(mascararCelular('319876')).toBe('(31) 9876')
    expect(mascararCelular('3198765')).toBe('(31) 9876-5')
  })

  it('colado com +55, o código do país sai', () => {
    expect(mascararCelular('+55 31 98765-4321')).toBe('(31) 98765-4321')
    expect(mascararCelular('+55 (31) 3333-4444')).toBe('(31) 3333-4444')
    // DDD 55 sem o código do país continua como está
    expect(mascararCelular('55999998888')).toBe('(55) 99999-8888')
  })

  it('descarta o que não é dígito e corta em 11', () => {
    expect(mascararCelular('(31) 98765-4321')).toBe('(31) 98765-4321')
    expect(mascararCelular('3198765432199')).toBe('(31) 98765-4321')
  })
})

describe('soDigitos', () => {
  it('tira tudo que não é número', () => {
    expect(soDigitos('(31) 98765-4321')).toBe('31987654321')
    expect(soDigitos(null)).toBe('')
  })
})

describe('posicaoDoCursor', () => {
  it('fica logo depois do enésimo dígito', () => {
    expect(posicaoDoCursor('529.982.247-25', 0)).toBe(0)
    expect(posicaoDoCursor('529.982.247-25', 3)).toBe(3)
    expect(posicaoDoCursor('529.982.247-25', 4)).toBe(5)
    expect(posicaoDoCursor('(31) 98765-4321', 2)).toBe(3)
    expect(posicaoDoCursor('(31) 98765-4321', 3)).toBe(6)
  })

  it('com mais dígitos do que o texto tem, vai para o fim', () => {
    expect(posicaoDoCursor('529.9', 9)).toBe(5)
  })
})

describe('aplicarMascara', () => {
  it('digitar no meio mantém o cursor depois do dígito novo', () => {
    // "529.982.247-25" com o 1 digitado depois do 529 (cursor era 3, agora 4)
    const r = aplicarMascara('529.982.247-2', '5291.982.247-2', 4, mascararCpf)
    expect(r.texto).toBe('529.198.224-72')
    expect(r.cursor).toBe(5)
  })

  it('apagar no meio mantém o cursor no lugar', () => {
    // Apaga o 8 de "529.982.247-25" (estava na posição 5)
    const r = aplicarMascara('529.982.247-25', '529.92.247-25', 5, mascararCpf)
    expect(r.texto).toBe('529.922.472-5')
    expect(r.cursor).toBe(5)
  })

  it('Backspace logo depois de ponto ou traço apaga o dígito de antes', () => {
    // Cursor depois do "." (posição 4): o navegador apagou o ponto
    const r = aplicarMascara('529.982.247-25', '529982.247-25', 3, mascararCpf)
    expect(r.texto).toBe('529.822.472-5')
    expect(r.cursor).toBe(2)
    const t = aplicarMascara('(31) 98765-4321', '(31) 987654321', 10, mascararCelular)
    expect(t.texto).toBe('(31) 9876-4321')
    expect(t.cursor).toBe(9)
  })

  it('colar com +55 deixa o cursor no fim do número', () => {
    const r = aplicarMascara('', '+55 31 98765-4321', 17, mascararCelular)
    expect(r.texto).toBe('(31) 98765-4321')
    expect(r.cursor).toBe(15)
  })

  it('letra digitada não mexe no texto nem anda com o cursor', () => {
    const r = aplicarMascara('529.9', '529.x9', 5, mascararCpf)
    expect(r.texto).toBe('529.9')
    expect(r.cursor).toBe(3)
  })
})
