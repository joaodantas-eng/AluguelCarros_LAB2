import { useCallback, useEffect, useState } from 'react'
import { pedidosDaLocadora, avaliarPedido, marcarRetirada, marcarDevolucao, cancelarPedidoAprovado } from '../services/api'
import DetalhesPedido from '../components/DetalhesPedido'
import Mensagem from '../components/Mensagem'
import CabecalhoPagina from '../components/CabecalhoPagina'

// valor enviado ao servidor, texto do botão
const FILTROS = [
  ['', 'Todos'],
  ['EM_ANALISE', 'Em análise'],
  ['APROVADO', 'Aprovados'],
  ['RETIRADO', 'Retirados'],
  ['DEVOLVIDO', 'Devolvidos'],
  ['REPROVADO', 'Reprovados'],
  ['CANCELADO', 'Cancelados'],
]

// Data e hora de agora no formato do campo datetime-local (hora do computador)
function agoraParaCampo() {
  const agora = new Date()
  agora.setMinutes(agora.getMinutes() - agora.getTimezoneOffset())
  return agora.toISOString().slice(0, 16)
}

// Página da EQUIPE: avaliar pedidos, marcar retirada e devolução, cancelar aprovados
function PedidosAgente() {
  const [pedidos, setPedidos] = useState([])
  const [pagina, setPagina] = useState({ number: 0, totalPages: 0 })
  const [filtro, setFiltro] = useState('EM_ANALISE')
  const [numeroPagina, setNumeroPagina] = useState(0)
  const [erro, setErro] = useState('')
  const [sucesso, setSucesso] = useState('')

  // Qual ação está aberta: { id: 3, tipo: 'avaliar' | 'devolver' }
  const [acao, setAcao] = useState(null)
  const [parecer, setParecer] = useState('')
  const [devolucaoReal, setDevolucaoReal] = useState('')

  const carregar = useCallback(async () => {
    try {
      const resposta = await pedidosDaLocadora(filtro, numeroPagina)
      setPedidos(resposta.content)
      setPagina(resposta.page)
    } catch (e) {
      setErro(e.message)
    }
  }, [filtro, numeroPagina])

  useEffect(() => {
    carregar()
  }, [carregar])

  function trocarFiltro(valor) {
    setFiltro(valor)
    setNumeroPagina(0)
    setAcao(null)
  }

  function abrirAcao(id, tipo) {
    setAcao({ id, tipo })
    setParecer('')
    setDevolucaoReal(agoraParaCampo())
    setErro('')
  }

  // Executa uma chamada à API e mostra a mensagem de sucesso ou de erro
  async function executar(funcao, mensagem) {
    setErro('')
    setSucesso('')
    try {
      await funcao()
      setSucesso(mensagem)
      setAcao(null)
      carregar()
    } catch (e) {
      setErro(e.message)
    }
  }

  function handleAvaliar(id, aprovado) {
    if (!aprovado && !parecer.trim()) {
      setErro('Escreva o motivo para reprovar o pedido.')
      return
    }
    executar(
      () => avaliarPedido(id, { aprovado, parecer }),
      aprovado ? 'Pedido aprovado.' : 'Pedido reprovado.',
    )
  }

  function handleDevolucao(evento, id) {
    evento.preventDefault()
    executar(() => marcarDevolucao(id, devolucaoReal), 'Devolução registrada.')
  }

  function handleCancelar(id) {
    if (!confirm('Deseja mesmo cancelar este pedido aprovado?')) return
    executar(() => cancelarPedidoAprovado(id), 'Pedido cancelado.')
  }

  function handleRetirada(pedido) {
    const dia = new Date(pedido.retirada).toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit' })
    if (!confirm(`O cliente está retirando o carro agora? A retirada estava marcada para ${dia}.`)) return
    executar(() => marcarRetirada(pedido.id), 'Retirada registrada.')
  }

  return (
    <main className="pagina container">
      <CabecalhoPagina
        titulo="Pedidos de aluguel"
        subtitulo="Aprove ou reprove os pedidos novos e registre a retirada e a devolução dos carros."
      />

      <Mensagem tipo="erro">{erro}</Mensagem>
      <Mensagem tipo="sucesso">{sucesso}</Mensagem>

      <div className="filtros">
        {FILTROS.map(([valor, texto]) => (
          <button
            key={valor}
            className={'botao botao-pequeno ' + (filtro === valor ? '' : 'botao-secundario')}
            onClick={() => trocarFiltro(valor)}
          >
            {texto}
          </button>
        ))}
      </div>

      {pedidos.length === 0 && <p className="texto-suave">Nenhum pedido aqui.</p>}

      {pedidos.map((pedido) => {
        const aberta = acao && acao.id === pedido.id ? acao.tipo : null

        return (
          <div className="cartao cartao-faixa" key={pedido.id}>
            <DetalhesPedido pedido={pedido} mostrarCliente />

            {/* Botões de acordo com o status */}
            {!aberta && (
              <div className="botoes">
                {pedido.status === 'EM_ANALISE' && (
                  <button className="botao botao-pequeno" onClick={() => abrirAcao(pedido.id, 'avaliar')}>
                    Avaliar
                  </button>
                )}
                {pedido.status === 'APROVADO' && (
                  <>
                    <button
                      className="botao botao-pequeno"
                      onClick={() => handleRetirada(pedido)}
                    >
                      Marcar retirada
                    </button>
                    <button className="botao botao-perigo botao-pequeno" onClick={() => handleCancelar(pedido.id)}>
                      Cancelar
                    </button>
                  </>
                )}
                {pedido.status === 'RETIRADO' && (
                  <button className="botao botao-pequeno" onClick={() => abrirAcao(pedido.id, 'devolver')}>
                    Registrar devolução
                  </button>
                )}
              </div>
            )}

            {/* ----- Avaliar ----- */}
            {aberta === 'avaliar' && (
              <div className="caixa-acao">
                <label>
                  Observação para o cliente (obrigatória ao reprovar)
                  <textarea rows="3" value={parecer} onChange={(e) => setParecer(e.target.value)} />
                </label>
                <div className="botoes">
                  <button className="botao botao-sucesso" onClick={() => handleAvaliar(pedido.id, true)}>
                    Aprovar
                  </button>
                  <button className="botao botao-perigo" onClick={() => handleAvaliar(pedido.id, false)}>
                    Reprovar
                  </button>
                  <button className="botao botao-secundario" onClick={() => setAcao(null)}>
                    Voltar
                  </button>
                </div>
              </div>
            )}

            {/* ----- Registrar devolução ----- */}
            {aberta === 'devolver' && (
              <form className="caixa-acao" onSubmit={(e) => handleDevolucao(e, pedido.id)}>
                <label>
                  Quando o carro voltou (dia e hora)
                  <input
                    type="datetime-local"
                    value={devolucaoReal}
                    onChange={(e) => setDevolucaoReal(e.target.value)}
                    required
                  />
                </label>
                <div className="botoes">
                  <button type="submit" className="botao botao-sucesso">
                    Confirmar devolução
                  </button>
                  <button type="button" className="botao botao-secundario" onClick={() => setAcao(null)}>
                    Voltar
                  </button>
                </div>
              </form>
            )}
          </div>
        )
      })}

      {pagina.totalPages > 1 && (
        <div className="botoes">
          <button
            className="botao botao-secundario botao-pequeno"
            disabled={pagina.number === 0}
            onClick={() => setNumeroPagina(pagina.number - 1)}
          >
            Anterior
          </button>
          <span className="texto-suave">
            Página {pagina.number + 1} de {pagina.totalPages}
          </span>
          <button
            className="botao botao-secundario botao-pequeno"
            disabled={pagina.number + 1 >= pagina.totalPages}
            onClick={() => setNumeroPagina(pagina.number + 1)}
          >
            Próxima
          </button>
        </div>
      )}
    </main>
  )
}

export default PedidosAgente
