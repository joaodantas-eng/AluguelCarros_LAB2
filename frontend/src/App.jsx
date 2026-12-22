import { lazy, Suspense, useEffect, useState } from 'react'
import { Routes, Route, Navigate, useLocation, useParams } from 'react-router-dom'
import { CHAVE_SESSAO, sessaoSalva, ehEquipe } from './services/api'
import RotaProtegida from './components/RotaProtegida'
import Carregando from './ui/Carregando'
import Login from './cliente/Login'
import LoginEquipe from './equipe/LoginEquipe'
import Cadastro from './cliente/Cadastro'
import LayoutVitrine from './vitrine/LayoutVitrine'
import Inicio from './vitrine/Inicio'
import Categoria from './vitrine/Categoria'
import Ajuda from './vitrine/Ajuda'
import PaginaCarro from './vitrine/PaginaCarro'
import RevisarPedido from './vitrine/RevisarPedido'
import PedidoEnviado from './vitrine/PedidoEnviado'
import LayoutEquipe from './equipe/LayoutEquipe'

// Telas que só parte dos visitantes usa: baixadas quando a rota é aberta (o <Suspense> fica nos layouts)
const Perfil = lazy(() => import('./cliente/Perfil'))
const MeusPedidos = lazy(() => import('./cliente/MeusPedidos'))
const AssinarContrato = lazy(() => import('./vitrine/AssinarContrato'))
const Privacidade = lazy(() => import('./vitrine/Privacidade'))
const Comprovante = lazy(() => import('./vitrine/Comprovante'))
const Pedidos = lazy(() => import('./equipe/pedidos/Pedidos'))
const Clientes = lazy(() => import('./equipe/Clientes'))
const Frota = lazy(() => import('./equipe/Frota'))
const EditarCarro = lazy(() => import('./equipe/EditarCarro'))
const ConfiguracaoLocadora = lazy(() => import('./equipe/ConfiguracaoLocadora'))
const Contratos = lazy(() => import('./equipe/Contratos'))
const Equipe = lazy(() => import('./equipe/Equipe'))
const MinhaConta = lazy(() => import('./equipe/MinhaConta'))
const Relatorio = lazy(() => import('./equipe/Relatorio'))
const Agenda = lazy(() => import('./equipe/Agenda'))
const Vistoria = lazy(() => import('./equipe/Vistoria'))
const Plataforma = lazy(() => import('./plataforma/Plataforma'))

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
        <Route path="privacidade" element={<Privacidade />} />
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
        <Route path="pedidos" element={<Pedidos />} />
        <Route path="pedidos/:id/vistoria" element={<Vistoria />} />
        <Route path="contratos" element={<Contratos />} />
        <Route path="clientes" element={<Clientes />} />
        <Route path="frota" element={<Frota />} />
        {/* "novo" é o cadastro; um número é o carro (outra coisa: "Carro não encontrado.") */}
        <Route path="frota/:id" element={<EditarCarro />} />
        <Route path="agenda" element={<Agenda />} />
        <Route path="conta" element={<MinhaConta setSessao={setSessao} />} />
        {/* Só o dono; o atendente que abrir estas rotas vai para os pedidos */}
        <Route path="equipe" element={<Equipe />} />
        <Route path="relatorio" element={<Relatorio />} />
        <Route path="locadora" element={<ConfiguracaoLocadora />} />
      </Route>

      {/* Painel do administrador do AlugaCar, com sessão própria: cadastra as locadoras */}
      <Route
        path="/plataforma"
        element={
          <Suspense fallback={<Carregando />}>
            <Plataforma />
          </Suspense>
        }
      />

      {PaginaComponentes && (
        <Route
          path="/dev/componentes"
          element={
            <Suspense fallback={<Carregando />}>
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
