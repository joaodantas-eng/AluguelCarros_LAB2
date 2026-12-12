import { useId, useLayoutEffect, useRef } from 'react'
import Icone from './Icone'

// Volta o foco para quem abriu a folha. Se o botão ainda estiver desabilitado neste instante (a tela termina de
// atualizar logo depois), tenta de novo assim que a atualização acabar.
function devolverFoco(elemento) {
  if (!(elemento instanceof HTMLElement) || !elemento.isConnected) return
  elemento.focus({ preventScroll: true })
  if (document.activeElement !== elemento) {
    queueMicrotask(() => elemento.isConnected && elemento.focus({ preventScroll: true }))
  }
}

// Folha sobre a tela: <dialog> modal que sobe do rodapé no celular e fica no centro no computador.
// aberta: mostra ou esconde (padrão true, para quem só monta a folha quando ela está aberta).
// titulo: o <h2> do topo, que dá nome à folha. aoFechar: Esc ou o "x" do topo.
// fechavel=false ignora o Esc (ex.: enquanto a ação está em andamento). botaoFechar mostra o "x" no topo.
// Ao abrir, guarda quem tinha o foco; ao fechar, devolve o foco a ele (o clique fora não fecha, para não perder
// o que foi digitado).
function Folha({ aberta = true, titulo, aoFechar, fechavel = true, botaoFechar = false, className = '', children }) {
  const dialogo = useRef(null)
  const idTitulo = useId()
  const deveFicarAberta = useRef(aberta)

  useLayoutEffect(() => {
    deveFicarAberta.current = aberta
  })

  useLayoutEffect(() => {
    const elemento = dialogo.current
    if (!aberta || !elemento) return undefined
    const anterior = document.activeElement
    if (!elemento.open) elemento.showModal()
    return () => {
      if (elemento.open) elemento.close()
      devolverFoco(anterior)
    }
  }, [aberta])

  return (
    <dialog
      ref={dialogo}
      className={('ac-folha ' + className).trim()}
      aria-labelledby={idTitulo}
      onCancel={(evento) => {
        evento.preventDefault()
        if (fechavel) aoFechar()
      }}
      // Sem poder fechar, o Esc é ignorado já no teclado (assim o navegador nem tenta fechar)
      onKeyDown={(evento) => {
        if (evento.key === 'Escape' && !fechavel) evento.preventDefault()
      }}
      // Dois Esc seguidos podem fazer o navegador fechar o <dialog> mesmo com o cancel recusado: se a folha ainda
      // deve estar aberta (ex.: ação em andamento), abre de novo, sem mexer no foco de quem abriu
      onClose={() => {
        const elemento = dialogo.current
        if (deveFicarAberta.current && elemento && elemento.isConnected && !elemento.open) elemento.showModal()
      }}
    >
      <div className="ac-folha-topo">
        <h2 id={idTitulo}>{titulo}</h2>
        {botaoFechar && (
          <button type="button" className="ac-folha-fechar" aria-label="Fechar" onClick={aoFechar}>
            <Icone nome="fechar" />
          </button>
        )}
      </div>
      {children}
    </dialog>
  )
}

export default Folha
