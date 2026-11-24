import { lazy, Suspense, useState } from 'react'
import { Routes, Route, Navigate, useLocation, useParams } from 'react-router-dom'
import { sessaoSalva, ehEquipe } from './services/api'
import Navbar from './components/Navbar'
import Rodape from './components/Rodape'
import RotaProtegida from './components/RotaProtegida'
import Login from './pages/Login'
import Cadastro from './pages/Cadastro'
import Perfil from './pages/Perfil'
import MeusPedidos from './pages/MeusPedidos'
import PedidosAgente from './pages/PedidosAgente'
import Clientes from './pages/Clientes'
import Frota from './pages/Frota'
import LayoutVitrine from './vitrine/LayoutVitrine'
import Inicio from './vitrine/Inicio'
import Categoria from './vitrine/Categoria'
import Ajuda from './vitrine/Ajuda'
import PaginaCarro from './vitrine/PaginaCarro'
import RevisarPedido from './vitrine/RevisarPedido'
import PedidoEnviado from './vitrine/PedidoEnviado'

// Página de revisão visual dos componentes: só existe em desenvolvimento (fica fora do build)
const PaginaComponentes = import.meta.env.DEV ? lazy(() => import('./dev/PaginaComponentes')) : null

// Telas da vitrine nova: têm topo e abas próprios, sem o menu e o rodapé antigos
const VITRINE_NOVA = /^\/l\/[^/]+(\/(carros|ajuda)|\/(carros|pedir|pedido)\/[^/]+)?\/?$/

// "Meus aluguéis" só ganha tela nova na Task 8; até lá leva para a tela antiga de pedidos
function RedirecionarAlugueis() {
  const { slug } = useParams()
  return <Navigate to={'/l/' + slug + '/pedidos'} replace />
}

// Rota protegida do cliente: pega o slug da própria URL e exige que a sessão seja dessa locadora
function PaginaDoCliente({ sessao, children }) {
  const { slug } = useParams()
  const entrada = '/l/' + slug + '/entrar'
  if (sessao && sessao.perfil === 'CLIENTE' && sessao.slug !== slug) {
    return <Navigate to={'/l/' + sessao.slug + '/pedidos'} replace />
  }
  return (
    <RotaProtegida sessao={sessao} tipo="cliente" entrada={entrada}>
      {children}
    </RotaProtegida>
  )
}

function App() {
  // Começa com a sessão que ficou salva no navegador (se já tinha feito login)
  const [sessao, setSessao] = useState(sessaoSalva())
  const { pathname } = useLocation()
  const comMenu = sessao && !VITRINE_NOVA.test(pathname)

  // Para onde "/" leva: só existe atalho em desenvolvimento
  function inicio() {
    if (sessao) return ehEquipe(sessao) ? '/equipe/pedidos' : '/l/' + sessao.slug + '/pedidos'
    return import.meta.env.DEV ? '/l/estrela/entrar' : null
  }

  const destinoInicial = inicio()

  return (
    <>
      {/* Menu e rodapé só aparecem depois do login */}
      {comMenu && <Navbar sessao={sessao} setSessao={setSessao} />}

      <Routes>
        <Route
          path="/"
          element={
            destinoInicial ? (
              <Navigate to={destinoInicial} replace />
            ) : (
              <main className="pagina container">
                <p className="texto-suave">Abra o endereço que a sua locadora enviou para alugar um carro.</p>
              </main>
            )
          }
        />

        {/* Vitrine pública (sem login) */}
        <Route path="/l/:slug" element={<LayoutVitrine />}>
          <Route index element={<Inicio />} />
          <Route path="carros" element={<Categoria />} />
          <Route path="ajuda" element={<Ajuda />} />
          <Route path="carros/:id" element={<PaginaCarro />} />
          <Route path="pedir/:id" element={<RevisarPedido sessao={sessao} setSessao={setSessao} />} />
          <Route path="pedido/:pedidoId" element={<PedidoEnviado sessao={sessao} />} />
        </Route>
        <Route path="/l/:slug/alugueis" element={<RedirecionarAlugueis />} />

        {/* Entrada e cadastro */}
        <Route path="/l/:slug/entrar" element={<Login equipe={false} setSessao={setSessao} />} />
        <Route path="/l/:slug/cadastro" element={<Cadastro setSessao={setSessao} />} />
        <Route path="/equipe/entrar" element={<Login equipe={true} setSessao={setSessao} />} />

        {/* Páginas do CLIENTE */}
        <Route
          path="/l/:slug/pedidos"
          element={
            <PaginaDoCliente sessao={sessao}>
              <MeusPedidos sessao={sessao} />
            </PaginaDoCliente>
          }
        />
        <Route
          path="/l/:slug/perfil"
          element={
            <PaginaDoCliente sessao={sessao}>
              <Perfil sessao={sessao} setSessao={setSessao} />
            </PaginaDoCliente>
          }
        />

        {/* Páginas da EQUIPE (dono e atendente) */}
        <Route
          path="/equipe/pedidos"
          element={
            <RotaProtegida sessao={sessao} tipo="equipe" entrada="/equipe/entrar">
              <PedidosAgente />
            </RotaProtegida>
          }
        />
        <Route
          path="/equipe/frota"
          element={
            <RotaProtegida sessao={sessao} tipo="equipe" entrada="/equipe/entrar">
              <Frota sessao={sessao} />
            </RotaProtegida>
          }
        />
        <Route
          path="/equipe/clientes"
          element={
            <RotaProtegida sessao={sessao} tipo="equipe" entrada="/equipe/entrar">
              <Clientes />
            </RotaProtegida>
          }
        />

        {PaginaComponentes && (
          <Route
            path="/dev/componentes"
            element={
              <Suspense fallback={null}>
                <PaginaComponentes />
              </Suspense>
            }
          />
        )}

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>

      {comMenu && <Rodape />}
    </>
  )
}

export default App
