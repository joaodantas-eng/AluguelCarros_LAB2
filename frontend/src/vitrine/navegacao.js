import { useCallback, useEffect, useLayoutEffect, useRef } from 'react'
import { useLocation, useNavigate, useNavigationType } from 'react-router-dom'
import { deveIrAoTopo, podeRestaurar, podeVoltarNoHistorico } from '../utils/rolagem'

// Rolagem e "Voltar" da vitrine. O roteador não restaura a rolagem sozinho (sem o ScrollRestoration), e as telas da vitrine
// carregam os dados depois de abrir (a página ainda está curta quando o navegador tentaria restaurar).

const posicoes = new Map() // chave da entrada do histórico -> posição da rolagem
const entradas = new Map() // índice da entrada do histórico -> endereço (caminho + parâmetros)

// Desiste de restaurar depois deste tempo (a página nunca ficou alta o bastante)
const LIMITE_PARA_RESTAURAR_MS = 2000

function indiceAtual() {
  const estado = window.history.state
  return estado && typeof estado.idx === 'number' ? estado.idx : null
}

// Rola até a posição guardada assim que a tela terminou de carregar e tem altura para ela.
// Para se a pessoa mexer na tela antes. Devolve a função que cancela.
function restaurar(alvo) {
  const inicio = performance.now()
  let quadro = 0
  let parou = false
  const eventos = ['wheel', 'touchstart', 'keydown', 'pointerdown']
  function parar() {
    parou = true
    cancelAnimationFrame(quadro)
    eventos.forEach((nome) => window.removeEventListener(nome, parar))
  }
  function tentar() {
    if (parou) return
    const carregando = document.querySelector('main[aria-busy="true"], main [aria-busy="true"]')
    const alta = podeRestaurar(alvo, document.documentElement.scrollHeight, window.innerHeight)
    if ((alta && !carregando) || performance.now() - inicio > LIMITE_PARA_RESTAURAR_MS) {
      window.scrollTo(0, alvo)
      parar()
      return
    }
    quadro = requestAnimationFrame(tentar)
  }
  eventos.forEach((nome) => window.addEventListener(nome, parar, { passive: true }))
  tentar()
  return parar
}

// Usado uma vez, no LayoutVitrine: abrir outra tela começa no topo; voltar (POP) devolve a posição
// em que a pessoa estava. Também anota os endereços do histórico para o useVoltar.
export function useRolagemDaVitrine() {
  const { key, pathname, search } = useLocation()
  const tipo = useNavigationType()
  const chaveAtual = useRef(key)
  const caminhoAnterior = useRef(pathname)

  // A vitrine cuida da rolagem; o navegador não tenta restaurar por conta própria
  useEffect(() => {
    const historico = window.history
    if (!('scrollRestoration' in historico)) return undefined
    const antes = historico.scrollRestoration
    historico.scrollRestoration = 'manual'
    return () => {
      historico.scrollRestoration = antes
    }
  }, [])

  // Guarda a posição de cada entrada enquanto a pessoa rola (no máximo uma vez por quadro)
  useEffect(() => {
    let quadro = 0
    function aoRolar() {
      if (quadro) return
      quadro = requestAnimationFrame(() => {
        quadro = 0
        posicoes.set(chaveAtual.current, window.scrollY)
      })
    }
    window.addEventListener('scroll', aoRolar, { passive: true })
    return () => {
      cancelAnimationFrame(quadro)
      window.removeEventListener('scroll', aoRolar)
    }
  }, [])

  useLayoutEffect(() => {
    const anterior = caminhoAnterior.current
    chaveAtual.current = key
    caminhoAnterior.current = pathname

    const indice = indiceAtual()
    if (indice !== null) {
      // Entradas à frente desta deixaram de existir quando a pessoa abriu uma tela nova
      if (tipo === 'PUSH') [...entradas.keys()].filter((i) => i > indice).forEach((i) => entradas.delete(i))
      entradas.set(indice, pathname + search)
    }

    if (tipo === 'POP') {
      const alvo = posicoes.get(key)
      return alvo === undefined ? undefined : restaurar(alvo)
    }
    if (deveIrAoTopo(tipo, anterior, pathname)) window.scrollTo(0, 0)
    return undefined
    // Só a troca de entrada importa; tipo, caminho e parâmetros mudam junto com a chave
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key])
}

// "Voltar" das barras da vitrine: se a entrada anterior do histórico é a tela de destino com as mesmas
// datas, volta nela (a lista reaparece onde a pessoa parou, com os filtros dela); senão abre o destino.
export function useVoltar() {
  const navigate = useNavigate()
  return useCallback(
    (destino) => {
      const indice = indiceAtual()
      if (indice !== null && indice > 0 && podeVoltarNoHistorico(entradas.get(indice - 1), destino)) {
        navigate(-1)
      } else {
        navigate(destino)
      }
    },
    [navigate],
  )
}
