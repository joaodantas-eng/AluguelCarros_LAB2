import { useEffect, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { entrarEquipe } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Campo from '../ui/Campo'
import TopoLocadora from '../ui/TopoLocadora'
import { aplicarLinksDoApp, linksDoApp } from '../utils/app'
import { aplicarTema } from '../utils/tema'
import { destinoDaEquipe } from '../utils/volta'

// Antes do login não se sabe de qual locadora é a pessoa: a tela usa a marca AlugaCar no azul padrão
const MARCA = { nome: 'AlugaCar', logoUrl: null }

// Entrada da equipe (/equipe/entrar): dono ou atendente, com e-mail e senha. Depois do login vai para "volta"
// (se for uma tela da equipe, ex.: a que estava aberta quando a sessão venceu) ou para os pedidos.
function LoginEquipe({ setSessao }) {
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState('')
  const [carregando, setCarregando] = useState(false)
  const navigate = useNavigate()
  const [parametros] = useSearchParams()

  // Tira a cor de uma locadora que tenha ficado aplicada (vitrine ou sessão anterior)
  useEffect(() => {
    aplicarTema(null)
  }, [])

  // Instalar como app: o "AlugaCar Equipe", que abre em /equipe
  useEffect(() => aplicarLinksDoApp(linksDoApp(null)), [])

  async function handleSubmit(evento) {
    evento.preventDefault() // impede o formulário de recarregar a página
    setErro('')
    setCarregando(true)

    try {
      const sessao = await entrarEquipe(email, senha)
      setSessao(sessao)
      navigate(destinoDaEquipe(parametros.get('volta')), { replace: true })
    } catch (e) {
      setErro(e.message)
    } finally {
      setCarregando(false)
    }
  }

  return (
    <div className="ac">
      <main className="ac-coluna">
        <TopoLocadora
          locadora={MARCA}
          titulo="Área da equipe"
          lead="Entre com o e-mail e a senha que a locadora cadastrou para você."
        />

        <form className="ac-calha ac-formulario" onSubmit={handleSubmit}>
          {erro && (
            <Aviso tom="atencao" icone="alerta" titulo="Não deu para entrar." role="alert">
              {erro}
            </Aviso>
          )}

          <Campo
            rotulo="E-mail"
            type="email"
            inputMode="email"
            autoComplete="username"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
            autoFocus
          />
          <Campo
            rotulo="Senha"
            type="password"
            autoComplete="current-password"
            value={senha}
            onChange={(e) => setSenha(e.target.value)}
            required
          />

          <Botao type="submit" bloco disabled={carregando}>
            {carregando ? 'Entrando…' : 'Entrar'}
          </Botao>

          <p className="ac-formulario-rodape">É cliente? Entre pelo endereço da vitrine que a locadora enviou.</p>
        </form>
      </main>
    </div>
  )
}

export default LoginEquipe
