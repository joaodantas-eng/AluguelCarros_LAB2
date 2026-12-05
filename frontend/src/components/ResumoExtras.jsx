import Icone from '../ui/Icone'
import { avisoDoCombustivel, linhasDaRetiradaEDevolucao, linhasDosExtras, temResumoDeExtras } from '../utils/extras'

// Km e combustível anotados na retirada e na devolução, os extras gravados (km excedente e atraso),
// o total geral e o aviso de combustível. Usado no cartão da equipe, em Meus aluguéis e no comprovante.
// Sem nada anotado (o fluxo de antes), não mostra nada.
function ResumoExtras({ pedido, className = '' }) {
  if (!temResumoDeExtras(pedido)) return null
  const linhas = [...linhasDaRetiradaEDevolucao(pedido), ...linhasDosExtras(pedido)]
  const aviso = avisoDoCombustivel(pedido)
  return (
    <>
      {linhas.length > 0 && (
        <dl className={('ac-aluguel-linhas ' + className).trim()} aria-label="Retirada, devolução e extras">
          {linhas.map(([rotulo, valor]) => (
            <div key={rotulo}>
              <dt>{rotulo}</dt>
              <dd className={rotulo === 'Total geral' ? 'ac-aluguel-total' : undefined}>{valor}</dd>
            </div>
          ))}
        </dl>
      )}
      {aviso && (
        <p className="ac-aluguel-status ac-aluguel-status-espera ac-pagamento-etiqueta">
          <Icone nome="combustivel" tamanho={16} />
          {aviso}
        </p>
      )}
    </>
  )
}

export default ResumoExtras
