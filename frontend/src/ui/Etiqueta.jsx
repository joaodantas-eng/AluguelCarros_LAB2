import { useState } from 'react'
import { categoriaPorCodigo } from '../utils/categorias'
import { formatarPreco } from '../utils/dinheiro'

function classeDaCategoria(categoria) {
  return 'ac-cat-' + (categoriaPorCodigo(categoria)?.classe || 'todos')
}

function semMovimento() {
  return typeof window !== 'undefined' && window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
}

// Etiqueta de chaveiro: a assinatura do design. Uma categoria (ou "Ver todos") a ser escolhida.
// categoria: 'HATCH' | 'SEDA' | 'SUV'; sem categoria é a etiqueta neutra em tinta ("Ver todos").
// canto: texto do canto ("12 livres"); desde: menor diária, em reais.
// selecionada vai em aria-pressed (sem ela, a etiqueta é só um botão que abre algo, sem aria-pressed).
// Ao tocar, a etiqueta balança (sem balanço com prefers-reduced-motion).
function Etiqueta({ categoria, nome, frase, canto, desde, selecionada, onClick, className = '', ...props }) {
  const [balancando, setBalancando] = useState(false)

  function tocar(evento) {
    if (!semMovimento()) {
      if (balancando) {
        // Reinicia o balanço quando a pessoa toca de novo no meio dele
        setBalancando(false)
        requestAnimationFrame(() => setBalancando(true))
      } else {
        setBalancando(true)
      }
    }
    if (onClick) onClick(evento)
  }

  const classes = [
    'ac-etiqueta',
    classeDaCategoria(categoria),
    selecionada ? 'ac-etiqueta-selecionada' : '',
    balancando ? 'ac-etiqueta-balancando' : '',
    className,
  ]
    .filter(Boolean)
    .join(' ')

  return (
    <button
      type="button"
      className={classes}
      aria-pressed={selecionada}
      onClick={tocar}
      onAnimationEnd={() => setBalancando(false)}
      {...props}
    >
      {canto && <span className="ac-etiqueta-canto">{canto}</span>}
      <strong className="ac-etiqueta-nome">{nome}</strong>
      {frase && <span className="ac-etiqueta-frase">{frase}</span>}
      {desde !== undefined && desde !== null && (
        <span className="ac-etiqueta-desde">
          desde <b>{formatarPreco(desde)}</b>/dia
        </span>
      )}
    </button>
  )
}

// Chaveiro de revisão: a mesma etiqueta em largura total com o resumo do pedido.
// linhas: [[rótulo, valor], ...]; total: texto já formatado; acao: botão do canto ("Alterar").
export function Chaveiro({ categoria, numero, nome, linhas = [], total, acao, className = '' }) {
  return (
    <div className={['ac-etiqueta', 'ac-chaveiro', classeDaCategoria(categoria), className].filter(Boolean).join(' ')}>
      {numero !== undefined && numero !== null && (
        <span className="ac-etiqueta-canto">
          {'Nº ' + String(numero).padStart(2, '0')}
        </span>
      )}
      {acao && <div className="ac-chaveiro-acao">{acao}</div>}
      <strong className="ac-etiqueta-nome">{nome}</strong>
      {linhas.map(([rotulo, valor]) => (
        <div className="ac-chaveiro-linha" key={rotulo}>
          <span>{rotulo}</span>
          <span>{valor}</span>
        </div>
      ))}
      {total && (
        <div className="ac-chaveiro-total">
          <span>Total</span>
          <b>{total}</b>
        </div>
      )}
    </div>
  )
}

export default Etiqueta
