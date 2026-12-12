import { useEffect, useState } from 'react'
import { Link, useOutletContext, useSearchParams } from 'react-router-dom'
import {
  pedidosDaLocadora,
  avaliarPedido,
  marcarRetirada,
  marcarDevolucao,
  cancelarPedidoAprovado,
  marcarPagamento,
  marcarPagamentoDosExtras,
  previaDaDevolucao,
  ehSessaoVencida,
} from '../../services/api'
import DetalhesPedido from '../../components/DetalhesPedido'
import Paginacao from '../Paginacao'
import Aviso from '../../ui/Aviso'
import Botao from '../../ui/Botao'
import Campo, { Busca, CaixaMarcar } from '../../ui/Campo'
import Chip, { Chips } from '../../ui/Chip'
import ContratoDoPedido from '../ContratoDoPedido'
import PrimeirosPassos from '../PrimeirosPassos'
import { retiradaLiberada } from '../../utils/contrato'
import { rotuloData } from '../../utils/datas'
import { acaoDePagamento, acaoDosExtras } from '../../utils/pagamento'
import {
  NIVEIS_COMBUSTIVEL,
  camposDaDevolucao,
  corpoDaDevolucao,
  corpoDaPrevia,
  corpoDaRetirada,
  erroDoKm,
  linhasDaPrevia,
  nomeDoNivel,
  perguntaDosExtras,
  textoDaDevolucao,
} from '../../utils/extras'
import {
  acoesDoPedido,
  corpoDaAvaliacao,
  filtroInicialDosPedidos,
  mostraLembrete,
  mostrarAprovarCliente,
  numeroDaBusca,
  filtroParaBuscaDoEndereco,
  podeCorrigirDevolucao,
} from '../../utils/equipe'
import { avisoDaFrota } from '../../utils/manutencao'
import { linkWhatsApp, mensagemLembrete } from '../../utils/whatsapp'
import Icone from '../../ui/Icone'
import useHoje from '../../ui/useHoje'

// valor enviado ao servidor, texto do chip
const FILTROS = [
  ['EM_ANALISE', 'Em análise'],
  ['APROVADO', 'Aprovados'],
  ['RETIRADO', 'Retirados'],
  ['DEVOLVIDO', 'Devolvidos'],
  ['REPROVADO', 'Reprovados'],
  ['CANCELADO', 'Cancelados'],
  ['', 'Todos'],
]

// Os três números do painel do dia; cada um filtra a lista (o filtro "dia:..." vai ao servidor como dia=...)
const PAINEL = [
  ['retiradasHoje', 'Retiradas hoje', 'dia:retirada'],
  ['devolucoesHoje', 'Devoluções hoje', 'dia:devolucao'],
  ['esperandoResposta', 'Esperando resposta', 'EM_ANALISE'],
]

// Data e hora de agora no formato do campo datetime-local (hora do computador)
function agoraParaCampo() {
  const agora = new Date()
  agora.setMinutes(agora.getMinutes() - agora.getTimezoneOffset())
  return agora.toISOString().slice(0, 16)
}

