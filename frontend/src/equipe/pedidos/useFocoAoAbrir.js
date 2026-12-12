import { useEffect, useRef } from 'react'

// Caixa aberta no cartão: ao aparecer (e quando chave muda, ex.: a caixa troca de etapa), leva o foco ao primeiro
// campo. Sem campo (só a confirmação), vai para o último botão, o "Voltar", que é o mais seguro.
// Devolve a ref para pôr no elemento de fora da caixa.
function useFocoAoAbrir(chave) {
  const caixa = useRef(null)
  useEffect(() => {
    const elemento = caixa.current
    if (!elemento) return
    const campo = elemento.querySelector('input, textarea, select')
    const botoes = elemento.querySelectorAll('button')
    const alvo = campo || botoes[botoes.length - 1]
    if (alvo) alvo.focus()
  }, [chave])
  return caixa
}

export default useFocoAoAbrir
