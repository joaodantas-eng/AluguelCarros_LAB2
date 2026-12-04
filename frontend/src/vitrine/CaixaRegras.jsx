import { useId } from 'react'
import Icone from '../ui/Icone'
import { itensDasRegras } from '../utils/regras'

// Caixa "Regras do aluguel" com as frases simples (combustível, km, franquia e atraso).
// classeTitulo segue a tela: "ac-bloco" na página do carro, "ac-secao" na revisão.
function CaixaRegras({ regras, classeTitulo = 'ac-bloco', className = '' }) {
  const idTitulo = useId()
  const itens = itensDasRegras(regras)
  if (itens.length === 0) return null
  return (
    <section aria-labelledby={idTitulo}>
      <h2 className={classeTitulo} id={idTitulo}>
        Regras do aluguel
      </h2>
      <ul className={('ac-itens ' + className).trim()}>
        {itens.map((item) => (
          <li key={item.texto}>
            <Icone nome={item.icone} tamanho={18} />
            {item.texto}
          </li>
        ))}
      </ul>
    </section>
  )
}

export default CaixaRegras
