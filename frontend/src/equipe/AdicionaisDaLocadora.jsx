import { useEffect, useState } from 'react'
import { adicionaisDaLocadora, alterarAdicional, criarAdicional, ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import AvisoFalhaCarga from '../ui/AvisoFalhaCarga'
import Botao from '../ui/Botao'
import Campo from '../ui/Campo'
import {
  adicionalDoFormulario,
  adicionalParaFormulario,
  corpoDoAdicional,
  erroDoAdicional,
  MAXIMO_ADICIONAIS,
  OPCOES_COBRANCA,
  podeCriarAdicional,
  rotuloDoAdicional,
} from '../utils/adicionais'

const VAZIO = { nome: '', valor: '', cobranca: 'POR_DIA', ativo: true }

// Formulário de um adicional (novo ou em edição). idBase separa os rádios de cobrança de cada formulário.
function FormularioAdicional({ idBase, inicial, rotuloSalvar, aoSalvar, aoCancelar }) {
  const [dados, setDados] = useState(inicial)
  const [salvando, setSalvando] = useState(false)
  const [erro, setErro] = useState('')

  function alterar(campo, valor) {
    setDados((atual) => ({ ...atual, [campo]: valor }))
  }

  async function salvar(evento) {
    evento.preventDefault()
    const erroLocal = erroDoAdicional(dados)
    if (erroLocal) {
      setErro(erroLocal)
      return
    }
    setSalvando(true)
    setErro('')
    try {
      await aoSalvar(adicionalDoFormulario(dados))
      setDados(inicial)
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErro(e.message)
    } finally {
      setSalvando(false)
    }
  }

  return (
    <form className="ac-bloqueio-form" onSubmit={salvar}>
      <div className="ac-form-grade">
        <Campo
          rotulo="Nome"
          value={dados.nome}
          onChange={(e) => alterar('nome', e.target.value)}
          placeholder="Ex.: Cadeirinha infantil"
          minLength={2}
          maxLength={40}
          required
        />
        <Campo
          rotulo="Valor (R$)"
          inputMode="decimal"
          value={dados.valor}
          onChange={(e) => alterar('valor', e.target.value)}
          placeholder="Ex.: 15,00"
          dica="De R$ 0,01 a R$ 9.999,99."
          required
        />
      </div>
      <fieldset className="ac-modos">
        <legend className="ac-campo-rotulo">Cobrança</legend>
        {OPCOES_COBRANCA.map((opcao) => (
          <label className={'ac-modo' + (dados.cobranca === opcao.codigo ? ' ac-modo-escolhido' : '')} key={opcao.codigo}>
            <input
              type="radio"
              name={idBase + '-cobranca'}
              value={opcao.codigo}
              checked={dados.cobranca === opcao.codigo}
              onChange={() => alterar('cobranca', opcao.codigo)}
            />
            <span>{opcao.nome}</span>
          </label>
        ))}
      </fieldset>
      {erro && (
        <Aviso tom="atencao" icone="alerta" titulo="Não deu para salvar o adicional." role="alert">
          {erro}
        </Aviso>
      )}
      <div className="ac-equipe-acoes">
        <Botao type="submit" variante="secundario" className="ac-botao-compacto" disabled={salvando}>
          {salvando ? 'Salvando…' : rotuloSalvar}
        </Botao>
        {aoCancelar && (
          <Botao variante="secundario" className="ac-botao-compacto" disabled={salvando} onClick={aoCancelar}>
            Cancelar
          </Botao>
        )}
      </div>
    </form>
  )
}

// Seção "Adicionais" da tela Locadora (só o dono): até 10 adicionais que o cliente marca na revisão do pedido.
// Cada mudança é salva na hora, sem o "Salvar" do formulário de cima. Não há exclusão: o adicional é desativado,
// e os pedidos já feitos guardam o adicional como era. aoMudarLista(lista) avisa a tela de cada mudança na lista.
// semTitulo: o título já está no topo da seção recolhível (com o mesmo id).
function AdicionaisDaLocadora({ aoMudarLista, semTitulo = false }) {
  const [adicionais, setAdicionais] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState('')
  const [falhouCarga, setFalhouCarga] = useState(false)
  const [tentativa, setTentativa] = useState(0)
  const [editando, setEditando] = useState(null) // id do adicional em edição
  const [ocupado, setOcupado] = useState(null) // id do adicional que está ativando ou desativando

  useEffect(() => {
    let ativo = true
    adicionaisDaLocadora()
      .then((lista) => {
        if (!ativo) return
        setAdicionais(lista || [])
        setFalhouCarga(false)
      })
      .catch((e) => ativo && !ehSessaoVencida(e) && setFalhouCarga(true))
      .finally(() => ativo && setCarregando(false))
    return () => {
      ativo = false
    }
  }, [tentativa])

  useEffect(() => {
    if (aoMudarLista) aoMudarLista(adicionais)
  }, [adicionais, aoMudarLista])

  function trocar(salvo) {
    setAdicionais((atuais) => atuais.map((a) => (a.id === salvo.id ? salvo : a)))
  }

  async function criar(dados) {
    const criado = await criarAdicional(dados)
    setAdicionais((atuais) => [...atuais, criado])
  }

  async function alterar(id, dados) {
    trocar(await alterarAdicional(id, dados))
    setEditando(null)
  }

  async function mudarAtivo(adicional) {
    setOcupado(adicional.id)
    setErro('')
    try {
      trocar(await alterarAdicional(adicional.id, corpoDoAdicional(adicional, !adicional.ativo)))
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErro(e.message)
    } finally {
      setOcupado(null)
    }
  }

  return (
    <section className="ac-logo-secao" aria-labelledby="titulo-adicionais">
      {!semTitulo && (
        <h2 className="ac-form-secao" id="titulo-adicionais">
          Adicionais
        </h2>
      )}
      <p className="ac-campo-dica">
        Cadeirinha, motorista extra, entrega... O cliente marca os ativos na revisão do pedido e eles entram no total,
        sem o desconto por período. Até {MAXIMO_ADICIONAIS} adicionais, salvos na hora. Os pedidos já feitos não mudam.
      </p>

      {erro && (
        <Aviso tom="atencao" icone="alerta" titulo="Não deu para mudar os adicionais." role="alert">
          {erro}
        </Aviso>
      )}

      {falhouCarga ? (
        <AvisoFalhaCarga
          oque="os adicionais"
          aoTentarDeNovo={() => {
            setCarregando(true)
            setTentativa((n) => n + 1)
          }}
        />
      ) : carregando ? (
        <p className="ac-suave ac-texto-sm">Carregando adicionais…</p>
      ) : (
        adicionais.length > 0 && (
          <ul className="ac-bloqueios">
            {adicionais.map((adicional) =>
              editando === adicional.id ? (
                <li className="ac-bloqueio" key={adicional.id}>
                  <FormularioAdicional
                    idBase={'adicional-' + adicional.id}
                    inicial={adicionalParaFormulario(adicional)}
                    rotuloSalvar="Salvar adicional"
                    aoSalvar={(dados) => alterar(adicional.id, dados)}
                    aoCancelar={() => setEditando(null)}
                  />
                </li>
              ) : (
                <li className="ac-bloqueio" key={adicional.id}>
                  <div>
                    <strong>{rotuloDoAdicional(adicional)}</strong>
                    <span className="ac-suave ac-texto-sm">{adicional.ativo ? 'Ativo' : 'Inativo: o cliente não vê'}</span>
                  </div>
                  <div className="ac-equipe-acoes">
                    <Botao
                      variante="secundario"
                      className="ac-botao-compacto"
                      disabled={ocupado !== null}
                      onClick={() => setEditando(adicional.id)}
                    >
                      Editar
                    </Botao>
                    <Botao
                      variante="secundario"
                      className="ac-botao-compacto"
                      disabled={ocupado !== null}
                      onClick={() => mudarAtivo(adicional)}
                    >
                      {ocupado === adicional.id ? 'Salvando…' : adicional.ativo ? 'Desativar' : 'Reativar'}
                    </Botao>
                  </div>
                </li>
              ),
            )}
          </ul>
        )
      )}

      {!carregando &&
        !falhouCarga &&
        (podeCriarAdicional(adicionais) ? (
          <FormularioAdicional idBase="adicional-novo" inicial={VAZIO} rotuloSalvar="Adicionar" aoSalvar={criar} />
        ) : (
          <p className="ac-suave ac-texto-sm">
            Você já tem {MAXIMO_ADICIONAIS} adicionais. Para oferecer outro, edite um que não usa mais.
          </p>
        ))}
    </section>
  )
}

export default AdicionaisDaLocadora
