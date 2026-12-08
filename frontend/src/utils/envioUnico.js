// Trava síncrona contra clique duplo: enquanto uma ação está rodando, as chamadas seguintes são ignoradas
// (devolvem undefined). Diferente do botão desabilitado, vale já no mesmo instante do primeiro clique,
// antes de a tela redesenhar. No componente: const trava = useRef(criarTrava()).current
export function criarTrava() {
  let ocupada = false
  return async function executar(acao) {
    if (ocupada) return undefined
    ocupada = true
    try {
      return await acao()
    } finally {
      ocupada = false
    }
  }
}
