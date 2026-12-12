import Aviso from '../../ui/Aviso'
import Botao from '../../ui/Botao'
import useFocoAoAbrir from './useFocoAoAbrir'

// Confirmação no próprio cartão (pagamento e cancelamento), no lugar do confirm() do navegador
function ConfirmarNoCartao({ titulo, texto, botao, perigo, ocupado, aoConfirmar, aoVoltar }) {
  const caixa = useFocoAoAbrir()
  return (
    <div className="ac-equipe-caixa" ref={caixa}>
      <Aviso tom="atencao" icone="alerta" titulo={titulo}>
        {texto}
        <div className="ac-aviso-acao ac-aviso-acoes">
          <Botao variante={perigo ? 'perigo' : 'primario'} className="ac-botao-compacto" disabled={ocupado} onClick={aoConfirmar}>
            {botao}
          </Botao>
          <Botao variante="secundario" className="ac-botao-compacto" disabled={ocupado} onClick={aoVoltar}>
            Voltar
          </Botao>
        </div>
      </Aviso>
    </div>
  )
}

export default ConfirmarNoCartao
