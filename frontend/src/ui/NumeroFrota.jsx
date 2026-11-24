import { categoriaPorCodigo } from '../utils/categorias'

// Número da frota como uma etiqueta em miniatura: "Nº 07", ou "Nº 07 · SUV" fora de contexto.
function NumeroFrota({ numero, categoria, comCategoria = false, className = '' }) {
  const info = categoriaPorCodigo(categoria)
  const texto = 'Nº ' + String(numero).padStart(2, '0') + (comCategoria && info ? ' · ' + info.nome : '')
  return (
    <span className={['ac-numero-frota', 'ac-cat-' + (info?.classe || 'todos'), className].filter(Boolean).join(' ')}>
      {texto}
    </span>
  )
}

export default NumeroFrota
