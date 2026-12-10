import { useEffect, useRef } from 'react'
import Botao from './Botao'
import Icone from './Icone'

// A foto em tamanho grande, numa folha sobre a tela (Esc ou "Fechar" fecham). url é o endereço já carregado.
function FotoAmpliada({ url, rotulo, aoFechar }) {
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
      className="ac-folha ac-foto-ampliada"
      aria-labelledby="titulo-foto-ampliada"
      onCancel={(evento) => {
        evento.preventDefault()
        aoFechar()
      }}
    >
      <div className="ac-folha-topo">
        <h2 id="titulo-foto-ampliada">{rotulo}</h2>
        <button type="button" className="ac-folha-fechar" aria-label="Fechar" onClick={aoFechar}>
          <Icone nome="fechar" />
        </button>
      </div>
      <img src={url} alt={rotulo} />
      <Botao variante="secundario" bloco onClick={aoFechar}>
        Fechar
      </Botao>
    </dialog>
  )
}

export default FotoAmpliada
