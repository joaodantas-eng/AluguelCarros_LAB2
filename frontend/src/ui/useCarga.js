import { useCallback, useEffect, useLayoutEffect, useRef, useState } from 'react'
import { ehSessaoVencida } from '../utils/sessao'
import { mesmaChave } from '../utils/carga'

// Carrega os dados de uma tela e busca de novo quando deps muda.
// carregar(): devolve a promessa da busca. deps: como as de useEffect (o que muda a busca).
// opcoes.aoCarregar(dados) e opcoes.aoFalhar(erro): chamados quando a busca atual chega ou falha (para a tela
// limpar ou mostrar o aviso que ela já tem).
// Devolve { dados, erro, carregando, recarregar, mudarDados }:
// - resposta atrasada de uma busca antiga é descartada; sessão vencida não vira erro (a pessoa já vai para a entrada);
// - enquanto a busca nova não chega, carregando é true, dados são os da busca anterior e erro é null;
// - se a busca falha, dados vira null e erro é a mensagem;
// - recarregar() busca de novo (e carregando volta a ser true); mudarDados(f) ajusta os dados na tela.
function useCarga(carregar, deps, opcoes = {}) {
  const [versao, setVersao] = useState(0)
  const [estado, setEstado] = useState({ chave: null, dados: null, erro: null })
  const funcoes = useRef({ carregar, ...opcoes })
  const chave = [...deps, versao]

  useLayoutEffect(() => {
    funcoes.current = { carregar, ...opcoes }
  })

  useEffect(() => {
    const busca = { ativa: true }
    Promise.resolve(funcoes.current.carregar())
      .then((dados) => {
        if (!busca.ativa) return
        setEstado({ chave, dados, erro: null })
        if (funcoes.current.aoCarregar) funcoes.current.aoCarregar(dados)
      })
      .catch((e) => {
        if (!busca.ativa || ehSessaoVencida(e)) return
        setEstado({ chave, dados: null, erro: e.message })
        if (funcoes.current.aoFalhar) funcoes.current.aoFalhar(e)
      })
    return () => {
      busca.ativa = false
    }
    // A chave é feita das deps e da versão: a busca roda de novo quando uma delas muda
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, chave)

  const recarregar = useCallback(() => setVersao((v) => v + 1), [])
  const mudarDados = useCallback((mudar) => {
    setEstado((atual) => ({ ...atual, dados: typeof mudar === 'function' ? mudar(atual.dados) : mudar }))
  }, [])

  const atual = mesmaChave(estado.chave, chave)
  return { dados: estado.dados, erro: atual ? estado.erro : null, carregando: !atual, recarregar, mudarDados }
}

export default useCarga
