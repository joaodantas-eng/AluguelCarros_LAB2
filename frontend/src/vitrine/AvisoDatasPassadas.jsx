import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'

// Link antigo com datas que já passaram: a tela mostra a sugestão de datas, mas avisa a pessoa
// (em vez de trocar em silêncio) e oferece o seletor.
function AvisoDatasPassadas({ aoEscolher, className = '' }) {
  return (
    <Aviso tom="atencao" icone="alerta" titulo="As datas escolhidas já passaram." className={className} role="status">
      Escolha novas datas.
      <div className="ac-aviso-acao">
        <Botao variante="secundario" onClick={aoEscolher}>
          Escolher datas
        </Botao>
      </div>
    </Aviso>
  )
}

export default AvisoDatasPassadas
