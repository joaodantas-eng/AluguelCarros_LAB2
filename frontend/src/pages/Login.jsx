import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { entrarCliente, entrarEquipe } from '../services/api'
import Mensagem from '../components/Mensagem'

// Tela de entrada. Serve para os dois tipos de acesso:
//  - equipe = false: cliente de uma locadora (/l/:slug/entrar), entra com CPF
//  - equipe = true: dono ou atendente (/equipe/entrar), entra com e-mail
function Login({ equipe, setSessao }) {
  const { slug } = useParams()
  const [identificacao, setIdentificacao] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState('')
  const [carregando, setCarregando] = useState(false)
  const navigate = useNavigate()

  async function handleSubmit(evento) {
    evento.preventDefault() // impede o formulário de recarregar a página
    setErro('')
    setCarregando(true)

    try {
      const sessao = equipe ? await entrarEquipe(identificacao, senha) : await entrarCliente(slug, identificacao, senha)
      setSessao(sessao)
      navigate(equipe ? '/equipe/pedidos' : '/l/' + sessao.slug + '/pedidos')
    } catch (e) {
      setErro(e.message)
    } finally {
      setCarregando(false)
    }
  }

  return (
    <div className="pagina-centro">
      <div className="cartao caixa-login">
        <h1 className="logo-grande">
          Aluga<span>Car</span>
        </h1>
        <p className="texto-suave">
          {equipe ? 'Acesso da equipe da locadora.' : 'Entre com seu CPF e sua senha para continuar.'}
        </p>

        <Mensagem tipo="erro">{erro}</Mensagem>

        <form onSubmit={handleSubmit}>
          <label>
            {equipe ? 'E-mail' : 'CPF'}
            <input
              type={equipe ? 'email' : 'text'}
              inputMode={equipe ? 'email' : 'numeric'}
              placeholder={equipe ? '' : '000.000.000-00'}
              value={identificacao}
              onChange={(e) => setIdentificacao(e.target.value)}
              required
              autoFocus
            />
          </label>

          <label>
            Senha
            <input type="password" value={senha} onChange={(e) => setSenha(e.target.value)} required />
          </label>

          <button type="submit" className="botao" disabled={carregando}>
            {carregando ? 'Entrando...' : 'Entrar'}
          </button>
        </form>

        {!equipe && (
          <p className="texto-suave centro">
            Ainda não tem conta?{' '}
            <Link to={'/l/' + slug + '/cadastro'} className="link-animado">
              Cadastre-se
            </Link>
          </p>
        )}
      </div>
    </div>
  )
}

export default Login
