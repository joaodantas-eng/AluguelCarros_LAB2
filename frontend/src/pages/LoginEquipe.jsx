import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { entrarEquipe } from '../services/api'
import Mensagem from '../components/Mensagem'

// Entrada da equipe (/equipe/entrar): dono ou atendente, com e-mail e senha.
// Ainda no visual antigo; a Task 9 refaz esta tela.
function LoginEquipe({ setSessao }) {
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState('')
  const [carregando, setCarregando] = useState(false)
  const navigate = useNavigate()

  async function handleSubmit(evento) {
    evento.preventDefault() // impede o formulário de recarregar a página
    setErro('')
    setCarregando(true)

    try {
      const sessao = await entrarEquipe(email, senha)
      setSessao(sessao)
      navigate('/equipe/pedidos')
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
        <p className="texto-suave">Acesso da equipe da locadora.</p>

        <Mensagem tipo="erro">{erro}</Mensagem>

        <form onSubmit={handleSubmit}>
          <label>
            E-mail
            <input
              type="email"
              inputMode="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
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
      </div>
    </div>
  )
}

export default LoginEquipe
