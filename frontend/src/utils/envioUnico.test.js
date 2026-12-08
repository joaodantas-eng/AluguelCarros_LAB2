import { describe, expect, it } from 'vitest'
import { criarTrava } from './envioUnico'

describe('criarTrava', () => {
  it('dois disparos seguidos (antes da primeira terminar) executam a ação uma vez só', async () => {
    const trava = criarTrava()
    let chamadas = 0
    let liberar
    const acao = () => {
      chamadas += 1
      return new Promise((resolve) => {
        liberar = resolve
      })
    }
    const primeira = trava(acao)
    const segunda = trava(acao)
    expect(chamadas).toBe(1)
    liberar('ok')
    expect(await primeira).toBe('ok')
    expect(await segunda).toBeUndefined()
    expect(chamadas).toBe(1)
  })

  it('depois que a ação termina, dá para enviar de novo', async () => {
    const trava = criarTrava()
    let chamadas = 0
    await trava(async () => { chamadas += 1 })
    await trava(async () => { chamadas += 1 })
    expect(chamadas).toBe(2)
  })

  it('se a ação falhar, a trava solta e o erro sobe', async () => {
    const trava = criarTrava()
    await expect(trava(async () => { throw new Error('falhou') })).rejects.toThrow('falhou')
    expect(await trava(async () => 'de novo')).toBe('de novo')
  })
})