// Caixa aberta no cartão para avaliar o pedido: recado, "aprovar também o cliente" e as decisões
function CaixaAvaliar({ pedido, modoAprovacao, configuracoesFalharam, aoTentarDeNovo, ocupado, aoDecidir, aoVoltar }) {
  const [parecer, setParecer] = useState('')
  const [erro, setErro] = useState('')
  const caixaVisivel = mostrarAprovarCliente(modoAprovacao, pedido.situacaoCliente)
  const [aprovarCliente, setAprovarCliente] = useState(true)

  function decidir(aprovado) {
    if (!aprovado && !parecer.trim()) {
      setErro('Escreva o motivo para reprovar o pedido.')
      return
    }
    setErro('')
    aoDecidir(corpoDaAvaliacao(aprovado, parecer, caixaVisivel, aprovarCliente))
  }

  return (
    <div className="ac-equipe-caixa">
      <Campo
        como="textarea"
        rotulo="Recado para o cliente"
        dica="Obrigatório para reprovar. O cliente vê este texto em Meus aluguéis."
        erro={erro}
        rows={3}
        maxLength={500}
        value={parecer}
        onChange={(e) => setParecer(e.target.value)}
      />
      {caixaVisivel && (
        <CaixaMarcar checked={aprovarCliente} onChange={(e) => setAprovarCliente(e.target.checked)}>
          Aprovar também o cliente para os próximos pedidos
        </CaixaMarcar>
      )}
      {configuracoesFalharam && (
        <p className="ac-campo-dica" role="alert">
          Não foi possível carregar as configurações. Só o pedido será aprovado.{' '}
          <Botao variante="secundario" className="ac-botao-compacto" onClick={aoTentarDeNovo}>
            Tentar de novo
          </Botao>
        </p>
      )}
      <div className="ac-equipe-acoes">
        <Botao className="ac-botao-compacto" disabled={ocupado} onClick={() => decidir(true)}>
          Aprovar
        </Botao>
        <Botao variante="perigo" className="ac-botao-compacto" disabled={ocupado} onClick={() => decidir(false)}>
          Reprovar
        </Botao>
        <Botao variante="secundario" className="ac-botao-compacto" disabled={ocupado} onClick={aoVoltar}>
          Voltar
        </Botao>
      </div>
    </div>
  )
}

// Km do painel e nível de combustível (os dois opcionais), na retirada e na devolução.
// dicaKm e dicaCombustivel lembram, na devolução, o que foi anotado na retirada.
function CamposKmECombustivel({ km, combustivel, erroKm, dicaKm, dicaCombustivel, aoMudarKm, aoMudarCombustivel }) {
  return (
    <>
      <Campo
        rotulo="Km do painel (opcional)"
        dica={dicaKm}
        erro={erroKm}
        inputMode="numeric"
        autoComplete="off"
        maxLength={7}
        value={km}
        onChange={(e) => aoMudarKm(e.target.value)}
      />
      <Campo como="select" rotulo="Combustível (opcional)" dica={dicaCombustivel} value={combustivel} onChange={(e) => aoMudarCombustivel(e.target.value)}>
        <option value="">Não informar</option>
        {NIVEIS_COMBUSTIVEL.map((nivel) => (
          <option key={nivel.codigo} value={nivel.codigo}>
            {nivel.nome}
          </option>
        ))}
      </Campo>
    </>
  )
}

// Caixa para registrar a retirada: confirmação, km do painel e combustível
function CaixaRetirar({ pedido, ocupado, aoConfirmar, aoVoltar }) {
  const [km, setKm] = useState('')
  const [combustivel, setCombustivel] = useState('')
  const [erroKm, setErroKm] = useState('')
  return (
    <form
      className="ac-equipe-caixa"
      onSubmit={(evento) => {
        evento.preventDefault()
        const erro = erroDoKm(km, null)
        setErroKm(erro)
        if (!erro) aoConfirmar(corpoDaRetirada(km, combustivel))
      }}
    >
      <Aviso tom="atencao" icone="alerta" titulo="O cliente está retirando o carro agora?">
        {'A retirada estava marcada para ' + rotuloData(pedido.retirada) + '.'}
      </Aviso>
      <CamposKmECombustivel
        km={km}
        combustivel={combustivel}
        erroKm={erroKm}
        dicaKm="Anote para calcular o km rodado na devolução."
        aoMudarKm={setKm}
        aoMudarCombustivel={setCombustivel}
      />
      <div className="ac-equipe-acoes">
        <Botao type="submit" className="ac-botao-compacto" disabled={ocupado}>
          Sim, marcar retirada
        </Botao>
        <Botao variante="secundario" className="ac-botao-compacto" disabled={ocupado} onClick={aoVoltar}>
          Voltar
        </Botao>
      </div>
    </form>
  )
}

