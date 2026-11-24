import { createContext, useContext, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { lerDatas, paraParametro } from '../utils/datas'

// Contexto da vitrine: a locadora carregada pelo LayoutVitrine e a vaga da doca (para o porta-chaves)
export const ContextoVitrine = createContext({ locadora: null, vaga: null })

// A locadora da vitrine atual (as telas dentro do LayoutVitrine sempre a recebem carregada)
export function useLocadora() {
  const { locadora } = useContext(ContextoVitrine)
  return { locadora }
}

// Datas da vitrine, lidas da URL (com a sugestão quando faltam ou não fazem sentido).
// mudarDatas(retirada, devolucao) grava as duas de volta na URL, mantendo os outros filtros.
export function useDatasDaVitrine() {
  const [parametros, setParametros] = useSearchParams()
  const [agora] = useState(() => new Date())
  const textoRetirada = parametros.get('retirada')
  const textoDevolucao = parametros.get('devolucao')

  const { retirada, devolucao } = useMemo(
    () => lerDatas({ get: (chave) => (chave === 'retirada' ? textoRetirada : textoDevolucao) }, agora),
    [textoRetirada, textoDevolucao, agora],
  )

  function mudarDatas(novaRetirada, novaDevolucao) {
    setParametros((atuais) => {
      const proximos = new URLSearchParams(atuais)
      proximos.set('retirada', paraParametro(novaRetirada))
      proximos.set('devolucao', paraParametro(novaDevolucao))
      return proximos
    })
  }

  return { retirada, devolucao, mudarDatas }
}
