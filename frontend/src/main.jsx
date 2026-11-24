import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'

import '@fontsource/sora/400.css'
import '@fontsource/sora/600.css'
import '@fontsource/sora/700.css'
import '@fontsource/sora/800.css'

// CSS antigo (telas da etapa 1, na camada "antigo") e o design novo, que convivem até a Task 9
import './index.css'
import './estilos/tokens.css'
import './estilos/base.css'
import './estilos/componentes.css'
import App from './App.jsx'

// BrowserRouter permite trocar de "página" sem recarregar o site
createRoot(document.getElementById('root')).render(
  <StrictMode>
    <BrowserRouter>
      <App />
    </BrowserRouter>
  </StrictMode>,
)
