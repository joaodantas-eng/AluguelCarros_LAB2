import { describe, expect, it } from 'vitest'
import { mascararCelular, mascararCpf, soDigitos } from './mascaras'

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
