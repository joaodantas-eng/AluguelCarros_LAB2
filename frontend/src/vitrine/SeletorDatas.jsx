import { useEffect, useRef, useState } from 'react'
import Botao from '../ui/Botao'
import Campo from '../ui/Campo'
import Icone from '../ui/Icone'
import useHoje from '../ui/useHoje'
import { lerData, paraParametro } from '../utils/datas'

// "2026-12-11T09:00" -> { dia: "2026-12-11", hora: "09:00" }
function separar(data) {
  const [dia, hora] = paraParametro(data).split('T')
  return { dia, hora }
}

function conferir(retirada, devolucao) {
  if (!retirada || !devolucao) return 'Escolha o dia e a hora da retirada e da devolução.'
  if (retirada <= new Date()) return 'A retirada precisa ser depois de agora.'
  if (devolucao <= retirada) return 'A devolução precisa ser depois da retirada.'
  return null
}

// Folha para escolher as datas, com os campos de data e hora do próprio celular.
// Abre ao montar; aoEscolher(retirada, devolucao) recebe Dates válidas; aoFechar fecha sem mudar nada.
function SeletorDatas({ retirada, devolucao, aoEscolher, aoFechar }) {
  const dialogo = useRef(null)
  const [valores, setValores] = useState(() => ({
    retirada: separar(retirada),
    devolucao: separar(devolucao),
  }))
  const [erro, setErro] = useState(null)
  const hoje = separar(useHoje()).dia // acompanha a virada do dia

  useEffect(() => {
    const elemento = dialogo.current
    if (elemento && !elemento.open) elemento.showModal()
    return () => {
      if (elemento && elemento.open) elemento.close()
    }
  }, [])

  function mudar(qual, parte, valor) {
    setValores((atuais) => ({ ...atuais, [qual]: { ...atuais[qual], [parte]: valor } }))
    setErro(null)
  }

  function usar(evento) {
    evento.preventDefault()
    const novaRetirada = lerData(valores.retirada.dia + 'T' + valores.retirada.hora)
    const novaDevolucao = lerData(valores.devolucao.dia + 'T' + valores.devolucao.hora)
    const problema = conferir(novaRetirada, novaDevolucao)
    if (problema) {
      setErro(problema)
      return
    }
    aoEscolher(novaRetirada, novaDevolucao)
  }

  return (
    // onCancel: tecla Esc; o clique fora não fecha, para não perder o que foi digitado
    <dialog
      ref={dialogo}
      className="ac-folha"
      aria-labelledby="titulo-datas"
      onCancel={(evento) => {
        evento.preventDefault()
        aoFechar()
      }}
    >
      <div className="ac-folha-topo">
        <h2 id="titulo-datas">Quando você vai usar?</h2>
        <button type="button" className="ac-folha-fechar" aria-label="Fechar" onClick={aoFechar}>
          <Icone nome="fechar" />
        </button>
      </div>
      <form onSubmit={usar} noValidate>
        {['retirada', 'devolucao'].map((qual) => (
          <fieldset key={qual}>
            <legend>{qual === 'retirada' ? 'Retirada' : 'Devolução'}</legend>
            <div className="ac-folha-par">
              <Campo
                rotulo="Dia"
                type="date"
                min={hoje}
                value={valores[qual].dia}
                onChange={(e) => mudar(qual, 'dia', e.target.value)}
              />
              <Campo
                rotulo="Hora"
                type="time"
                value={valores[qual].hora}
                onChange={(e) => mudar(qual, 'hora', e.target.value)}
              />
            </div>
          </fieldset>
        ))}
        {erro && (
          <p className="ac-folha-erro" role="alert">
            <Icone nome="alerta" tamanho={16} />
            {erro}
          </p>
        )}
        <Botao type="submit" bloco>
          Usar estas datas
        </Botao>
      </form>
    </dialog>
  )
}

export default SeletorDatas
