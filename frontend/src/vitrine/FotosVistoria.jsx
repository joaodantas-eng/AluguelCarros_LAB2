import { useEffect, useState } from 'react'
import { fotoDaMinhaVistoria, minhaVistoria, ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import AvisoFalhaCarga from '../ui/AvisoFalhaCarga'
import FotoAmpliada from '../ui/FotoAmpliada'
import FotoProtegida from '../ui/FotoProtegida'
import { fotosDoMomento, MOMENTOS, podeTentarDeNovo } from '../utils/vistoria'

// "Fotos da vistoria" no cartão de Meus aluguéis: as fotos que a locadora tirou na retirada e na devolução,
// em miniaturas que ampliam. Só leitura. Sem nenhuma foto, não aparece.
function FotosVistoria({ pedidoId }) {
  const [carga, setCarga] = useState({ id: null, vistoria: null, falhou: false })
  const [ampliada, setAmpliada] = useState(null) // { url, rotulo }
  const [tentativa, setTentativa] = useState(0)

  useEffect(() => {
    let ativo = true
    minhaVistoria(pedidoId)
      .then((vistoria) => ativo && setCarga({ id: pedidoId, vistoria, falhou: false }))
      .catch((e) => ativo && !ehSessaoVencida(e) && setCarga({ id: pedidoId, vistoria: null, falhou: true, mensagem: e.message, repetir: podeTentarDeNovo(e) }))
    return () => {
      ativo = false
    }
  }, [pedidoId, tentativa])

  const vistoria = carga.id === pedidoId ? carga.vistoria : null
  if (carga.id === pedidoId && carga.falhou && !carga.repetir) {
    return <Aviso tom="atencao" icone="alerta" titulo={carga.mensagem} role="alert" />
  }
  if (carga.id === pedidoId && carga.falhou) {
    return (
      <AvisoFalhaCarga
        oque="as fotos da vistoria"
        aoTentarDeNovo={() => {
          setCarga({ id: null, vistoria: null, falhou: false })
          setTentativa((n) => n + 1)
        }}
      />
    )
  }
  if (!vistoria || vistoria.fotos.length === 0) return null

  const idTitulo = 'titulo-vistoria-' + pedidoId
  return (
    <section className="ac-aluguel-vistoria" aria-labelledby={idTitulo}>
      <h4 id={idTitulo}>Fotos da vistoria</h4>
      {MOMENTOS.map((momento) => {
        const fotos = fotosDoMomento(vistoria.fotos, momento.codigo)
        if (fotos.length === 0) return null
        return (
          <div key={momento.codigo}>
            <p className="ac-suave ac-texto-sm">{momento.titulo}</p>
            <ul className="ac-vistoria-miniaturas">
              {fotos.map((foto, indice) => {
                const rotulo = momento.titulo + ', foto ' + (indice + 1) + ' de ' + fotos.length
                return (
                  <li key={foto.id}>
                    <FotoProtegida
                      buscar={fotoDaMinhaVistoria}
                      pedidoId={pedidoId}
                      fotoId={foto.id}
                      rotulo={rotulo}
                      aoAmpliar={(url) => setAmpliada({ url, rotulo })}
                    />
                  </li>
                )
              })}
            </ul>
          </div>
        )
      })}
      {ampliada && <FotoAmpliada url={ampliada.url} rotulo={ampliada.rotulo} aoFechar={() => setAmpliada(null)} />}
    </section>
  )
}

export default FotosVistoria