// Prévia da devolução, pedida ao back (o mesmo cálculo da devolução, sem gravar) um pouco depois de a pessoa
// parar de digitar. corpo nulo = ainda não dá para calcular (falta a data ou o km está errado).
const ESPERA_DA_PREVIA = 400

function usePrevia(pedidoId, corpo) {
  const chave = corpo ? JSON.stringify(corpo) : null
  const [previa, setPrevia] = useState({ chave: null, dados: null, erro: '' })
  useEffect(() => {
    if (!chave) return undefined
    const busca = { ativa: true }
    const espera = setTimeout(() => {
      previaDaDevolucao(pedidoId, JSON.parse(chave))
        .then((dados) => busca.ativa && setPrevia({ chave, dados, erro: '' }))
        .catch((e) => busca.ativa && !ehSessaoVencida(e) && setPrevia({ chave, dados: null, erro: e.message }))
    }, ESPERA_DA_PREVIA)
    return () => {
      busca.ativa = false
      clearTimeout(espera)
    }
  }, [pedidoId, chave])
  if (!chave) return null
  return previa.chave === chave ? previa : { chave, dados: null, erro: '', calculando: true }
}

// O que a prévia mostra: "Km rodado: 520 km", os extras e o total deles (ou o erro, ou "Calculando...")
function ResumoDaPrevia({ previa }) {
  if (!previa) return null
  return (
    <div className="ac-previa-devolucao" aria-live="polite">
      {previa.calculando && <p className="ac-suave ac-texto-sm">Calculando os extras...</p>}
      {previa.erro && <p className="ac-campo-erro">{previa.erro}</p>}
      {previa.dados && (
        <ul className="ac-previa-linhas">
          {linhasDaPrevia(previa.dados).map((linha) => (
            <li key={linha}>{linha}</li>
          ))}
        </ul>
      )}
    </div>
  )
}

