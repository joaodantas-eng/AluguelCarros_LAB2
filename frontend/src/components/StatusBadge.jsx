import Icone from '../ui/Icone'
import { statusDoAluguel } from '../utils/aluguel'

// Status do pedido com ícone e texto (nunca só cor)
function StatusBadge({ status }) {
  const info = statusDoAluguel(status)
  return (
    <span className={'ac-aluguel-status ac-aluguel-status-' + info.tom}>
      <Icone nome={info.icone} tamanho={16} />
      {info.texto}
    </span>
  )
}

export default StatusBadge
