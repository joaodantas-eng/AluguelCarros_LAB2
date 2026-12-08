import { describe, expect, it } from 'vitest'
import { formularioAlterado } from './formulario'

describe('formularioAlterado', () => {
  const inicial = { marca: 'Fiat', itensIncluidos: ['ar'], aprovacaoPropria: false }

  it('igual ao inicial não é alteração', () => {
    expect(formularioAlterado(inicial, { marca: 'Fiat', itensIncluidos: ['ar'], aprovacaoPropria: false })).toBe(false)
  })

  it('campo mudado ou lista mudada é alteração', () => {
    expect(formularioAlterado(inicial, { ...inicial, marca: 'VW' })).toBe(true)
    expect(formularioAlterado(inicial, { ...inicial, itensIncluidos: ['ar', 'gps'] })).toBe(true)
  })
})
