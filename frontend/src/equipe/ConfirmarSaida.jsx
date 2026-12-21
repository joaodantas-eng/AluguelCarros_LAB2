import Confirmar from './Confirmar'

// A pergunta de quem tenta trocar de tela com mudança não salva (saida vem do useAvisoAoSair).
// "Continuar editando" (ou Esc) fica na tela com tudo como estava.
function ConfirmarSaida({ saida, texto }) {
  if (!saida) return null
  return (
    <Confirmar
      titulo="Sair sem salvar as alterações?"
      texto={texto}
      rotulo="Sair sem salvar"
      rotuloOcupado="Saindo…"
      rotuloVoltar="Continuar editando"
      aoConfirmar={saida.sair}
      aoFechar={saida.ficar}
    />
  )
}

export default ConfirmarSaida
