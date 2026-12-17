import { useId, useState } from 'react'
import Icone from './Icone'

// Campo com rótulo em cima e dica (ou erro) embaixo; o erro fica ligado ao controle (aria-describedby).
// como: 'input' (padrão) | 'select' | 'textarea'. junto: algo ao lado do controle (o "Mostrar" da senha).
// O resto vai direto para o controle (a ref também, para levar o foco ao campo com erro).
function Campo({ rotulo, dica, erro, como: Controle = 'input', id, junto, className = '', ref, ...props }) {
  const idGerado = useId()
  const idCampo = id || idGerado
  const idDica = idCampo + '-dica'
  const temTexto = Boolean(erro || dica)
  const controle = (
    <Controle
      ref={ref}
      id={idCampo}
      className="ac-campo-controle"
      aria-invalid={erro ? 'true' : undefined}
      aria-describedby={temTexto ? idDica : undefined}
      {...props}
    />
  )
  return (
    <div className={('ac-campo ' + className).trim()}>
      <label className="ac-campo-rotulo" htmlFor={idCampo}>
        {rotulo}
      </label>
      {junto ? (
        <div className="ac-campo-junto">
          {controle}
          {junto}
        </div>
      ) : (
        controle
      )}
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

// Campo de senha com o botão "Mostrar" / "Ocultar" ao lado (a pessoa confere o que digitou).
export function CampoSenha(props) {
  const [visivel, setVisivel] = useState(false)
  const idGerado = useId()
  const idCampo = props.id || idGerado
  return (
    <Campo
      {...props}
      id={idCampo}
      type={visivel ? 'text' : 'password'}
      autoCapitalize="none"
      autoCorrect="off"
      spellCheck={false}
      junto={
        <button
          type="button"
          className="ac-campo-mostrar"
          aria-controls={idCampo}
          aria-label={visivel ? 'Ocultar senha' : 'Mostrar senha'}
          onClick={() => setVisivel((atual) => !atual)}
          disabled={props.disabled}
        >
          {visivel ? 'Ocultar' : 'Mostrar'}
        </button>
      }
    />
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
