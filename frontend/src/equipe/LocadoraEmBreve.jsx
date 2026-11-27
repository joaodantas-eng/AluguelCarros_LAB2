import { Navigate, useOutletContext } from 'react-router-dom'

// Rota provisória de /equipe/locadora até a Task 10: só o dono entra; o atendente vai para os pedidos.
function LocadoraEmBreve() {
  const { sessao } = useOutletContext()
  if (sessao.perfil !== 'DONO') return <Navigate to="/equipe/pedidos" replace />

  return (
    <main className="ac-equipe-pagina">
      <header className="ac-equipe-cabecalho">
        <h1 className="ac-titulo">Locadora</h1>
      </header>
      <div className="ac-vazio">Em breve: aqui você vai mudar a cor, o logo e as regras da locadora.</div>
    </main>
  )
}

export default LocadoraEmBreve
