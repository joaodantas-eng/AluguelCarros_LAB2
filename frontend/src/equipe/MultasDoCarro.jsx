import { useEffect, useState } from 'react'
import { useOutletContext } from 'react-router-dom'
import { multasDoCarro, mudarSituacaoMulta, registrarMulta, ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Campo from '../ui/Campo'
import Icone from '../ui/Icone'
import { formatarPreco } from '../utils/dinheiro'
import { formatarDataHora } from '../utils/formatar'
import { SITUACOES_MULTA, corpoDaMulta, textoDoPedidoDaMulta } from '../utils/manutencao'
import { linkWhatsApp, mensagemMulta } from '../utils/whatsapp'

const VAZIO = { dataInfracao: '', descricao: '', valor: '' }

// "Multas" de um carro já salvo. O site acha sozinho o aluguel em que o carro estava com um cliente na hora da
// infração; a equipe avisa o cliente pelo WhatsApp (o cliente não vê as multas no site). automovelId vazio é carro novo.
function MultasDoCarro({ automovelId }) {
  const { configuracoes } = useOutletContext() || {}
  const [multas, setMultas] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [nova, setNova] = useState(VAZIO)
  const [salvando, setSalvando] = useState(false)
  const [erro, setErro] = useState('')
  const [mudando, setMudando] = useState(null)

  useEffect(() => {
    if (!automovelId) return undefined
    let ativo = true
    multasDoCarro(automovelId)
      .then((lista) => ativo && setMultas(lista))
      .catch((e) => ativo && !ehSessaoVencida(e) && setErro(e.message))
      .finally(() => ativo && setCarregando(false))
    return () => {
      ativo = false
    }
  }, [automovelId])

  if (!automovelId) {
    return (
      <section className="ac-fotos" aria-labelledby="titulo-multas">
        <h3 className="ac-form-secao" id="titulo-multas">Multas</h3>
        <p className="ac-suave ac-texto-sm">Salve o carro para registrar multas</p>
      </section>
    )
  }

  function alterar(campo, valor) {
    setNova((atual) => ({ ...atual, [campo]: valor }))
  }

  async function registrar(evento) {
    evento.preventDefault()
    const corpo = corpoDaMulta(nova)
    if (!(corpo.valor > 0)) {
      setErro('Informe o valor da multa em reais, como 195,23 ou 1.234,56.')
      return
    }
    setSalvando(true)
    setErro('')
    try {
      const criada = await registrarMulta(automovelId, corpo)
      setMultas((atuais) =>
        [...atuais, criada].sort((a, b) => b.dataInfracao.localeCompare(a.dataInfracao) || b.id - a.id),
      )
      setNova(VAZIO)
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErro(e.message)
    } finally {
      setSalvando(false)
    }
  }

  async function mudarSituacao(multa, situacao) {
    setMudando(multa.id)
    setErro('')
    try {
      const atualizada = await mudarSituacaoMulta(automovelId, multa.id, situacao)
      setMultas((atuais) => atuais.map((m) => (m.id === atualizada.id ? atualizada : m)))
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErro(e.message)
    } finally {
      setMudando(null)
    }
  }

  return (
    <section className="ac-fotos" aria-labelledby="titulo-multas">
      <h3 className="ac-form-secao" id="titulo-multas">Multas</h3>
      <p className="ac-suave ac-texto-sm">
        O site acha o aluguel em que o carro estava com um cliente na hora da infração. O cliente não vê as multas no
        site: avise pelo WhatsApp.
      </p>

      {erro && (
        <Aviso tom="atencao" icone="alerta" titulo="Não deu para mudar as multas." role="alert">
          {erro}
        </Aviso>
      )}

      {carregando ? (
        <p className="ac-suave ac-texto-sm">Carregando multas…</p>
      ) : (
        multas.length > 0 && (
          <ul className="ac-bloqueios">
            {multas.map((m) => (
              <li className="ac-bloqueio" key={m.id}>
                <div>
                  <strong>
                    {m.descricao} · {formatarPreco(m.valor)}
                  </strong>
                  <span className="ac-suave ac-texto-sm">{formatarDataHora(m.dataInfracao)}</span>
                  <span className="ac-texto-sm">{textoDoPedidoDaMulta(m)}</span>
                </div>
                <div className="ac-equipe-acoes">
                  <Campo
                    como="select"
                    rotulo="Situação"
                    value={m.situacao}
                    disabled={mudando === m.id}
                    onChange={(e) => mudarSituacao(m, e.target.value)}
                  >
                    {SITUACOES_MULTA.map(([valor, texto]) => (
                      <option key={valor} value={valor}>
                        {texto}
                      </option>
                    ))}
                  </Campo>
                  {m.pedidoId && m.clienteCelular && (
                    <Botao
                      como="a"
                      variante="secundario"
                      className="ac-botao-compacto"
                      href={linkWhatsApp(m.clienteCelular, mensagemMulta(m, configuracoes))}
                      target="_blank"
                      rel="noopener noreferrer"
                    >
                      <Icone nome="whatsapp" tamanho={18} />
                      Avisar pelo WhatsApp
                    </Botao>
                  )}
                </div>
              </li>
            ))}
          </ul>
        )
      )}

      <form className="ac-bloqueio-form" onSubmit={registrar}>
        <div className="ac-form-grade">
          <Campo
            rotulo="Data e hora da infração"
            type="datetime-local"
            value={nova.dataInfracao}
            onChange={(e) => alterar('dataInfracao', e.target.value)}
            required
          />
          <Campo
            rotulo="Valor (R$)"
            inputMode="decimal"
            placeholder="Ex.: 1.234,56"
            value={nova.valor}
            onChange={(e) => alterar('valor', e.target.value)}
            required
          />
        </div>
        <Campo
          rotulo="Descrição"
          value={nova.descricao}
          onChange={(e) => alterar('descricao', e.target.value)}
          placeholder="Ex.: Excesso de velocidade"
          maxLength={120}
          required
        />
        <Botao type="submit" variante="secundario" className="ac-botao-compacto" disabled={salvando}>
          {salvando ? 'Registrando…' : 'Registrar multa'}
        </Botao>
      </form>
    </section>
  )
}

export default MultasDoCarro