// Caixa para registrar a devolução: dia e hora em que o carro voltou, km do painel e combustível, com a prévia
// do km rodado e dos extras. Com extras, pede uma segunda confirmação. corrigindo = o dono corrigindo uma
// devolução já registrada (os campos começam com o que foi gravado).
function CaixaDevolver({ pedido, corrigindo = false, ocupado, aoConfirmar, aoVoltar }) {
  const [campos] = useState(() => camposDaDevolucao(pedido, corrigindo))
  const [quando, setQuando] = useState(() => campos.quando || agoraParaCampo())
  const [km, setKm] = useState(campos.km)
  const [combustivel, setCombustivel] = useState(campos.combustivel)
  const [erroKm, setErroKm] = useState('')
  const [conferindo, setConferindo] = useState(false)
  const [confirmacao, setConfirmacao] = useState(null) // { corpo, pergunta, linhas }
  const kmRetirada = pedido.kmRetirada ?? null
  const previa = usePrevia(pedido.id, corpoDaPrevia(quando, km, combustivel, kmRetirada))
  const botao = corrigindo ? 'Salvar correção' : 'Confirmar devolução'

  // Antes de gravar, confere os extras com uma prévia nova (a da tela pode estar atrasada)
  async function enviar(evento) {
    evento.preventDefault()
    const erro = erroDoKm(km, kmRetirada)
    setErroKm(erro)
    if (erro) return
    const corpo = corpoDaDevolucao(quando, km, combustivel)
    setConferindo(true)
    try {
      const dados = await previaDaDevolucao(pedido.id, corpo)
      const pergunta = perguntaDosExtras(dados)
      if (pergunta) {
        setConfirmacao({ corpo, pergunta, linhas: linhasDaPrevia(dados) })
        return
      }
    } catch (e) {
      // Sessão vencida: a pessoa já está indo para a tela de entrada
      if (ehSessaoVencida(e)) return
      // Outro erro: a devolução de verdade responde com o mesmo erro, mostrado no cartão
    } finally {
      setConferindo(false)
    }
    aoConfirmar(corpo)
  }

  if (confirmacao) {
    return (
      <div className="ac-equipe-caixa">
        <Aviso tom="atencao" icone="alerta" titulo={confirmacao.pergunta}>
          <ul className="ac-previa-linhas">
            {confirmacao.linhas.map((linha) => (
              <li key={linha}>{linha}</li>
            ))}
          </ul>
          <div className="ac-aviso-acao ac-aviso-acoes">
            <Botao className="ac-botao-compacto" disabled={ocupado} onClick={() => aoConfirmar(confirmacao.corpo)}>
              {corrigindo ? 'Sim, salvar correção' : 'Sim, confirmar devolução'}
            </Botao>
            <Botao variante="secundario" className="ac-botao-compacto" disabled={ocupado} onClick={() => setConfirmacao(null)}>
              Voltar e conferir
            </Botao>
          </div>
        </Aviso>
      </div>
    )
  }

  return (
    <form className="ac-equipe-caixa" onSubmit={enviar}>
      {corrigindo && (
        <Aviso tom="atencao" icone="alerta" titulo={'Corrigir a devolução do pedido nº ' + pedido.id}>
          Os extras são calculados de novo com as regras gravadas neste pedido.
        </Aviso>
      )}
      <Campo
        rotulo="Quando o carro voltou (dia e hora)"
        type="datetime-local"
        value={quando}
        onChange={(e) => setQuando(e.target.value)}
        required
      />
      <CamposKmECombustivel
        km={km}
        combustivel={combustivel}
        erroKm={erroKm}
        dicaKm={kmRetirada !== null ? 'Na retirada: ' + kmRetirada.toLocaleString('pt-BR') + ' km' : undefined}
        dicaCombustivel={pedido.combustivelRetirada ? 'Na retirada: ' + nomeDoNivel(pedido.combustivelRetirada) : undefined}
        aoMudarKm={setKm}
        aoMudarCombustivel={setCombustivel}
      />
      <ResumoDaPrevia previa={previa} />
      <div className="ac-equipe-acoes">
        <Botao type="submit" className="ac-botao-compacto" disabled={ocupado || conferindo}>
          {botao}
        </Botao>
        <Botao variante="secundario" className="ac-botao-compacto" disabled={ocupado || conferindo} onClick={aoVoltar}>
          Voltar
        </Botao>
      </div>
    </form>
  )
}

// Confirmação no próprio cartão (pagamento e cancelamento), no lugar do confirm() do navegador
function Confirmar({ titulo, texto, botao, perigo, ocupado, aoConfirmar, aoVoltar }) {
  return (
    <Aviso tom="atencao" icone="alerta" titulo={titulo}>
      {texto}
      <div className="ac-aviso-acao ac-aviso-acoes">
        <Botao variante={perigo ? 'perigo' : 'primario'} className="ac-botao-compacto" disabled={ocupado} onClick={aoConfirmar}>
          {botao}
        </Botao>
        <Botao variante="secundario" className="ac-botao-compacto" disabled={ocupado} onClick={aoVoltar}>
          Voltar
        </Botao>
      </div>
    </Aviso>
  )
}

