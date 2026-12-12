import { lazy, Suspense, useEffect, useState } from 'react'
import { Routes, Route, Navigate, useLocation, useParams } from 'react-router-dom'
import { CHAVE_SESSAO, sessaoSalva, ehEquipe } from './services/api'
import RotaProtegida from './components/RotaProtegida'
import Login from './pages/Login'
import LoginEquipe from './pages/LoginEquipe'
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
import AssinarContrato from './vitrine/AssinarContrato'
import Comprovante from './vitrine/Comprovante'
import LayoutEquipe from './equipe/LayoutEquipe'
import ConfiguracaoLocadora from './equipe/ConfiguracaoLocadora'
import Contratos from './equipe/Contratos'
import Equipe from './equipe/Equipe'
import MinhaConta from './equipe/MinhaConta'
import Relatorio from './equipe/Relatorio'
import Agenda from './equipe/Agenda'
import Vistoria from './equipe/Vistoria'

// Página de revisão visual dos componentes: só existe em desenvolvimento (fica fora do build)
const PaginaComponentes = import.meta.env.DEV ? lazy(() => import('./dev/PaginaComponentes')) : null

// Quem abriu o endereço antigo /pedidos cai em Meus aluguéis, com as mesmas datas na URL
function RedirecionarPedidos() {
  const { slug } = useParams()
  const { search } = useLocation()
  return <Navigate to={'/l/' + slug + '/alugueis' + search} replace />
}

// Rota protegida do cliente: pega o slug da própria URL e exige que a sessão seja dessa locadora
function PaginaDoCliente({ sessao, setSessao, children }) {
  const { slug } = useParams()
  const entrada = '/l/' + slug + '/entrar'
  if (sessao && sessao.perfil === 'CLIENTE' && sessao.slug !== slug) {
    return <Navigate to={'/l/' + sessao.slug + '/alugueis'} replace />
  }
  return (
    <RotaProtegida sessao={sessao} setSessao={setSessao} tipo="cliente" entrada={entrada}>
      {children}
    </RotaProtegida>
  )
}

function App() {
  // Começa com a sessão que ficou salva no navegador (se já tinha feito login)
  const [sessao, setSessao] = useState(sessaoSalva())

  // Outra aba entrou, saiu ou trocou de perfil: esta aba acompanha. Sem sessão, as rotas protegidas levam à
  // entrada; com sessão de outro perfil, à entrada certa (RotaProtegida). key nula = o armazenamento foi limpo.
  useEffect(() => {
    function aoMudarArmazenamento(evento) {
      if (evento.key === null || evento.key === CHAVE_SESSAO) setSessao(sessaoSalva())
    }
    window.addEventListener('storage', aoMudarArmazenamento)
    return () => window.removeEventListener('storage', aoMudarArmazenamento)
  }, [])

  // Para onde "/" leva: só existe atalho em desenvolvimento
  function inicio() {
    if (sessao) return ehEquipe(sessao) ? '/equipe/pedidos' : '/l/' + sessao.slug + '/alugueis'
    return import.meta.env.DEV ? '/l/estrela/entrar' : null
  }

  const destinoInicial = inicio()

  return (
    <Routes>
      <Route
        path="/"
        element={
          destinoInicial ? (
            <Navigate to={destinoInicial} replace />
          ) : (
            <main className="ac">
              <p className="ac-coluna ac-calha ac-suave" style={{ paddingTop: 48 }}>
                Abra o endereço que a sua locadora enviou para alugar um carro.
              </p>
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

        {/* Área do cliente */}
        <Route path="entrar" element={<Login sessao={sessao} setSessao={setSessao} />} />
        <Route path="cadastro" element={<Cadastro sessao={sessao} setSessao={setSessao} />} />
        <Route path="pedidos" element={<RedirecionarPedidos />} />
        <Route
          path="alugueis"
          element={
            <PaginaDoCliente sessao={sessao} setSessao={setSessao}>
              <MeusPedidos sessao={sessao} />
            </PaginaDoCliente>
          }
        />
        <Route
          path="pedido/:pedidoId/contrato"
          element={
            <PaginaDoCliente sessao={sessao} setSessao={setSessao}>
              <AssinarContrato sessao={sessao} />
            </PaginaDoCliente>
          }
        />
        <Route
          path="pedido/:pedidoId/comprovante"
          element={
            <PaginaDoCliente sessao={sessao} setSessao={setSessao}>
              <Comprovante sessao={sessao} />
            </PaginaDoCliente>
          }
        />
        <Route
          path="perfil"
          element={
            <PaginaDoCliente sessao={sessao} setSessao={setSessao}>
              <Perfil setSessao={setSessao} />
            </PaginaDoCliente>
          }
        />
      </Route>

      {/* Entrada da equipe */}
      <Route path="/equipe/entrar" element={<LoginEquipe setSessao={setSessao} />} />

      {/* Área da EQUIPE (dono e atendente): barra, navegação e a tela escolhida */}
      <Route
        path="/equipe"
        element={
          <RotaProtegida sessao={sessao} tipo="equipe" entrada="/equipe/entrar">
            <LayoutEquipe sessao={sessao} setSessao={setSessao} />
          </RotaProtegida>
        }
      >
        <Route index element={<Navigate to="pedidos" replace />} />
        <Route path="pedidos" element={<PedidosAgente />} />
        <Route path="pedidos/:id/vistoria" element={<Vistoria />} />
        <Route path="contratos" element={<Contratos />} />
        <Route path="clientes" element={<Clientes />} />
        <Route path="frota" element={<Frota />} />
        <Route path="agenda" element={<Agenda />} />
        <Route path="conta" element={<MinhaConta setSessao={setSessao} />} />
        {/* Só o dono; o atendente que abrir estas rotas vai para os pedidos */}
        <Route path="equipe" element={<Equipe />} />
        <Route path="relatorio" element={<Relatorio />} />
        <Route path="locadora" element={<ConfiguracaoLocadora />} />
      </Route>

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
  )
}

export default App
