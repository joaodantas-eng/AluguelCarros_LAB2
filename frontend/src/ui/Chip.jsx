import { useEffect, useRef, useState } from 'react'
import { categoriaPorCodigo } from '../utils/categorias'
import { bordasDaRolagem } from '../utils/rolagem'

// Chip de filtro com bolinha. categoria: 'HATCH' | 'SEDA' | 'SUV'; sem categoria é neutro (tinta).
// Selecionado inverte: fundo na cor, texto e bolinha brancos. O estado vai em aria-pressed.
function Chip({ categoria, selecionado = false, children, className = '', ...props }) {
  const classe = 'ac-cat-' + (categoriaPorCodigo(categoria)?.classe || 'todos')
  return (
    <button
      type="button"
      className={['ac-chip', classe, className].filter(Boolean).join(' ')}
      aria-pressed={selecionado}
      {...props}
    >
      <span className="ac-chip-bolinha" aria-hidden="true" />
      {children}
    </button>
  )
}

// Fileira de chips que rola de lado no celular. Quando tem mais chips fora da tela, a borda daquele
// lado esmaece (data-mais-antes / data-mais-depois), como dica de que dá para arrastar.
export function Chips({ rotulo, children, className = '' }) {
  const faixa = useRef(null)
  const [bordas, setBordas] = useState({ antes: false, depois: false })

  function medir() {
    const elemento = faixa.current
    if (!elemento) return
    const novas = bordasDaRolagem(elemento.scrollLeft, elemento.scrollWidth, elemento.clientWidth)
    setBordas((atuais) => (atuais.antes === novas.antes && atuais.depois === novas.depois ? atuais : novas))
  }

  useEffect(() => {
    const elemento = faixa.current
    if (!elemento || typeof ResizeObserver === 'undefined') return undefined
    const observador = new ResizeObserver(medir)
    observador.observe(elemento)
    return () => observador.disconnect()
  }, [])

  return (
    <div
      ref={faixa}
      className={('ac-chips ' + className).trim()}
      role="group"
      aria-label={rotulo}
      data-mais-antes={bordas.antes || undefined}
      data-mais-depois={bordas.depois || undefined}
      onScroll={medir}
    >
      {children}
    </div>
  )
}

export default Chip
