import Botao from '../ui/Botao'
import Folha from '../ui/Folha'
import { ListaRegras } from './CaixaRegras'

// Folha "Regras do aluguel" sobre a tela, aberta pelo link do aceite na revisão do pedido: as frases simples
// (combustível, km, franquia e atraso) e o texto que a locadora escreveu. Abre ao montar; aoFechar fecha (Esc também).
function RegrasAluguel({ regras, texto, aoFechar }) {
  return (
    <Folha titulo="Regras do aluguel" aoFechar={aoFechar} botaoFechar>
      <div className="ac-folha-texto">
        <ListaRegras regras={regras} className="ac-folha-regras" />
        {texto}
      </div>
      <Botao variante="secundario" bloco onClick={aoFechar}>
        Fechar
      </Botao>
    </Folha>
  )
}

export default RegrasAluguel
