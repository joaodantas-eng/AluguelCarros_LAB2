import Botao from './Botao'
import Icone from './Icone'
import LogoLocadora from './LogoLocadora'

// Topo da vitrine: sólido na cor da locadora, cantos inferiores de 24px.
// Logo, nome, ação à direita ("Entrar"), título display, frase e, em children, as datas.
function TopoLocadora({ locadora, acao, titulo, lead, children, className = '' }) {
  return (
    <header className={('ac-topo ac-sobre-marca ' + className).trim()}>
      <div className="ac-topo-barra">
        <LogoLocadora logoUrl={locadora.logoUrl} nome={locadora.nome} />
        <span className="ac-topo-nome">{locadora.nome}</span>
        {acao}
      </div>
      {titulo && <h1 className="ac-display ac-topo-titulo">{titulo}</h1>}
      {lead && <p className="ac-topo-lead">{lead}</p>}
      {children}
    </header>
  )
}

// Barra das telas internas: voltar, título com subtítulo e ação fantasma à direita.
// aoVoltar: função do botão voltar (sem ela, o botão não aparece).
export function BarraInterna({ titulo, subtitulo, aoVoltar, acao, children, className = '' }) {
  return (
    <header className={('ac-topo ac-topo-interno ac-sobre-marca ' + className).trim()}>
      <div className="ac-topo-barra">
        {aoVoltar && (
          <Botao variante="icone" aria-label="Voltar" onClick={aoVoltar}>
            <Icone nome="voltar" espessura={2.2} />
          </Botao>
        )}
        <div className="ac-topo-texto">
          <b>{titulo}</b>
          {subtitulo && <span>{subtitulo}</span>}
        </div>
        {acao}
      </div>
      {children}
    </header>
  )
}

export default TopoLocadora
