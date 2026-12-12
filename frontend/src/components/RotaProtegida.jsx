import { Navigate, useLocation } from 'react-router-dom'
import { enderecoDeEntrada, ehEquipe } from '../services/api'
import AvisoEquipe from '../vitrine/AvisoEquipe'

// Só deixa ver a página se a pessoa estiver logada com o tipo certo.
// tipo: "cliente" ou "equipe". "entrada" é a tela de login para onde mandar quem não entrou.
// A entrada leva "?volta=" com a página pedida, para voltar a ela depois do login (o login confere se o caminho serve).
// Quem está como equipe numa tela do cliente vê o aviso "Sair e continuar".
function RotaProtegida({ sessao, setSessao, tipo, entrada, children }) {
  const { pathname, search } = useLocation()

  if (!sessao) {
    const destino = entrada + '?volta=' + encodeURIComponent(pathname + search)
    return <Navigate to={destino} replace />
  }

  const tipoDaSessao = ehEquipe(sessao) ? 'equipe' : 'cliente'
  if (tipoDaSessao !== tipo) {
    if (tipo === 'cliente') return <AvisoEquipe setSessao={setSessao} />
    return <Navigate to={enderecoDeEntrada(sessao, pathname + search)} replace />
  }

  return children
}

export default RotaProtegida
