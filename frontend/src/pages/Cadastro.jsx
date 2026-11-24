import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { cadastrarCliente } from '../services/api'
import FormCliente from '../components/FormCliente'
import Mensagem from '../components/Mensagem'

// Cadastro do cliente numa locadora: só nome, CPF, celular e senha. Já entra logado.
function Cadastro({ setSessao }) {
  const { slug } = useParams()
  const [erro, setErro] = useState('')
  const navigate = useNavigate()

  async function salvar(dados) {
    setErro('')
    try {
      const sessao = await cadastrarCliente(slug, dados)
      setSessao(sessao)
      navigate('/l/' + sessao.slug + '/pedidos')
    } catch (e) {
      setErro(e.message)
      window.scrollTo(0, 0)
    }
  }

  return (
    <div className="pagina-centro">
      <div className="cartao caixa-cadastro">
        <h1>Criar conta de cliente</h1>
        <p className="texto-suave">
          Já tem conta?{' '}
          <Link to={'/l/' + slug + '/entrar'} className="link-animado">
            Entrar
          </Link>
        </p>

        <Mensagem tipo="erro">{erro}</Mensagem>

        <FormCliente modoEdicao={false} textoBotao="Cadastrar" onSalvar={salvar} />
      </div>
    </div>
  )
}

export default Cadastro
