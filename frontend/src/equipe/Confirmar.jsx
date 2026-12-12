import Botao from '../ui/Botao'
import Folha from '../ui/Folha'

// Confirmação numa folha sobre a tela (Esc ou "Voltar" fecham). texto é a explicação, opcional.
// perigo (padrão) pinta o botão de vermelho; false para ações que não destroem nada.
function Confirmar({ titulo, texto, rotulo, rotuloOcupado, ocupado = false, perigo = true, aoConfirmar, aoFechar }) {
  return (
    <Folha titulo={titulo} aoFechar={aoFechar} fechavel={!ocupado}>
      {texto && <p className="ac-suave ac-texto-sm ac-folha-texto">{texto}</p>}
      <div className="ac-equipe-acoes">
        <Botao variante={perigo ? 'perigo' : 'primario'} disabled={ocupado} onClick={aoConfirmar}>
          {ocupado ? rotuloOcupado : rotulo}
        </Botao>
        <Botao variante="secundario" disabled={ocupado} onClick={aoFechar}>
          Voltar
        </Botao>
      </div>
    </Folha>
  )
}

export default Confirmar
