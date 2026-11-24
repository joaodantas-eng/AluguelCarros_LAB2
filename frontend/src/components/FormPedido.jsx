import { useEffect, useState } from 'react'
import { listarAutomoveisVitrine } from '../services/api'
import { formatarMoeda, paraCampoDataHora } from '../utils/formatar'

/**
 * Formulário de pedido de aluguel (escolher datas e carro).
 * Ao escolher retirada e devolução, a lista de carros já mostra quais estão livres
 * e o total do período, vindo do servidor.
 */
function FormPedido({ slug, valoresIniciais, textoBotao, onSalvar, onCancelar }) {
  const [pedido, setPedido] = useState({
    automovelId: valoresIniciais ? String(valoresIniciais.automovelId) : '',
    retirada: valoresIniciais ? paraCampoDataHora(valoresIniciais.retirada) : '',
    devolucao: valoresIniciais ? paraCampoDataHora(valoresIniciais.devolucao) : '',
    observacao: valoresIniciais?.observacao || '',
  })
  const [automoveis, setAutomoveis] = useState([])
  const [erroCarros, setErroCarros] = useState('')

  const temPeriodo = pedido.retirada !== '' && pedido.devolucao !== '' && pedido.devolucao > pedido.retirada

  // Busca os carros de novo sempre que o período muda
  useEffect(() => {
    const filtros = temPeriodo ? { retirada: pedido.retirada, devolucao: pedido.devolucao } : {}
    listarAutomoveisVitrine(slug, filtros)
      .then((lista) => {
        setAutomoveis(lista)
        setErroCarros('')
      })
      .catch((e) => setErroCarros(e.message))
  }, [slug, temPeriodo, pedido.retirada, pedido.devolucao])

  function alterarCampo(campo, valor) {
    setPedido({ ...pedido, [campo]: valor })
  }

  function handleSubmit(evento) {
    evento.preventDefault()
    onSalvar({
      automovelId: Number(pedido.automovelId),
      retirada: pedido.retirada,
      devolucao: pedido.devolucao,
      observacao: pedido.observacao,
    })
  }

  const escolhido = automoveis.find((a) => String(a.id) === pedido.automovelId)

  return (
    <form onSubmit={handleSubmit}>
      <div className="grade">
        <label>
          Retirada (dia e hora)
          <input
            type="datetime-local"
            value={pedido.retirada}
            onChange={(e) => alterarCampo('retirada', e.target.value)}
            required
          />
        </label>
        <label>
          Devolução (dia e hora)
          <input
            type="datetime-local"
            value={pedido.devolucao}
            onChange={(e) => alterarCampo('devolucao', e.target.value)}
            required
          />
        </label>
        <label>
          Carro
          <select value={pedido.automovelId} onChange={(e) => alterarCampo('automovelId', e.target.value)} required>
            <option value="">Selecione...</option>
            {automoveis.map((a) => (
              <option key={a.id} value={a.id}>
                {a.marca} {a.modelo} ({a.ano}) - {formatarMoeda(a.valorDiaria)} por dia
                {a.livre === false ? ' - não está livre nesse período' : ''}
              </option>
            ))}
          </select>
        </label>
      </div>

      {erroCarros && <p className="texto-suave">{erroCarros}</p>}
      {!temPeriodo && pedido.retirada !== '' && pedido.devolucao !== '' && (
        <p className="texto-suave">A devolução precisa ser depois da retirada.</p>
      )}

      {escolhido && escolhido.valorTotal != null && (
        <p>
          <strong>
            Total: {formatarMoeda(escolhido.valorTotal)}
          </strong>{' '}
          <span className="texto-suave">
            ({escolhido.quantidadeDiarias} {escolhido.quantidadeDiarias === 1 ? 'diária' : 'diárias'})
          </span>
        </p>
      )}

      <label>
        Observação (opcional)
        <textarea rows="2" value={pedido.observacao} onChange={(e) => alterarCampo('observacao', e.target.value)} />
      </label>

      <div className="botoes">
        <button type="submit" className="botao">
          {textoBotao}
        </button>
        {onCancelar && (
          <button type="button" className="botao botao-secundario" onClick={onCancelar}>
            Voltar
          </button>
        )}
      </div>
    </form>
  )
}

export default FormPedido
