import { useEffect, useRef } from 'react'
import Botao from '../ui/Botao'
import Icone from '../ui/Icone'

// Folha com as regras de aluguel da locadora, sobre a tela. Abre ao montar; aoFechar fecha (Esc também).
function RegrasAluguel({ texto, aoFechar }) {
  const dialogo = useRef(null)

  useEffect(() => {
    const elemento = dialogo.current
    if (elemento && !elemento.open) elemento.showModal()
    return () => {
      if (elemento && elemento.open) elemento.close()
    }
  }, [])

  return (
    <dialog
      ref={dialogo}
      className="ac-folha"
      aria-labelledby="titulo-regras"
      onCancel={(evento) => {
        evento.preventDefault()
        aoFechar()
      }}
    >
      <div className="ac-folha-topo">
        <h2 id="titulo-regras">Regras de aluguel</h2>
        <button type="button" className="ac-folha-fechar" aria-label="Fechar" onClick={aoFechar}>
          <Icone nome="fechar" />
        </button>
      </div>
      <div className="ac-folha-texto">{texto}</div>
      <Botao variante="secundario" bloco onClick={aoFechar}>
        Fechar
      </Botao>
    </dialog>
  )
}

export default RegrasAluguel
