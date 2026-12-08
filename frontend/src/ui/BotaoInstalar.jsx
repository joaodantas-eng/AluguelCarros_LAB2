import { useEffect, useState } from 'react'
import { jaInstalado, modoDeInstalacao } from '../utils/app'
import { pedidoDeInstalacao } from '../utils/instalacao'
import Botao from './Botao'

// Instalar no celular: o app é o do manifest que está no <head> (a vitrine da locadora ou a área da equipe).
// Com o pedido do navegador, mostra o botão; no Safari do iPhone, explica o caminho; já instalado, nada.
function BotaoInstalar({ className = '' }) {
  const [pedido, setPedido] = useState(pedidoDeInstalacao.atual)
  const [instalado, setInstalado] = useState(jaInstalado)

  useEffect(() => pedidoDeInstalacao.aoMudar(setPedido), [])

  const modo = modoDeInstalacao({ instalado, temPedido: Boolean(pedido), userAgent: window.navigator.userAgent })
  if (!modo) return null

  if (modo === 'iphone') {
    return (
      <p className={('ac-campo-dica ' + className).trim()}>
        No iPhone: toque em Compartilhar e depois em Adicionar à Tela de Início
      </p>
    )
  }

  async function instalar() {
    const atual = pedido
    pedidoDeInstalacao.usar()
    atual.prompt()
    const escolha = await atual.userChoice
    if (escolha && escolha.outcome === 'accepted') setInstalado(true)
  }

  return (
    <Botao variante="secundario" className={('ac-botao-compacto ' + className).trim()} onClick={instalar}>
      Instalar no celular
    </Botao>
  )
}

export default BotaoInstalar
