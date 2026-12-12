import Botao from '../ui/Botao'
import Folha from '../ui/Folha'

// Folha com as regras de aluguel da locadora, sobre a tela. Abre ao montar; aoFechar fecha (Esc também).
function RegrasAluguel({ texto, aoFechar }) {
  return (
    <Folha titulo="Regras de aluguel" aoFechar={aoFechar} botaoFechar>
      <div className="ac-folha-texto">{texto}</div>
      <Botao variante="secundario" bloco onClick={aoFechar}>
        Fechar
      </Botao>
    </Folha>
  )
}

export default RegrasAluguel
