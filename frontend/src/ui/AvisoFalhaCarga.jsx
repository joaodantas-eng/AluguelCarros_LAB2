import Aviso from './Aviso'
import Botao from './Botao'

// Aviso padrão de uma lista que não carregou: "Não foi possível carregar {o quê}." e "Tentar de novo".
function AvisoFalhaCarga({ oque, aoTentarDeNovo }) {
  return (
    <Aviso tom="atencao" icone="alerta" titulo={'Não foi possível carregar ' + oque + '.'} role="alert">
      <Botao variante="secundario" className="ac-botao-compacto" onClick={aoTentarDeNovo}>
        Tentar de novo
      </Botao>
    </Aviso>
  )
}

export default AvisoFalhaCarga
