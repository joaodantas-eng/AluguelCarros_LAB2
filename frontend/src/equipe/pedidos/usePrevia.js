import { useEffect, useState } from 'react'
import { previaDaDevolucao, ehSessaoVencida } from '../../services/api'

// Prévia da devolução, pedida ao back (o mesmo cálculo da devolução, sem gravar) um pouco depois de a pessoa
// parar de digitar. corpo nulo = ainda não dá para calcular (falta a data ou o km está errado).
const ESPERA_DA_PREVIA = 400

function usePrevia(pedidoId, corpo) {
  const chave = corpo ? JSON.stringify(corpo) : null
  const [previa, setPrevia] = useState({ chave: null, dados: null, erro: '' })
  useEffect(() => {
    if (!chave) return undefined
    const busca = { ativa: true }
    const espera = setTimeout(() => {
      previaDaDevolucao(pedidoId, JSON.parse(chave))
        .then((dados) => busca.ativa && setPrevia({ chave, dados, erro: '' }))
        .catch((e) => busca.ativa && !ehSessaoVencida(e) && setPrevia({ chave, dados: null, erro: e.message }))
    }, ESPERA_DA_PREVIA)
    return () => {
      busca.ativa = false
      clearTimeout(espera)
    }
  }, [pedidoId, chave])
  if (!chave) return null
  return previa.chave === chave ? previa : { chave, dados: null, erro: '', calculando: true }
}

export default usePrevia
