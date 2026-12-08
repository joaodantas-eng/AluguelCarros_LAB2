import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'

import '@fontsource/sora/400.css'
import '@fontsource/sora/600.css'
import '@fontsource/sora/700.css'
import '@fontsource/sora/800.css'

import './estilos/tokens.css'
import './estilos/base.css'
import './estilos/componentes.css'
import App from './App.jsx'
import './utils/instalacao'

// Service worker mínimo (public/sw.js), só no build de produção: no `npm run dev` ele atrapalharia
// o recarregamento automático do Vite
if (import.meta.env.PROD && 'serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('/sw.js').catch(() => {}) // sem ele o site funciona igual
  })
}

// BrowserRouter permite trocar de "página" sem recarregar o site
createRoot(document.getElementById('root')).render(
  <StrictMode>
    <BrowserRouter>
      <App />
    </BrowserRouter>
  </StrictMode>,
)
