import { useEffect, useRef, useState } from 'react'
import { categoriaPorCodigo } from '../utils/categorias'
import { bordasDaRolagem } from '../utils/rolagem'

// Chip de filtro. categoria: 'HATCH' | 'SEDA' | 'SUV' leva a bolinha na cor dela; sem categoria ("Todos", status)
// é neutro (tinta) e sem bolinha, porque a bolinha só faz sentido como cor de categoria.
// Selecionado inverte: fundo na cor, texto e bolinha brancos. O estado vai em aria-pressed.
function Chip({ categoria, selecionado = false, children, className = '', ...props }) {
  const info = categoriaPorCodigo(categoria)
  const classe = 'ac-cat-' + (info?.classe || 'todos') + (info ? '' : ' ac-chip-neutro')
  return (
    <button
      type="button"
      className={['ac-chip', classe, className].filter(Boolean).join(' ')}
      aria-pressed={selecionado}
      {...props}
    >
      {info && <span className="ac-chip-bolinha" aria-hidden="true" />}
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
