import { useEffect, useState } from 'react'

// O valor só muda depois que a pessoa para de digitar por "atraso" ms (300 por padrão).
// As buscas da equipe usam para não chamar o servidor a cada letra.
// Devolve [valorAtrasado, definirJa]: definirJa(v) pula a espera (Enter na busca, ou o endereço que mudou de fora).
function useValorAtrasado(valor, atraso = 300) {
  const [atrasado, setAtrasado] = useState(valor)

  useEffect(() => {
    if (atrasado === valor) return undefined
    const relogio = setTimeout(() => setAtrasado(valor), atraso)
    return () => clearTimeout(relogio)
  }, [valor, atrasado, atraso])

  return [atrasado, setAtrasado]
}

export default useValorAtrasado
