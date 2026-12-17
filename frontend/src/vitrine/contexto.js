import { createContext, useContext, useMemo } from 'react'
import { useSearchParams } from 'react-router-dom'
import useHoje from '../ui/useHoje'
import { lerDatas, paraParametro } from '../utils/datas'

// Contexto da vitrine: a locadora carregada pelo LayoutVitrine e a vaga da doca (para o porta-chaves)
export const ContextoVitrine = createContext({ locadora: null, vaga: null })

// A locadora da vitrine atual (as telas dentro do LayoutVitrine sempre a recebem carregada)
export function useLocadora() {
  const { locadora } = useContext(ContextoVitrine)
  return { locadora }
}

// Datas da vitrine, lidas da URL (com a sugestão quando faltam ou não fazem sentido).
// passaram: a URL trazia datas que já passaram; a tela mostra o aviso (AvisoDatasPassadas) e usa a sugestão.
// mudarDatas(retirada, devolucao) grava as duas de volta na URL, mantendo os outros filtros, sem criar
// uma entrada nova no histórico (o "Voltar" leva à tela anterior, não às datas anteriores).
export function useDatasDaVitrine() {
  const [parametros, setParametros] = useSearchParams()
  const agora = useHoje() // acompanha a virada do dia em telas abertas de um dia para o outro
  const textoRetirada = parametros.get('retirada')
  const textoDevolucao = parametros.get('devolucao')

  const { retirada, devolucao, passaram } = useMemo(
    () => lerDatas({ get: (chave) => (chave === 'retirada' ? textoRetirada : textoDevolucao) }, agora),
    [textoRetirada, textoDevolucao, agora],
  )

  function mudarDatas(novaRetirada, novaDevolucao) {
    setParametros(
      (atuais) => {
        const proximos = new URLSearchParams(atuais)
        proximos.set('retirada', paraParametro(novaRetirada))
        proximos.set('devolucao', paraParametro(novaDevolucao))
        return proximos
      },
      { replace: true },
    )
  }

  return { retirada, devolucao, passaram, mudarDatas }
}
