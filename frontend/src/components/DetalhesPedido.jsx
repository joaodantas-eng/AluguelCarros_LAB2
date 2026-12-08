import Icone from '../ui/Icone'
import NumeroFrota from '../ui/NumeroFrota'
import { rotuloDia } from '../utils/datas'
import { linhasDoPedido } from '../utils/equipe'
import { formatarCelular } from '../utils/formatar'
import { contaDiarias, mascararCpf, temTotalAParte } from '../utils/pedido'
import { primeiroNome } from '../utils/vitrine'
import { situacaoDoPagamento, situacaoDosExtras, textoDoPagamento } from '../utils/pagamento'
import { linkWhatsApp } from '../utils/whatsapp'
import ResumoExtras from './ResumoExtras'
import StatusBadge from './StatusBadge'

// Etiqueta ao lado do nome quando o cadastro do cliente ainda não está aprovado
const SITUACAO_DO_CLIENTE = {
  AGUARDANDO: { texto: 'Cliente novo', icone: 'relogio' },
  BLOQUEADO: { texto: 'Cliente bloqueado', icone: 'alerta' },
}

// Parte de cima do cartão de um pedido na área da equipe: carro, status, cliente, datas, total e caução,
// e depois km, combustível e extras da retirada e da devolução.
// nomeLocadora entra na mensagem pronta do WhatsApp.
function DetalhesPedido({ pedido, nomeLocadora }) {
  const etiqueta = SITUACAO_DO_CLIENTE[pedido.situacaoCliente]
  const linhas = linhasDoPedido(pedido)
  // Com desconto ou adicionais, o destaque vai para a linha "Total"; sem eles, para a conta das diárias
  const linhaDoTotal = temTotalAParte(pedido) ? 'Total' : contaDiarias(pedido.quantidadeDiarias, pedido.valorDiaria)
  const pagamento = situacaoDoPagamento(pedido)
  const extras = situacaoDosExtras(pedido)
  const recado =
    'Olá, ' + primeiroNome(pedido.clienteNome) + '! Aqui é da ' + (nomeLocadora || 'locadora') +
    ', sobre o seu pedido nº ' + pedido.id + '.'

  return (
    <>
      <div className="ac-aluguel-topo">
        <NumeroFrota numero={pedido.numeroFrota} categoria={pedido.categoria} comCategoria />
        <StatusBadge status={pedido.status} />
      </div>

      <h2 className="ac-aluguel-nome">{pedido.automovelDescricao}</h2>
      <p className="ac-aluguel-numero">
        Pedido nº {pedido.id}
        {pedido.criadoEm && ' · feito em ' + rotuloDia(pedido.criadoEm)}
      </p>

      {pagamento && (
        <p className={'ac-aluguel-status ac-aluguel-status-' + pagamento.tom + ' ac-pagamento-etiqueta'}>
          <Icone nome={pagamento.icone} tamanho={16} />
          {textoDoPagamento(pedido)}
        </p>
      )}
      {extras && (
        <p className={'ac-aluguel-status ac-aluguel-status-' + extras.tom + ' ac-pagamento-etiqueta'}>
          <Icone nome={extras.icone} tamanho={16} />
          {extras.texto}
        </p>
      )}

      <div className="ac-pedido-cliente">
        <div className="ac-pedido-cliente-nome">
          <b>{pedido.clienteNome}</b>
          {etiqueta && (
            <span className="ac-etiqueta-cliente">
              <Icone nome={etiqueta.icone} tamanho={14} />
              {etiqueta.texto}
            </span>
          )}
        </div>
        <p>
          CPF {mascararCpf(pedido.clienteCpf)}
          {pedido.clienteCelular && (
            <>
              {' · '}
              <a
                className="ac-link"
                href={linkWhatsApp(pedido.clienteCelular, recado)}
                target="_blank"
                rel="noopener noreferrer"
              >
                {formatarCelular(pedido.clienteCelular)}
              </a>
            </>
          )}
        </p>
      </div>

      <dl className="ac-aluguel-linhas">
        {linhas.map(([rotulo, valor]) => (
          <div key={rotulo}>
            <dt>{rotulo}</dt>
            <dd className={rotulo === linhaDoTotal ? 'ac-aluguel-total' : undefined}>{valor}</dd>
          </div>
        ))}
      </dl>

      <ResumoExtras pedido={pedido} />

      {pedido.observacao && (
        <p className="ac-aluguel-parecer">
          <b>Observação do cliente</b>
          {pedido.observacao}
        </p>
      )}
      {pedido.parecer && (
        <p className="ac-aluguel-parecer">
          <b>Recado da equipe</b>
          {pedido.parecer}
        </p>
      )}
    </>
  )
}

export default DetalhesPedido
