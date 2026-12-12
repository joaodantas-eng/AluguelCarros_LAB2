import { useEffect, useLayoutEffect, useRef, useState } from 'react'
import { Link, useOutletContext, useSearchParams } from 'react-router-dom'
import {
  pedidosDaLocadora,
  avaliarPedido,
  marcarRetirada,
  marcarDevolucao,
  cancelarPedidoAprovado,
  marcarPagamento,
  marcarPagamentoDosExtras,
  ehSessaoVencida,
} from '../../services/api'
import DetalhesPedido from '../../components/DetalhesPedido'
import Paginacao from '../Paginacao'
import ContratoDoPedido from '../ContratoDoPedido'
import PrimeirosPassos from '../PrimeirosPassos'
import Aviso from '../../ui/Aviso'
import Botao from '../../ui/Botao'
import { Busca } from '../../ui/Campo'
import Chip, { Chips } from '../../ui/Chip'
import Icone from '../../ui/Icone'
import useCarga from '../../ui/useCarga'
import useHoje from '../../ui/useHoje'
import { retiradaLiberada } from '../../utils/contrato'
import { acaoDePagamento, acaoDosExtras } from '../../utils/pagamento'
import { textoDaDevolucao } from '../../utils/extras'
import {
  acoesDoPedido,
  filtroInicialDosPedidos,
  mostraLembrete,
  numeroDaBusca,
  filtroParaBuscaDoEndereco,
  podeCorrigirDevolucao,
} from '../../utils/equipe'
import { avisoDaFrota } from '../../utils/manutencao'
import { linkWhatsApp, mensagemLembrete } from '../../utils/whatsapp'
import CaixaAvaliar from './CaixaAvaliar'
import CaixaDevolver from './CaixaDevolver'
import CaixaRetirar from './CaixaRetirar'
import ConfirmarNoCartao from './ConfirmarNoCartao'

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
  const carga = useCarga(
    () => {
      const dia = filtro.startsWith('dia:') ? filtro.slice(4) : undefined
      const numero = filtro.startsWith('numero:') ? filtro.slice(7) : undefined
      // agora: a hora da resposta, para o lembrete pelo WhatsApp contar os dias até a retirada
      return pedidosDaLocadora(dia || numero ? '' : filtro, numeroPagina, dia, numero).then((resposta) => ({
        ...resposta,
        agora: new Date(),
      }))
    },
    [filtro, numeroPagina, versao, hoje],
    { aoFalhar: (e) => setAviso({ tom: 'atencao', titulo: 'Não deu para carregar os pedidos.', texto: e.message }) },
  )

  // Foco depois de fechar uma caixa do cartão: { id, tipo } volta ao botão que abriu a caixa ("Voltar");
  // { id } vai para o próprio cartão (a ação deu certo e o botão pode nem existir mais). Se, com a lista nova,
  // o cartão sair da lista (ex.: aprovado no filtro "Em análise"), o foco vai para o aviso de sucesso ou,
  // sem aviso, para o título da tela, em vez de cair no body.
  const cartoes = useRef(new Map())
  const focoPendente = useRef(null)
  const avisoNaTela = useRef(null)
  const tituloDaTela = useRef(null)
  useLayoutEffect(() => {
    const foco = focoPendente.current
    if (!foco) return
    const cartao = cartoes.current.get(foco.id)
    if (foco.tipo) {
      focoPendente.current = null
      if (!cartao) return
      const botao = cartao.querySelector('[data-acao="' + foco.tipo + '"]')
      ;(botao || cartao).focus()
      return
    }
    if (!cartao) {
      focoPendente.current = null
      const ativo = document.activeElement
      if (!ativo || ativo === document.body || !ativo.isConnected) (avisoNaTela.current || tituloDaTela.current)?.focus()
      return
    }
    if (!foco.focado) {
      cartao.focus()
      foco.focado = true
    }
    // Espera a lista nova chegar: só então se sabe se o cartão continua nela
    if (carga.carregando) foco.esperouCarga = true
    else if (foco.esperouCarga) focoPendente.current = null
  })

  // Depois de cada ação (e ao abrir a tela), os números do painel e do menu são buscados de novo
  useEffect(() => {
    atualizarResumo()
  }, [versao, atualizarResumo, hoje])

  const { carregando } = carga
  const pedidos = carga.dados ? carga.dados.content : []
  const pagina = carga.dados ? carga.dados.page : null
  const agora = carga.dados ? carga.dados.agora : null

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
      if (acao) focoPendente.current = { id: acao.id }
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
        <h1 className="ac-titulo" ref={tituloDaTela} tabIndex={-1}>
          Pedidos
        </h1>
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
          ref={avisoNaTela}
          tabIndex={-1}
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
            focoPendente.current = { id: pedido.id, tipo: aberta }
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
            <li
              className="ac-aluguel"
              key={pedido.id}
              tabIndex={-1}
              ref={(cartao) => {
                cartoes.current.set(pedido.id, cartao)
                return () => cartoes.current.delete(pedido.id)
              }}
            >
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
                    <Botao
                      variante="secundario"
                      className="ac-botao-compacto"
                      data-acao="pagamento"
                      onClick={() => abrir('pagamento')}
                    >
                      {pagamento.botao}
                    </Botao>
                  )}
                  {pagamentoExtras && (
                    <Botao
                      variante="secundario"
                      className="ac-botao-compacto"
                      data-acao="pagamento-extras"
                      onClick={() => abrir('pagamento-extras')}
                    >
                      {pagamentoExtras.botao}
                    </Botao>
                  )}
                  {corrigivel && (
                    <Botao
                      variante="secundario"
                      className="ac-botao-compacto"
                      data-acao="corrigir"
                      onClick={() => abrir('corrigir')}
                    >
                      Corrigir devolução
                    </Botao>
                  )}
                </div>
              )}

              {!aberta && acoes.length > 0 && (
                <div className="ac-equipe-acoes ac-equipe-acoes-cartao">
                  {acoes.includes('avaliar') && (
                    <Botao
                      className="ac-botao-compacto"
                      data-acao="avaliar"
                      onClick={() => abrir('avaliar')}
                    >
                      Avaliar
                    </Botao>
                  )}
                  {acoes.includes('retirada') && (
                    <Botao
                      className="ac-botao-compacto"
                      disabled={faltaContrato}
                      aria-describedby={faltaContrato ? 'sem-contrato-' + pedido.id : undefined}
                      data-acao="retirada"
                      onClick={() => abrir('retirada')}
                    >
                      Marcar retirada
                    </Botao>
                  )}
                  {acoes.includes('cancelar') && (
                    <Botao
                      variante="perigo"
                      className="ac-botao-compacto"
                      data-acao="cancelar"
                      onClick={() => abrir('cancelar')}
                    >
                      Cancelar
                    </Botao>
                  )}
                  {acoes.includes('devolver') && (
                    <Botao
                      className="ac-botao-compacto"
                      data-acao="devolver"
                      onClick={() => abrir('devolver')}
                    >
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
                <ConfirmarNoCartao
                  titulo={pagamento.titulo}
                  texto={pagamento.texto}
                  botao={pagamento.botao}
                  ocupado={ocupado}
                  aoConfirmar={() => executar(() => marcarPagamento(pedido.id, pagamento.pago), pagamento.sucesso)}
                  aoVoltar={fechar}
                />
              )}

              {aberta === 'pagamento-extras' && pagamentoExtras && (
                <ConfirmarNoCartao
                  titulo={pagamentoExtras.titulo}
                  texto={pagamentoExtras.texto}
                  botao={pagamentoExtras.botao}
                  ocupado={ocupado}
                  aoConfirmar={() =>
                    executar(() => marcarPagamentoDosExtras(pedido.id, pagamentoExtras.pago), pagamentoExtras.sucesso)
                  }
                  aoVoltar={fechar}
                />
              )}

              {aberta === 'cancelar' && (
                <ConfirmarNoCartao
                  titulo="Cancelar este pedido aprovado?"
                  texto="O carro volta a ficar livre nessas datas."
                  botao="Sim, cancelar pedido"
                  perigo
                  ocupado={ocupado}
                  aoConfirmar={() => executar(() => cancelarPedidoAprovado(pedido.id), 'Pedido cancelado.')}
                  aoVoltar={fechar}
                />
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
