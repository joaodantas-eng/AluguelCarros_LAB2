import { Link } from 'react-router-dom'
import { sair } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'

// Quem está logado como equipe e abre uma tela do cliente (entrar, cadastro, aluguéis, perfil).
// "Sair e continuar" apaga a sessão e deixa a pessoa na mesma tela, agora sem login.
function AvisoEquipe({ setSessao }) {
  function sairEContinuar() {
    sair()
    setSessao(null)
  }

  return (
    <main className="ac-com-abas">
      <div className="ac-coluna ac-calha" style={{ paddingTop: 48 }}>
        <Aviso tom="atencao" icone="info" titulo="Você está conectado como equipe da locadora">
          Para usar a área do cliente, saia da conta da equipe antes.
          <div className="ac-aviso-acao ac-aviso-acoes">
            <Botao onClick={sairEContinuar}>Sair e continuar</Botao>
            <Botao variante="secundario" como={Link} to="/equipe/pedidos">
              Ir para o painel da equipe
            </Botao>
          </div>
        </Aviso>
      </div>
    </main>
  )
}

export default AvisoEquipe
