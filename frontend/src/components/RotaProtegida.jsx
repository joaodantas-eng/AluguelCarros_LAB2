import { Navigate } from 'react-router-dom'
import { enderecoDeEntrada, ehEquipe } from '../services/api'

// Só deixa ver a página se a pessoa estiver logada com o tipo certo.
// tipo: "cliente" ou "equipe". "entrada" é a tela de login para onde mandar quem não entrou.
function RotaProtegida({ sessao, tipo, entrada, children }) {
  if (!sessao) {
    return <Navigate to={entrada} replace />
  }

  const tipoDaSessao = ehEquipe(sessao) ? 'equipe' : 'cliente'
  if (tipoDaSessao !== tipo) {
    return <Navigate to={enderecoDeEntrada(sessao)} replace />
  }

  return children
}

export default RotaProtegida
