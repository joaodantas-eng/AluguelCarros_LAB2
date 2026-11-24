import { formatarCelular, formatarCpf, formatarDataHora, formatarMoeda } from '../utils/formatar'
import StatusBadge from './StatusBadge'

// Parte de cima do cartão de um pedido (usada pelo cliente e pela equipe)
function DetalhesPedido({ pedido, mostrarCliente }) {
  return (
    <>
      <div className="pedido-topo">
        <strong>
          Pedido #{pedido.id} — {pedido.automovelDescricao}
        </strong>
        <StatusBadge status={pedido.status} />
      </div>

      <div className="pedido-detalhes">
        {mostrarCliente && (
          <span>
            Cliente: {pedido.clienteNome} — CPF {formatarCpf(pedido.clienteCpf)} — {formatarCelular(pedido.clienteCelular)}
          </span>
        )}
        <span>Retirada: {formatarDataHora(pedido.retirada)}</span>
        <span>Devolução prevista: {formatarDataHora(pedido.devolucao)}</span>
        {pedido.devolucaoReal && <span>Devolvido em: {formatarDataHora(pedido.devolucaoReal)}</span>}
        <span>
          {pedido.quantidadeDiarias} {pedido.quantidadeDiarias === 1 ? 'diária' : 'diárias'} de{' '}
          {formatarMoeda(pedido.valorDiaria)}
        </span>
        <span>
          <strong>Total: {formatarMoeda(pedido.valorTotal)}</strong>
        </span>
        {pedido.observacao && <span>Obs.: {pedido.observacao}</span>}
        {pedido.parecer && <span>Parecer: {pedido.parecer}</span>}
      </div>
    </>
  )
}

export default DetalhesPedido
