import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Icone from '../ui/Icone'
import { mensagemDeAcesso } from '../utils/plataforma'
import { linkWhatsApp } from '../utils/whatsapp'

// A senha provisória do dono, que só aparece agora, com o botão que manda o acesso pelo WhatsApp da locadora
function AcessoDoDono({ locadora, senha }) {
  return (
    <Aviso
      icone="cadeado"
      className="ac-cliente-senha"
      role="status"
      titulo={
        <>
          Senha provisória do dono: <span className="ac-senha-provisoria">{senha}</span>
        </>
      }
    >
      <p>A senha aparece só agora. {locadora.donoNome} entra com ela e o e-mail {locadora.donoEmail}, e troca em Minha conta.</p>
      <Botao
        como="a"
        variante="secundario"
        className="ac-botao-compacto ac-cliente-senha-botao"
        href={linkWhatsApp(locadora.whatsapp, mensagemDeAcesso(locadora, senha, window.location.origin))}
        target="_blank"
        rel="noopener noreferrer"
      >
        <Icone nome="whatsapp" tamanho={18} />
        Mandar pelo WhatsApp
      </Botao>
    </Aviso>
  )
}

export default AcessoDoDono