// Página da EQUIPE: avaliar pedidos, marcar retirada e devolução, cancelar aprovados
function Pedidos() {
  const { configuracoes, sessao, resumo, atualizarResumo, recarregarConfiguracoes } = useOutletContext()
  const hoje = useHoje() // troca na virada do dia: a lista e o resumo do painel são buscados de novo
  const perfil = sessao ? sessao.perfil : null
  const modoAprovacao = configuracoes ? configuracoes.modoAprovacao : null
  // ?busca=42 (a agenda abre a tela assim) já chega filtrado pelo número do pedido
  const [searchParams, setSearchParams] = useSearchParams()
  const [filtro, setFiltro] = useState(() => filtroInicialDosPedidos(searchParams.get('busca')))
  const [textoBusca, setTextoBusca] = useState(() => numeroDaBusca(searchParams.get('busca')) || '')
  const [erroBusca, setErroBusca] = useState('')
  const [numeroPagina, setNumeroPagina] = useState(0)
  const [versao, setVersao] = useState(0) // sobe depois de cada ação, para buscar a lista de novo
  const [carga, setCarga] = useState(() => ({ chave: null, pedidos: [], pagina: null, agora: new Date() }))
  const [aviso, setAviso] = useState(null) // { tom: 'ok' | 'atencao', titulo, texto }
  const [ocupado, setOcupado] = useState(false)

  // Qual ação está aberta: { id: 3, tipo: 'avaliar' | 'devolver' | 'corrigir' | 'retirada' | 'pagamento' |
  // 'pagamento-extras' | 'cancelar' }
  const [acao, setAcao] = useState(null)
  const [erroAcao, setErroAcao] = useState('') // erro da ação aberta, mostrado no próprio cartão

  // Se o endereço muda com a tela aberta (um link da agenda para outro pedido, ou o menu Pedidos sem o ?busca=),
  // a busca exibida acompanha
  const buscaDoEndereco = searchParams.get('busca')
  const [buscaVista, setBuscaVista] = useState(buscaDoEndereco)
  if (buscaVista !== buscaDoEndereco) {
    setBuscaVista(buscaDoEndereco)
    const mudanca = filtroParaBuscaDoEndereco(buscaDoEndereco, filtro)
    if (mudanca) {
      setFiltro(mudanca.filtro)
      setTextoBusca(mudanca.texto)
      setErroBusca('')
      setNumeroPagina(0)
      setAviso(null)
      setAcao(null)
      setErroAcao('')
    }
  }
  const chave = filtro + '|' + numeroPagina + '|' + versao

  useEffect(() => {
    let ativo = true
    const dia = filtro.startsWith('dia:') ? filtro.slice(4) : undefined
    const numero = filtro.startsWith('numero:') ? filtro.slice(7) : undefined
    pedidosDaLocadora(dia || numero ? '' : filtro, numeroPagina, dia, numero)
      .then((resposta) => ativo && setCarga({ chave, pedidos: resposta.content, pagina: resposta.page, agora: new Date() }))
      .catch((e) => {
        if (!ativo || ehSessaoVencida(e)) return
        setCarga({ chave, pedidos: [], pagina: null, agora: new Date() })
        setAviso({ tom: 'atencao', titulo: 'Não deu para carregar os pedidos.', texto: e.message })
      })
    return () => {
      ativo = false
    }
  }, [filtro, numeroPagina, chave, hoje])

  // Depois de cada ação (e ao abrir a tela), os números do painel e do menu são buscados de novo
  useEffect(() => {
    atualizarResumo()
  }, [versao, atualizarResumo, hoje])

  const carregando = carga.chave !== chave
  const { pedidos, pagina, agora } = carga

  function trocarFiltro(valor) {
    if (!valor.startsWith('numero:')) {
      setTextoBusca('')
      if (searchParams.has('busca')) setSearchParams({}, { replace: true })
    }
    setErroBusca('')
    setFiltro(valor)
    setNumeroPagina(0)
    setAviso(null) // o aviso de sucesso era do filtro anterior
    setAcao(null)
    setErroAcao('')
  }

  // Executa uma chamada à API e recarrega a lista. O sucesso aparece no alto; o erro, no cartão,
  // com a ação ainda aberta (a pessoa pode estar lá embaixo na lista).
  // texto pode ser uma função da resposta (a devolução mostra os extras calculados)
  async function executar(funcao, titulo, texto) {
    setAviso(null)
    setErroAcao('')
    setOcupado(true)
    try {
      const resposta = await funcao()
      setAviso({ tom: 'ok', titulo, texto: typeof texto === 'function' ? resposta && texto(resposta) : texto })
      setAcao(null)
      setVersao((v) => v + 1)
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErroAcao(e.message)
    } finally {
      setOcupado(false)
    }
  }

  function buscar(evento) {
    evento.preventDefault()
    const numero = numeroDaBusca(textoBusca)
    if (!numero) {
      setErroBusca('Digite só o número do pedido, ex.: 42.')
      return
    }
    setSearchParams({ busca: numero }, { replace: true })
    trocarFiltro('numero:' + numero)
  }

  const avisoDaFrotaTexto = avisoDaFrota(resumo)
  const numeroBuscado = filtro.startsWith('numero:') ? filtro.slice(7) : null

  function avaliar(pedido, corpo) {
    const titulo = corpo.aprovado ? 'Pedido nº ' + pedido.id + ' aprovado.' : 'Pedido nº ' + pedido.id + ' reprovado.'
    const texto = corpo.aprovarCliente ? 'O cliente também foi aprovado para os próximos pedidos.' : undefined
    executar(() => avaliarPedido(pedido.id, corpo), titulo, texto)
  }

  return (
    <main className="ac-equipe-pagina">
      <header className="ac-equipe-cabecalho">
        <h1 className="ac-titulo">Pedidos</h1>
        <p className="ac-suave ac-texto-sm">Aprove ou reprove os pedidos novos e registre a retirada e a devolução dos carros.</p>
      </header>

      {perfil === 'DONO' && <PrimeirosPassos />}

      <section className="ac-painel" aria-label="Painel do dia">
        {PAINEL.map(([campo, texto, valor]) => (
          <button
            key={campo}
            type="button"
            className="ac-painel-item"
            aria-pressed={filtro === valor}
            onClick={() => trocarFiltro(valor)}
          >
            <b className="ac-painel-numero">{resumo ? resumo[campo] : '–'}</b>
            <span>{texto}</span>
          </button>
        ))}
      </section>

      {avisoDaFrotaTexto && (
        <Aviso tom="atencao" icone="alerta" titulo={avisoDaFrotaTexto}>
          <Link to="/equipe/frota">Ver na Frota</Link>
        </Aviso>
      )}

      <form className="ac-pedidos-busca" role="search" onSubmit={buscar} noValidate>
        <Busca
          rotulo="Buscar pelo número do pedido"
          placeholder="Nº do pedido"
          inputMode="numeric"
          value={textoBusca}
          onChange={(e) => {
            setTextoBusca(e.target.value)
            setErroBusca('')
          }}
          aria-invalid={erroBusca ? 'true' : undefined}
        />
        <Botao type="submit" variante="secundario">
          Buscar
        </Botao>
      </form>
      {erroBusca && (
        <p className="ac-campo-erro" role="alert">
          <Icone nome="alerta" tamanho={16} />
          {erroBusca}
        </p>
      )}
      {numeroBuscado && (
        <p className="ac-pedidos-buscado ac-texto-sm">
          Mostrando o pedido nº {numeroBuscado}.{' '}
          <button type="button" className="ac-link" onClick={() => trocarFiltro('EM_ANALISE')}>
            Limpar a busca
          </button>
        </p>
      )}

      <Chips rotulo="Filtrar por status" className="ac-equipe-filtros">
        {FILTROS.map(([valor, texto]) => (
          <Chip key={valor || 'todos'} selecionado={filtro === valor} onClick={() => trocarFiltro(valor)}>
            {texto}
          </Chip>
        ))}
      </Chips>

      {aviso && (
        <Aviso
          tom={aviso.tom}
          icone={aviso.tom === 'ok' ? 'check' : 'alerta'}
          titulo={aviso.titulo}
          role={aviso.tom === 'ok' ? 'status' : 'alert'}
          className="ac-equipe-aviso"
        >
          {aviso.texto}
        </Aviso>
      )}

      {!carregando && pedidos.length === 0 && <div className="ac-vazio">Nenhum pedido aqui.</div>}

      <ul className="ac-equipe-grade" aria-busy={carregando}>
        {pedidos.map((pedido) => {
          const aberta = acao && acao.id === pedido.id ? acao.tipo : null
          const acoes = acoesDoPedido(pedido.status)
          const pagamento = acaoDePagamento(pedido)
          const pagamentoExtras = acaoDosExtras(pedido)
          const corrigivel = podeCorrigirDevolucao(pedido, perfil)
          const fechar = () => {
            setAcao(null)
            setErroAcao('')
          }
          // Locadora que exige contrato: sem as duas assinaturas (ou o balcão), a retirada fica travada
          const faltaContrato = Boolean(pedido.situacaoContrato) && !retiradaLiberada(pedido.situacaoContrato)
          const abrir = (tipo) => {
            setAcao({ id: pedido.id, tipo })
            setAviso(null)
            setErroAcao('')
          }

          return (
            <li className="ac-aluguel" key={pedido.id}>
              <DetalhesPedido pedido={pedido} nomeLocadora={configuracoes && configuracoes.nome} />

              <ContratoDoPedido
                pedido={pedido}
                aoConcluir={(titulo) => {
                  setAviso({ tom: 'ok', titulo })
                  setVersao((v) => v + 1)
                }}
              />

              {!aberta && mostraLembrete(pedido, agora) && (
                <div className="ac-equipe-acoes ac-equipe-acoes-cartao">
                  <Botao
                    como="a"
                    variante="secundario"
                    className="ac-botao-compacto"
                    href={linkWhatsApp(pedido.clienteCelular, mensagemLembrete(pedido, configuracoes))}
                    target="_blank"
                    rel="noopener noreferrer"
                  >
                    <Icone nome="whatsapp" tamanho={18} />
                    Lembrar pelo WhatsApp
                  </Botao>
                </div>
              )}

              {!aberta && (pagamento || pagamentoExtras || corrigivel) && (
                <div className="ac-equipe-acoes ac-equipe-acoes-cartao">
                  {pagamento && (
                    <Botao variante="secundario" className="ac-botao-compacto" onClick={() => abrir('pagamento')}>
                      {pagamento.botao}
                    </Botao>
                  )}
                  {pagamentoExtras && (
                    <Botao variante="secundario" className="ac-botao-compacto" onClick={() => abrir('pagamento-extras')}>
                      {pagamentoExtras.botao}
                    </Botao>
                  )}
                  {corrigivel && (
                    <Botao variante="secundario" className="ac-botao-compacto" onClick={() => abrir('corrigir')}>
                      Corrigir devolução
                    </Botao>
                  )}
                </div>
              )}

              {!aberta && acoes.length > 0 && (
                <div className="ac-equipe-acoes ac-equipe-acoes-cartao">
                  {acoes.includes('avaliar') && (
                    <Botao className="ac-botao-compacto" onClick={() => abrir('avaliar')}>
                      Avaliar
                    </Botao>
                  )}
                  {acoes.includes('retirada') && (
                    <Botao
                      className="ac-botao-compacto"
                      disabled={faltaContrato}
                      aria-describedby={faltaContrato ? 'sem-contrato-' + pedido.id : undefined}
                      onClick={() => abrir('retirada')}
                    >
                      Marcar retirada
                    </Botao>
                  )}
                  {acoes.includes('cancelar') && (
                    <Botao variante="perigo" className="ac-botao-compacto" onClick={() => abrir('cancelar')}>
                      Cancelar
                    </Botao>
                  )}
                  {acoes.includes('devolver') && (
                    <Botao className="ac-botao-compacto" onClick={() => abrir('devolver')}>
                      Registrar devolução
                    </Botao>
                  )}
                  {acoes.includes('vistoria') && (
                    <Botao como={Link} variante="secundario" className="ac-botao-compacto" to={'/equipe/pedidos/' + pedido.id + '/vistoria'}>
                      <Icone nome="documento" tamanho={18} />
                      Vistoria
                    </Botao>
                  )}
                </div>
              )}

              {!aberta && acoes.includes('retirada') && faltaContrato && (
                <p className="ac-campo-dica ac-equipe-dica" id={'sem-contrato-' + pedido.id}>
                  Falta o contrato assinado pelas duas partes
                </p>
              )}

              {aberta === 'avaliar' && (
                <CaixaAvaliar
                  pedido={pedido}
                  modoAprovacao={modoAprovacao}
                  configuracoesFalharam={!configuracoes}
                  aoTentarDeNovo={recarregarConfiguracoes}
                  ocupado={ocupado}
                  aoDecidir={(corpo) => avaliar(pedido, corpo)}
                  aoVoltar={fechar}
                />
              )}

              {aberta === 'devolver' && (
                <CaixaDevolver
                  pedido={pedido}
                  ocupado={ocupado}
                  aoConfirmar={(corpo) =>
                    executar(() => marcarDevolucao(pedido.id, corpo), 'Devolução do pedido nº ' + pedido.id + ' registrada.', textoDaDevolucao)
                  }
                  aoVoltar={fechar}
                />
              )}

              {aberta === 'corrigir' && (
                <CaixaDevolver
                  pedido={pedido}
                  corrigindo
                  ocupado={ocupado}
                  aoConfirmar={(corpo) =>
                    executar(() => marcarDevolucao(pedido.id, corpo), 'Devolução do pedido nº ' + pedido.id + ' corrigida.', textoDaDevolucao)
                  }
                  aoVoltar={fechar}
                />
              )}

              {aberta === 'retirada' && (
                <CaixaRetirar
                  pedido={pedido}
                  ocupado={ocupado}
                  aoConfirmar={(corpo) => executar(() => marcarRetirada(pedido.id, corpo), 'Retirada registrada.')}
                  aoVoltar={fechar}
                />
              )}

              {aberta === 'pagamento' && pagamento && (
                <div className="ac-equipe-caixa">
                  <Confirmar
                    titulo={pagamento.titulo}
                    texto={pagamento.texto}
                    botao={pagamento.botao}
                    ocupado={ocupado}
                    aoConfirmar={() => executar(() => marcarPagamento(pedido.id, pagamento.pago), pagamento.sucesso)}
                    aoVoltar={fechar}
                  />
                </div>
              )}

              {aberta === 'pagamento-extras' && pagamentoExtras && (
                <div className="ac-equipe-caixa">
                  <Confirmar
                    titulo={pagamentoExtras.titulo}
                    texto={pagamentoExtras.texto}
                    botao={pagamentoExtras.botao}
                    ocupado={ocupado}
                    aoConfirmar={() =>
                      executar(() => marcarPagamentoDosExtras(pedido.id, pagamentoExtras.pago), pagamentoExtras.sucesso)
                    }
                    aoVoltar={fechar}
                  />
                </div>
              )}

              {aberta === 'cancelar' && (
                <div className="ac-equipe-caixa">
                  <Confirmar
                    titulo="Cancelar este pedido aprovado?"
                    texto="O carro volta a ficar livre nessas datas."
                    botao="Sim, cancelar pedido"
                    perigo
                    ocupado={ocupado}
                    aoConfirmar={() => executar(() => cancelarPedidoAprovado(pedido.id), 'Pedido cancelado.')}
                    aoVoltar={fechar}
                  />
                </div>
              )}

              {aberta && erroAcao && (
                <Aviso tom="atencao" icone="alerta" titulo="Não deu para concluir." role="alert" className="ac-equipe-erro">
                  {erroAcao}
                </Aviso>
              )}
            </li>
          )
        })}
      </ul>

      <Paginacao pagina={pagina} aoMudar={setNumeroPagina} />
    </main>
  )
}

export default Pedidos
