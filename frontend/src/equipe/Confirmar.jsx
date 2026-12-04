import { useEffect, useRef } from 'react'
import Botao from '../ui/Botao'

// Confirmação numa folha sobre a tela (Esc ou "Voltar" fecham). texto é a explicação, opcional.
// perigo (padrão) pinta o botão de vermelho; false para ações que não destroem nada.
function Confirmar({ titulo, texto, rotulo, rotuloOcupado, ocupado = false, perigo = true, aoConfirmar, aoFechar }) {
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
      aria-labelledby="titulo-confirmar"
      onCancel={(evento) => {
        evento.preventDefault()
        if (!ocupado) aoFechar()
      }}
    >
      <div className="ac-folha-topo">
        <h2 id="titulo-confirmar">{titulo}</h2>
      </div>
      {texto && <p className="ac-suave ac-texto-sm ac-folha-texto">{texto}</p>}
      <div className="ac-equipe-acoes">
        <Botao variante={perigo ? 'perigo' : 'primario'} disabled={ocupado} onClick={aoConfirmar}>
          {ocupado ? rotuloOcupado : rotulo}
        </Botao>
        <Botao variante="secundario" disabled={ocupado} onClick={aoFechar}>
          Voltar
        </Botao>
      </div>
    </dialog>
  )
}

export default Confirmar
