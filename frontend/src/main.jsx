import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { createBrowserRouter, RouterProvider } from 'react-router-dom'

import '@fontsource/sora/400.css'
import '@fontsource/sora/600.css'
import '@fontsource/sora/700.css'
import '@fontsource/sora/800.css'

import './estilos/tokens.css'
import './estilos/base.css'
import './estilos/comum.css'
import './estilos/vitrine.css'
import './estilos/cliente.css'
import './estilos/equipe.css'
import './estilos/pagamento-e-vistoria.css'
import App from './App.jsx'
import LimiteDeErro from './ui/LimiteDeErro'
import './utils/instalacao'

// Service worker mínimo (public/sw.js), só no build de produção: no `npm run dev` ele atrapalharia
// o recarregamento automático do Vite
// Com VITE_SEM_SW=1 no build, em vez de registrar ele desinstala os que já estavam instalados
if (import.meta.env.PROD && 'serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    if (import.meta.env.VITE_SEM_SW === '1') {
      navigator.serviceWorker
        .getRegistrations()
        .then((registros) => registros.forEach((registro) => registro.unregister()))
        .catch(() => {})
    } else {
      navigator.serviceWorker.register('/sw.js').catch(() => {}) // sem ele o site funciona igual
    }
  })
}

// O roteador permite trocar de "página" sem recarregar o site. É um roteador "de dados" (createBrowserRouter) só
// para o aviso de alteração não salva poder parar a troca de tela (useBlocker); as rotas continuam no App, com
// <Routes>, dentro de uma rota que pega todos os endereços. O LimiteDeErro da raiz é a última rede: um erro de
// desenho em qualquer tela mostra "Algo deu errado" em vez de uma tela branca.
const roteador = createBrowserRouter([
  {
    path: '*',
    element: (
      <LimiteDeErro>
        <App />
      </LimiteDeErro>
    ),
  },
])

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <RouterProvider router={roteador} />
  </StrictMode>,
)
