import Botao from './Botao'
import Folha from './Folha'

// A foto em tamanho grande, numa folha sobre a tela (Esc ou "Fechar" fecham). url é o endereço já carregado.
function FotoAmpliada({ url, rotulo, aoFechar }) {
  return (
    <Folha titulo={rotulo} aoFechar={aoFechar} botaoFechar className="ac-foto-ampliada">
      <img src={url} alt={rotulo} />
      <Botao variante="secundario" bloco onClick={aoFechar}>
        Fechar
      </Botao>
    </Folha>
  )
}

export default FotoAmpliada
