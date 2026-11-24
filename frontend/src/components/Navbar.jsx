import { NavLink, Link, useNavigate } from 'react-router-dom'
import { sair, ehEquipe } from '../services/api'
import Icone from './Icone'

// Links do menu: [endereço, texto, ícone]
function linksDa(sessao) {
  if (ehEquipe(sessao)) {
    return [
      ['/equipe/pedidos', 'Pedidos', 'pedido'],
      ['/equipe/frota', 'Frota', 'carro'],
      ['/equipe/clientes', 'Clientes', 'usuarios'],
    ]
  }
  const base = '/l/' + sessao.slug
  return [
    [base + '/pedidos', 'Meus pedidos', 'pedido'],
    [base + '/perfil', 'Meu perfil', 'usuario'],
  ]
}

const TIPOS = { CLIENTE: 'Cliente', DONO: 'Dono da locadora', ATENDENTE: 'Atendente' }

// Botão do menu igual ao do portfólio: no hover aparece um círculo com a seta
function BotaoPagina({ para, texto, icone }) {
  return (
    <NavLink to={para} className="botao-pagina">
      <span className="inner">
        <Icone nome={icone} />
        {texto}
      </span>
      <span className="circle" aria-hidden="true">
        <Icone nome="seta" tamanho={18} />
      </span>
    </NavLink>
  )
}

// Barra do topo: os links mudam conforme quem entrou (cliente ou equipe)
function Navbar({ sessao, setSessao }) {
  const navigate = useNavigate()

  function handleSair() {
    const destino = ehEquipe(sessao) ? '/equipe/entrar' : '/l/' + sessao.slug + '/entrar'
    sair()
    setSessao(null)
    navigate(destino)
  }

  return (
    <header className="menu">
      <div className="container menu-interno">
        <Link to="/" className="logo">
          Aluga<span>Car</span>
        </Link>

        <nav className="menu-links">
          {linksDa(sessao).map(([para, texto, icone]) => (
            <BotaoPagina key={para} para={para} texto={texto} icone={icone} />
          ))}
        </nav>

        <div className="menu-usuario">
          <span>
            <strong>{sessao.nome}</strong>
            <small>{TIPOS[sessao.perfil] || sessao.perfil}</small>
          </span>
          <button className="botao-sair" onClick={handleSair}>
            Sair
          </button>
        </div>
      </div>
    </header>
  )
}

export default Navbar
