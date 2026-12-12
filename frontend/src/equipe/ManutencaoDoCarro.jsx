import { useEffect, useState } from 'react'
import { apagarLembrete, concluirLembrete, criarLembrete, manutencaoDoCarro, ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Campo from '../ui/Campo'
import Icone from '../ui/Icone'
import useHoje from '../ui/useHoje'
import {
  TIPOS_MANUTENCAO,
  corpoDoLembrete,
  estaVencendo,
  nomeDoLembrete,
  ordenarLembretes,
  textosDoVencimento,
} from '../utils/manutencao'
import { diaLocal } from '../utils/datas'
import Confirmar from './Confirmar'

const VAZIO = { tipo: 'TROCA_OLEO', descricao: '', dataLimite: '', kmLimite: '' }

// "Manutenção" de um carro já salvo: lembretes de troca de óleo, revisão, licenciamento... com data limite e/ou
// km limite. O km atual é o maior km de retirada ou de devolução dos pedidos do carro. automovelId vazio é carro novo.
function ManutencaoDoCarro({ automovelId }) {
  const [lembretes, setLembretes] = useState([])
  const [kmAtual, setKmAtual] = useState(null)
  const [carregando, setCarregando] = useState(true)
  const [novo, setNovo] = useState(VAZIO)
  const [salvando, setSalvando] = useState(false)
  const [erro, setErro] = useState('')
  const [ocupado, setOcupado] = useState(false)
  const [apagando, setApagando] = useState(null)
  const hoje = diaLocal(useHoje()) // acompanha a virada do dia

  useEffect(() => {
    if (!automovelId) return undefined
    let ativo = true
    manutencaoDoCarro(automovelId)
      .then((dados) => {
        if (!ativo) return
        setKmAtual(dados.kmAtual ?? null)
        setLembretes(ordenarLembretes(dados.lembretes))
      })
      .catch((e) => ativo && !ehSessaoVencida(e) && setErro(e.message))
      .finally(() => ativo && setCarregando(false))
    return () => {
      ativo = false
    }
  }, [automovelId])

  if (!automovelId) {
    return (
      <section className="ac-fotos" aria-labelledby="titulo-manutencao">
        <h3 className="ac-form-secao" id="titulo-manutencao">Manutenção</h3>
        <p className="ac-suave ac-texto-sm">Salve o carro para criar lembretes de manutenção</p>
      </section>
    )
  }

  function alterar(campo, valor) {
    setNovo((atual) => ({ ...atual, [campo]: valor }))
  }

  async function criar(evento) {
    evento.preventDefault()
    if (!novo.dataLimite && String(novo.kmLimite).trim() === '') {
      setErro('Informe a data limite ou o km limite')
      return
    }
    setSalvando(true)
    setErro('')
    try {
      const criado = await criarLembrete(automovelId, corpoDoLembrete(novo))
      setLembretes((atuais) => ordenarLembretes([...atuais, criado]))
      setNovo(VAZIO)
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErro(e.message)
    } finally {
      setSalvando(false)
    }
  }

  async function concluir(lembrete) {
    setOcupado(true)
    setErro('')
    try {
      const concluido = await concluirLembrete(automovelId, lembrete.id)
      setLembretes((atuais) => ordenarLembretes(atuais.map((l) => (l.id === concluido.id ? concluido : l))))
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErro(e.message)
    } finally {
      setOcupado(false)
    }
  }

  async function apagar() {
    setOcupado(true)
    setErro('')
    try {
      await apagarLembrete(automovelId, apagando.id)
      setLembretes((atuais) => atuais.filter((l) => l.id !== apagando.id))
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErro(e.message)
    } finally {
      setOcupado(false)
      setApagando(null)
    }
  }

  return (
    <section className="ac-fotos" aria-labelledby="titulo-manutencao">
      <h3 className="ac-form-secao" id="titulo-manutencao">Manutenção</h3>
      <p className="ac-suave ac-texto-sm">
        {kmAtual == null
          ? 'Km atual desconhecido: ele vem do km anotado na retirada e na devolução dos pedidos.'
          : 'Km atual: ' + Number(kmAtual).toLocaleString('pt-BR') + ' (do último km anotado num pedido).'}{' '}
        O lembrete avisa 15 dias ou 500 km antes.
      </p>

      {erro && (
        <Aviso tom="atencao" icone="alerta" titulo="Não deu para mudar os lembretes." role="alert">
          {erro}
        </Aviso>
      )}

      {carregando ? (
        <p className="ac-suave ac-texto-sm">Carregando lembretes…</p>
      ) : (
        lembretes.length > 0 && (
          <ul className="ac-bloqueios">
            {lembretes.map((l) => {
              const vencendo = estaVencendo(l, hoje, kmAtual)
              return (
                <li className="ac-bloqueio" key={l.id}>
                  <div>
                    <strong>{nomeDoLembrete(l)}</strong>
                    {vencendo ? (
                      <span className="ac-status ac-status-ocupado ac-texto-sm">
                        <Icone nome="alerta" tamanho={16} />
                        {textosDoVencimento(l, hoje, kmAtual).join(' · ')}
                      </span>
                    ) : (
                      <span className="ac-suave ac-texto-sm">{textosDoVencimento(l, hoje, kmAtual).join(' · ')}</span>
                    )}
                  </div>
                  <div className="ac-equipe-acoes">
                    {!l.concluidoEm && (
                      <Botao
                        variante="secundario"
                        className="ac-botao-compacto"
                        disabled={ocupado}
                        onClick={() => concluir(l)}
                      >
                        Concluir
                      </Botao>
                    )}
                    <Botao
                      variante="secundario"
                      className="ac-botao-compacto"
                      disabled={ocupado}
                      onClick={() => setApagando(l)}
                    >
                      Apagar
                    </Botao>
                  </div>
                </li>
              )
            })}
          </ul>
        )
      )}

      <form className="ac-bloqueio-form" onSubmit={criar}>
        <div className="ac-form-grade">
          <Campo como="select" rotulo="Tipo" value={novo.tipo} onChange={(e) => alterar('tipo', e.target.value)}>
            {TIPOS_MANUTENCAO.map(([valor, texto]) => (
              <option key={valor} value={valor}>
                {texto}
              </option>
            ))}
          </Campo>
          <Campo
            rotulo="Descrição (opcional)"
            value={novo.descricao}
            onChange={(e) => alterar('descricao', e.target.value)}
            placeholder="Ex.: Óleo 5W30"
            maxLength={80}
          />
          <Campo
            rotulo="Data limite"
            type="date"
            value={novo.dataLimite}
            onChange={(e) => alterar('dataLimite', e.target.value)}
          />
          <Campo
            rotulo="Km limite"
            type="number"
            inputMode="numeric"
            min={1}
            step={1}
            value={novo.kmLimite}
            onChange={(e) => alterar('kmLimite', e.target.value)}
            dica="Preencha a data, o km ou os dois"
          />
        </div>
        <Botao type="submit" variante="secundario" className="ac-botao-compacto" disabled={salvando}>
          {salvando ? 'Criando…' : 'Criar lembrete'}
        </Botao>
      </form>

      {apagando && (
        <Confirmar
          titulo="Apagar este lembrete?"
          texto={nomeDoLembrete(apagando) + ' sai da lista. Isso não pode ser desfeito.'}
          rotulo="Apagar lembrete"
          rotuloOcupado="Apagando…"
          ocupado={ocupado}
          aoConfirmar={apagar}
          aoFechar={() => setApagando(null)}
        />
      )}
    </section>
  )
}

export default ManutencaoDoCarro
