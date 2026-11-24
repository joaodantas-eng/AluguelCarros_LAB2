import { Link } from 'react-router-dom'
import Icone from './Icone'

// Rodapé fixo: degradê, o que vier em "acima" (o porta-chaves) e a barra de abas.
// abas: [{ rotulo, icone, para, ativa }]. A aba ativa fica na cor da locadora.
// fixa={false} deixa a barra no fluxo da página (usado na página de componentes).
function BarraAbas({ abas, acima, fixa = true }) {
  return (
    <div className={'ac-doca' + (fixa ? '' : ' ac-doca-solta')}>
      {acima && <div className="ac-coluna ac-doca-acima">{acima}</div>}
      <nav className="ac-abas" aria-label="Navegação">
        <ul className="ac-coluna">
          {abas.map((aba) => (
            <li key={aba.para}>
              <Link className="ac-aba" to={aba.para} aria-current={aba.ativa ? 'page' : undefined}>
                <Icone nome={aba.icone} tamanho={22} />
                {aba.rotulo}
              </Link>
            </li>
          ))}
        </ul>
      </nav>
    </div>
  )
}

export default BarraAbas
