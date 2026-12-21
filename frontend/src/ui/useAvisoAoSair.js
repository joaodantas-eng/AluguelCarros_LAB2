import { useCallback, useEffect } from 'react'
import { useBlocker } from 'react-router-dom'
import { deveBloquear } from '../utils/saida'

// Enquanto houver mudança não salva:
// - fechar a aba, recarregar ou sair do site pergunta antes (o navegador mostra a pergunta dele);
// - trocar de tela dentro do site (aba do menu, Voltar do navegador, botões da tela) fica parado até a pessoa
//   responder. Devolve { sair, ficar } enquanto a troca está parada (a tela mostra o ConfirmarSaida), senão null.
// Sem mudança (ou salvando), nada é registrado e a troca de tela segue direto.
function useAvisoAoSair(temMudanca) {
  useEffect(() => {
    if (!temMudanca) return undefined
    function avisar(evento) {
      evento.preventDefault()
      evento.returnValue = '' // navegadores mais antigos só perguntam com returnValue
    }
    window.addEventListener('beforeunload', avisar)
    return () => window.removeEventListener('beforeunload', avisar)
  }, [temMudanca])

  const bloquear = useCallback(
    ({ currentLocation, nextLocation }) => deveBloquear({ temMudanca, atual: currentLocation, proximo: nextLocation }),
    [temMudanca],
  )
  const bloqueio = useBlocker(bloquear)
  if (bloqueio.state !== 'blocked') return null
  return { sair: () => bloqueio.proceed(), ficar: () => bloqueio.reset() }
}

export default useAvisoAoSair
