import { useEffect } from 'react'

// Enquanto houver mudança não salva, fechar a aba, recarregar ou sair do site pergunta antes (o navegador
// mostra a pergunta dele). Sem mudança, nada é registrado. Os botões de voltar da própria tela já perguntam.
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
}

export default useAvisoAoSair
