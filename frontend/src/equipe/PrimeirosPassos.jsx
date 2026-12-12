import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { esconderPrimeirosPassos, primeirosPassos, ehSessaoVencida } from '../services/api'
import AvisoFalhaCarga from '../ui/AvisoFalhaCarga'
import Botao from '../ui/Botao'
import Icone from '../ui/Icone'
import { deveMostrar, passosDoCartao, textoDoProgresso } from '../utils/primeirosPassos'

// Cartão "Primeiros passos" no topo de Pedidos (só o dono): 5 passos com link para a tela certa.
// Some sozinho quando os 5 estão feitos; o dono também pode escondê-lo.
function PrimeirosPassos() {
  const [dados, setDados] = useState(null)
  const [erro, setErro] = useState('')
  const [falhou, setFalhou] = useState(false)
  const [tentativa, setTentativa] = useState(0)

  useEffect(() => {
    let ativo = true
    primeirosPassos()
      .then((d) => {
        if (!ativo) return
        setDados(d)
        setFalhou(false)
      })
      .catch((e) => ativo && !ehSessaoVencida(e) && setFalhou(true))
    return () => {
      ativo = false
    }
  }, [tentativa])

  async function esconder() {
    setErro('')
    try {
      await esconderPrimeirosPassos()
      setDados((atual) => ({ ...atual, oculto: true }))
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErro(e.message)
    }
  }

  if (falhou) {
    return <AvisoFalhaCarga oque="os primeiros passos" aoTentarDeNovo={() => setTentativa((n) => n + 1)} />
  }
  if (!deveMostrar(dados)) return null

  const passos = passosDoCartao(dados)
  const progresso = textoDoProgresso(dados.feitos, dados.total)

  return (
    <section className="ac-passos" aria-labelledby="ac-passos-titulo">
      <div className="ac-passos-topo">
        <h2 id="ac-passos-titulo" className="ac-passos-titulo">Primeiros passos</h2>
        <Botao variante="secundario" className="ac-passos-esconder" onClick={esconder}>Esconder</Botao>
      </div>
      <p className="ac-texto-sm ac-passos-progresso">{progresso}</p>
      <div
        className="ac-passos-barra"
        role="progressbar"
        aria-label="Primeiros passos feitos"
        aria-valuemin={0}
        aria-valuemax={dados.total}
        aria-valuenow={dados.feitos}
        aria-valuetext={progresso}
      >
        <span style={{ width: (dados.feitos / dados.total) * 100 + '%' }} />
      </div>
      <ul className="ac-passos-lista">
        {passos.map((passo) => (
          <li key={passo.chave} className={passo.feito ? 'ac-passo ac-passo-feito' : 'ac-passo'}>
            <span className="ac-passo-marca" aria-hidden="true">{passo.feito && <Icone nome="check" tamanho={14} espessura={2.6} />}</span>
            {passo.feito ? (
              <span className="ac-passo-texto">
                {passo.texto}
                <span className="ac-so-leitor"> (feito)</span>
              </span>
            ) : (
              <Link className="ac-passo-texto" to={passo.link}>{passo.texto}</Link>
            )}
          </li>
        ))}
      </ul>
      {erro && <p className="ac-texto-sm" role="alert">{erro}</p>}
    </section>
  )
}

export default PrimeirosPassos
