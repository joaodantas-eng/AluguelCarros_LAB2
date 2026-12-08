import { guardarPedidoDeInstalacao } from './app'

// Um só guarda para o site todo, criado ao carregar (main.jsx importa este arquivo),
// para não perder o "beforeinstallprompt" que chega antes da tela com o botão abrir
export const pedidoDeInstalacao = guardarPedidoDeInstalacao(window)
