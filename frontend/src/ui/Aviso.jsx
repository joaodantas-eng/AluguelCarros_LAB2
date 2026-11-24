import Icone from './Icone'

const ICONE_DO_TOM = { marca: 'info', ok: 'check', atencao: 'relogio' }

// Aviso com ícone redondo de 28px.
// tom: 'marca' (fundo brand-soft, ex.: "Você ainda não paga nada")
//    | 'ok' (disponibilidade, fundo menta) | 'atencao' (ocupado, bloqueado).
function Aviso({ tom = 'marca', titulo, icone, children, className = '', ...props }) {
  return (
    <div className={['ac-aviso', tom !== 'marca' ? 'ac-aviso-' + tom : '', className].filter(Boolean).join(' ')} {...props}>
      <span className="ac-aviso-icone">
        <Icone nome={icone || ICONE_DO_TOM[tom]} tamanho={16} espessura={tom === 'ok' ? 2.4 : 2} />
      </span>
      <div>
        {titulo && <b className="ac-aviso-titulo">{titulo}</b>}
        {children && <div className="ac-aviso-texto">{children}</div>}
      </div>
    </div>
  )
}

export default Aviso
