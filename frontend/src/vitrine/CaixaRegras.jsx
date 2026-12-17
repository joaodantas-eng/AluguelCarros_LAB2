import { useId } from 'react'
import Icone from '../ui/Icone'
import { itensDasRegras } from '../utils/regras'

// As frases simples das regras (combustível, km, franquia e atraso), uma por linha com ícone
export function ListaRegras({ regras, className = '' }) {
  const itens = itensDasRegras(regras)
  if (itens.length === 0) return null
  return (
    <ul className={('ac-itens ' + className).trim()}>
      {itens.map((item) => (
        <li key={item.texto}>
          <Icone nome={item.icone} tamanho={18} />
          {item.texto}
        </li>
      ))}
    </ul>
  )
}

// Caixa "Regras do aluguel" da página do carro: o título e a lista
function CaixaRegras({ regras, classeTitulo = 'ac-bloco', className = '' }) {
  const idTitulo = useId()
  if (itensDasRegras(regras).length === 0) return null
  return (
    <section aria-labelledby={idTitulo}>
      <h2 className={classeTitulo} id={idTitulo}>
        Regras do aluguel
      </h2>
      <ListaRegras regras={regras} className={className} />
    </section>
  )
}

export default CaixaRegras
