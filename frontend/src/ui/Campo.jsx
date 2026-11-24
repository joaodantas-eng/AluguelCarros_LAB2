import { useId } from 'react'
import Icone from './Icone'

// Campo com rótulo em cima e dica (ou erro) embaixo.
// como: 'input' (padrão) | 'select' | 'textarea'. O resto vai direto para o controle.
function Campo({ rotulo, dica, erro, como: Controle = 'input', id, className = '', ...props }) {
  const idGerado = useId()
  const idCampo = id || idGerado
  const idDica = idCampo + '-dica'
  const temTexto = Boolean(erro || dica)
  return (
    <div className={('ac-campo ' + className).trim()}>
      <label className="ac-campo-rotulo" htmlFor={idCampo}>
        {rotulo}
      </label>
      <Controle
        id={idCampo}
        className="ac-campo-controle"
        aria-invalid={erro ? 'true' : undefined}
        aria-describedby={temTexto ? idDica : undefined}
        {...props}
      />
      {erro ? (
        <p className="ac-campo-erro" id={idDica}>
          <Icone nome="alerta" tamanho={16} />
          {erro}
        </p>
      ) : (
        dica && (
          <p className="ac-campo-dica" id={idDica}>
            {dica}
          </p>
        )
      )}
    </div>
  )
}

// Busca com lupa (52px). rotulo vira o aria-label do campo.
export function Busca({ rotulo = 'Buscar', className = '', ...props }) {
  return (
    <label className={('ac-busca ' + className).trim()}>
      <Icone nome="lupa" />
      <input type="search" aria-label={rotulo} {...props} />
    </label>
  )
}

// Caixa de marcar de 22px na cor da locadora; children é o texto (pode ter link).
export function CaixaMarcar({ children, className = '', ...props }) {
  return (
    <label className={('ac-marcar ' + className).trim()}>
      <input type="checkbox" {...props} />
      <span>{children}</span>
    </label>
  )
}

// Botão de data ("Retirada / Sex, 11 dez · 9h"). Use dentro de <div className="ac-datas">.
export function BotaoData({ rotulo, valor, className = '', ...props }) {
  return (
    <button type="button" className={('ac-data ' + className).trim()} {...props}>
      <small>{rotulo}</small>
      <b>{valor}</b>
    </button>
  )
}

export default Campo
