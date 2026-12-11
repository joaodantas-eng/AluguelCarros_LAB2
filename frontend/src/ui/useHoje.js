import { useEffect, useState } from 'react'
import { msAteOProximoDia } from '../utils/datas'

function mesmoDia(a, b) {
  return a.getFullYear() === b.getFullYear() && a.getMonth() === b.getMonth() && a.getDate() === b.getDate()
}

// Devolve um Date de "agora" que só é trocado quando o dia vira (meia-noite do computador) ou quando a aba
// volta a ficar visível em outro dia. Telas abertas de um dia para o outro passam a enxergar o dia novo.
function useHoje() {
  const [hoje, setHoje] = useState(() => new Date())

  useEffect(() => {
    let timer
    function conferir() {
      setHoje((atual) => {
        const agora = new Date()
        return mesmoDia(atual, agora) ? atual : agora
      })
    }
    function agendar() {
      timer = setTimeout(() => {
        conferir()
        agendar()
      }, msAteOProximoDia(new Date()))
    }
    function aoVoltarParaAba() {
      if (document.visibilityState === 'visible') conferir()
    }
    agendar()
    document.addEventListener('visibilitychange', aoVoltarParaAba)
    return () => {
      clearTimeout(timer)
      document.removeEventListener('visibilitychange', aoVoltarParaAba)
    }
  }, [])

  return hoje
}

export default useHoje
