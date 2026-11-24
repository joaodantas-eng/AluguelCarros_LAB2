import { categoriaPorCodigo } from '../utils/categorias'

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

// Fileira de chips que rola de lado no celular
export function Chips({ rotulo, children, className = '' }) {
  return (
    <div className={('ac-chips ' + className).trim()} role="group" aria-label={rotulo}>
      {children}
    </div>
  )
}

export default Chip
