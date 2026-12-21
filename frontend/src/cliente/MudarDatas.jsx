import { useEffect, useState } from 'react'
import { detalheAutomovel, ehSessaoVencida, modificarMeuPedido } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Campo from '../ui/Campo'
import Folha from '../ui/Folha'
import Icone from '../ui/Icone'
import useHoje from '../ui/useHoje'
import { paraParametro } from '../utils/datas'
import { formatarPreco } from '../utils/dinheiro'
import {
  conferirNovasDatas,
  corpoDaMudanca,
  juntarData,
  limiteDaRetirada,
  mudouAsDatas,
  novoTotal,
  separarData,
  textoDiarias,
} from '../utils/mudarDatas'

// Espera a pessoa parar de mexer nos campos antes de pedir o novo total
const ESPERA_DA_COTACAO_MS = 300

// Folha para mudar as datas de um pedido em análise: os mesmos campos de dia e hora do seletor da vitrine, o novo
// total (a cotação da vitrine mais os adicionais do pedido) e "Salvar novas datas". Erro do servidor (carro ocupado,
// data passada) aparece aqui mesmo e o pedido fica como estava. aoSalvar(pedidoAtualizado) depois de salvar.
function MudarDatas({ pedido, slug, nome, aoSalvar, aoFechar }) {
  const [valores, setValores] = useState(() => ({
    retirada: separarData(pedido.retirada),
    devolucao: separarData(pedido.devolucao),
  }))
  const [cotacao, setCotacao] = useState({ chave: null, total: null, falhou: false })
  const [erroDoServidor, setErroDoServidor] = useState(null)
  const [salvando, setSalvando] = useState(false)
  const agora = useHoje() // acompanha a virada do dia; na hora de salvar a conferência usa o relógio de agora
  const hoje = separarData(agora).dia

  const retirada = juntarData(valores.retirada)
  const devolucao = juntarData(valores.devolucao)
  const problema = conferirNovasDatas(retirada, devolucao, agora)
  const mudou = mudouAsDatas(pedido, retirada, devolucao)
  // Só pede o total quando as datas novas fazem sentido
  const chave = mudou && !problema ? paraParametro(retirada) + '|' + paraParametro(devolucao) : null
  const cotacaoAtual = chave && cotacao.chave === chave ? cotacao : null

  useEffect(() => {
    if (!chave) return undefined
    const [textoRetirada, textoDevolucao] = chave.split('|')
    const busca = { ativa: true }
    const timer = setTimeout(() => {
      detalheAutomovel(slug, pedido.automovelId, textoRetirada, textoDevolucao)
        .then((carro) => busca.ativa && setCotacao({ chave, total: novoTotal(carro, pedido.adicionais), falhou: false }))
        .catch(() => busca.ativa && setCotacao({ chave, total: null, falhou: true }))
    }, ESPERA_DA_COTACAO_MS)
    return () => {
      busca.ativa = false
      clearTimeout(timer)
    }
  }, [chave, slug, pedido.automovelId, pedido.adicionais])

  function mudar(qual, parte, valor) {
    setValores((atuais) => ({ ...atuais, [qual]: { ...atuais[qual], [parte]: valor } }))
    setErroDoServidor(null)
  }

  async function salvar(evento) {
    evento.preventDefault()
    if (salvando || !mudou) return
    const motivo = conferirNovasDatas(retirada, devolucao, new Date())
    if (motivo) {
      setErroDoServidor(motivo)
      return
    }
    setSalvando(true)
    setErroDoServidor(null)
    try {
      const atualizado = await modificarMeuPedido(pedido.id, corpoDaMudanca(pedido, retirada, devolucao))
      aoSalvar(atualizado)
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErroDoServidor(e.message)
      setSalvando(false)
    }
  }

  return (
    // Esc ou o "x" fecham sem mudar nada; enquanto salva, não fecha
    <Folha titulo="Mudar as datas" aoFechar={aoFechar} fechavel={!salvando} botaoFechar className="ac-mudar-datas">
      <p className="ac-mudar-datas-pedido">
        {nome} · Pedido nº {pedido.id}
      </p>
      <form onSubmit={salvar} noValidate>
        {['retirada', 'devolucao'].map((qual) => (
          <fieldset key={qual} disabled={salvando}>
            <legend>{qual === 'retirada' ? 'Retirada' : 'Devolução'}</legend>
            <div className="ac-folha-par">
              <Campo
                rotulo="Dia"
                type="date"
                min={qual === 'retirada' ? hoje : valores.retirada.dia || hoje}
                max={qual === 'retirada' ? separarData(limiteDaRetirada(agora)).dia : undefined}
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

        {problema ? (
          <p className="ac-folha-erro" role="alert">
            <Icone nome="alerta" tamanho={16} />
            {problema}
          </p>
        ) : (
          <div className="ac-mudar-datas-total" aria-live="polite">
            {!mudou && (
              <p className="ac-mudar-datas-dica">
                Hoje o pedido está em {formatarPreco(pedido.valorTotal)} ({textoDiarias(pedido.quantidadeDiarias)}). Mude o dia ou a hora para ver o novo total.
              </p>
            )}
            {mudou && !cotacaoAtual && <p className="ac-mudar-datas-dica">Calculando o novo total…</p>}
            {cotacaoAtual && cotacaoAtual.falhou && (
              <p className="ac-mudar-datas-dica">
                Não deu para calcular o novo total agora. Você pode salvar assim mesmo: o valor final é confirmado
                pela locadora.
              </p>
            )}
            {cotacaoAtual && cotacaoAtual.total && (
              <dl className="ac-mudar-datas-valores">
                <div>
                  <dt>Novo total</dt>
                  <dd className="ac-mudar-datas-novo">{formatarPreco(cotacaoAtual.total.valorTotal)}</dd>
                </div>
                <div>
                  <dt>{textoDiarias(cotacaoAtual.total.quantidadeDiarias)}</dt>
                  <dd>antes {formatarPreco(pedido.valorTotal)}</dd>
                </div>
              </dl>
            )}
          </div>
        )}

        {erroDoServidor && (
          <Aviso tom="atencao" icone="alerta" titulo="Não deu para mudar as datas." role="alert" className="ac-mudar-datas-erro">
            <p>{erroDoServidor}</p>
            <p>Seu pedido continua com as datas de antes.</p>
          </Aviso>
        )}

        <Botao type="submit" bloco disabled={salvando || !mudou || Boolean(problema)}>
          {salvando ? 'Salvando…' : 'Salvar novas datas'}
        </Botao>
      </form>
    </Folha>
  )
}

export default MudarDatas
