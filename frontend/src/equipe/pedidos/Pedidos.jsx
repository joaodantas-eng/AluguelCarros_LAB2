import { useEffect, useLayoutEffect, useRef, useState } from 'react'
import { Link, useLocation, useOutletContext, useSearchParams } from 'react-router-dom'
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
import useValorAtrasado from '../../ui/useValorAtrasado'
import { acaoDePagamento, acaoDosExtras } from '../../utils/pagamento'
import { textoDaDevolucao } from '../../utils/extras'
import {
  acoesDoPedido,
  consultaDosPedidos,
  enderecoComBusca,
  enderecoDosPedidos,
  filtroDosPedidos,
  mostraLembrete,
  mostraNaoBuscou,
  podeCorrigirDevolucao,
} from '../../utils/equipe'
import { avisoDaFrota } from '../../utils/manutencao'
import { proximoPasso } from '../../utils/proximoPasso'
import { linkWhatsApp, mensagemLembrete, mensagemNaoBuscou } from '../../utils/whatsapp'
import CaixaAvaliar from './CaixaAvaliar'
import CaixaDevolver from './CaixaDevolver'
import CaixaRetirar from './CaixaRetirar'
import ConfirmarNoCartao from './ConfirmarNoCartao'

// valor enviado ao servidor, texto do chip ('' = todos)
const FILTROS = [
  ['EM_ANALISE', 'Esperando resposta'],
  ['APROVADO', 'Aprovados'],
  ['RETIRADO', 'Retirados'],
  ['DEVOLVIDO', 'Devolvidos'],
  ['REPROVADO', 'Reprovados'],
  ['CANCELADO', 'Cancelados'],
  ['', 'Todos'],
]

// Qual caixa do cartão o botão do próximo passo abre ('balcao' abre a confirmação do contrato).
// ENVIAR_CONTRATO não está aqui: o envio do arquivo é o botão principal dentro do ContratoDoPedido.
const TIPO_DO_PASSO = {
  AVALIAR: 'avaliar',
  ASSINAR_NO_BALCAO: 'balcao',
  RETIRAR: 'retirada',
  DEVOLVER: 'devolver',
  RECEBER_EXTRAS: 'pagamento-extras',
}

// Os três números do painel do dia; cada um filtra a lista (a seleção "dia:..." vai ao servidor como dia=...)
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
  // O filtro mora no endereço (?status=&dia=&busca=&pagina=): sobrevive a abrir a vistoria e voltar, e o link da
  // agenda (?busca=42) já chega filtrado pelo número do pedido
  const [searchParams, setSearchParams] = useSearchParams()
  const filtro = filtroDosPedidos(searchParams)
  const { pathname, search } = useLocation()
  const [textoBusca, setTextoBusca] = useState(filtro.busca)
  // A busca vai para o endereço quando a pessoa para de digitar (300 ms) ou aperta Enter
  const [buscaAtrasada, definirBusca] = useValorAtrasado(textoBusca.trim())
  const [versao, setVersao] = useState(0) // sobe depois de cada ação, para buscar a lista de novo
  const [aviso, setAviso] = useState(null) // { tom: 'ok' | 'atencao', titulo, texto }
  const [ocupado, setOcupado] = useState(false)

  // Qual ação está aberta: { id: 3, tipo: 'avaliar' | 'devolver' | 'corrigir' | 'retirada' | 'pagamento' |
  // 'pagamento-extras' | 'cancelar' | 'balcao' }
  const [acao, setAcao] = useState(null)
  const [erroAcao, setErroAcao] = useState('') // erro da ação aberta, mostrado no próprio cartão

  // O endereço mudou (filtro, página, link da agenda, menu Pedidos sem nada): fecha a ação aberta. Se a busca do
  // endereço não é a que a pessoa acabou de digitar (veio de fora), o campo passa a mostrá-la.
  const [enderecoVisto, setEnderecoVisto] = useState(searchParams.toString())
  if (enderecoVisto !== searchParams.toString()) {
    setEnderecoVisto(searchParams.toString())
    setAcao(null)
    setErroAcao('')
    if (filtro.busca !== buscaAtrasada) {
      setTextoBusca(filtro.busca)
      definirBusca(filtro.busca)
      setAviso(null)
    }
  }
  useEffect(() => {
    if (buscaAtrasada !== filtro.busca) setSearchParams(enderecoComBusca(searchParams, buscaAtrasada), { replace: true })
  }, [buscaAtrasada, filtro.busca, searchParams, setSearchParams])

  const consulta = consultaDosPedidos(filtro)
  const chaveDaConsulta = JSON.stringify(consulta)
  const carga = useCarga(
    // agora: a hora da resposta, para o lembrete pelo WhatsApp contar os dias até a retirada
    () => pedidosDaLocadora(consulta).then((resposta) => ({ ...resposta, agora: new Date() })),
    [chaveDaConsulta, versao, hoje],
    { aoFalhar: (e) => setAviso({ tom: 'atencao', titulo: 'Não deu para carregar os pedidos.', texto: e.message }) },
  )

  // Foco depois de fechar uma caixa do cartão: { id, tipo } volta ao botão que abriu a caixa ("Voltar");
  // { id } vai para o próprio cartão (a ação deu certo e o botão pode nem existir mais). Se, com a lista nova,
  // o cartão sair da lista (ex.: aprovado no filtro "Esperando resposta"), o foco vai para o aviso de sucesso ou,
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

  // Chips de status: combinam com a busca por nome ou CPF (a por número sai). Painel do dia: limpa a busca.
  function trocarSelecao(selecao, { manterBusca }) {
    const busca = manterBusca && !filtro.numero ? filtro.busca : ''
    if (busca !== filtro.busca) {
      setTextoBusca(busca)
      definirBusca(busca)
    }
    setSearchParams(enderecoDosPedidos({ selecao, busca, pagina: 0 }), { replace: true })
    setAviso(null) // o aviso de sucesso era do filtro anterior
  }

  function trocarPagina(pagina) {
    setSearchParams(enderecoDosPedidos({ ...filtro, pagina }), { replace: true })
  }

  function limparBusca() {
    setTextoBusca('')
    definirBusca('')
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

  const avisoDaFrotaTexto = avisoDaFrota(resumo)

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
            aria-pressed={filtro.selecao === valor}
            onClick={() => trocarSelecao(valor, { manterBusca: false })}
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

      <form
        className="ac-pedidos-busca"
        role="search"
        onSubmit={(evento) => {
          evento.preventDefault()
          definirBusca(textoBusca.trim())
        }}
      >
        <Busca
          rotulo="Buscar pedido pelo número, pelo nome do cliente ou pelo CPF"
          placeholder="Nº do pedido, nome ou CPF"
          value={textoBusca}
          onChange={(e) => setTextoBusca(e.target.value)}
          aria-describedby="dica-busca-pedidos"
          enterKeyHint="search"
        />
        <p className="ac-campo-dica" id="dica-busca-pedidos">
          Até 6 números buscam o pedido; mais que isso, o CPF.
        </p>
      </form>
      {filtro.busca && (
        <p className="ac-pedidos-buscado ac-texto-sm" role="status">
          {filtro.numero ? 'Mostrando o pedido nº ' + filtro.numero + '.' : 'Mostrando a busca por “' + filtro.busca + '”.'}{' '}
          <button type="button" className="ac-link" onClick={limparBusca}>
            Limpar a busca
          </button>
        </p>
      )}

      {!filtro.numero && (
        <Chips rotulo="Filtrar por status" className="ac-equipe-filtros">
          {FILTROS.map(([valor, texto]) => (
            <Chip
              key={valor || 'todos'}
              selecionado={filtro.selecao === valor}
              onClick={() => trocarSelecao(valor, { manterBusca: true })}
            >
              {texto}
            </Chip>
          ))}
        </Chips>
      )}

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

      {!carregando && pedidos.length === 0 && (
        <div className="ac-vazio">{filtro.busca ? 'Nenhum pedido encontrado nesta busca.' : 'Nenhum pedido aqui.'}</div>
      )}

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
          // Um botão principal por cartão: o próximo passo. As demais ações ficam numa linha de botões secundários.
          // A confirmação do balcão é uma folha do ContratoDoPedido: o cartão continua com os botões por trás.
          const passo = proximoPasso(pedido)
          const tipoDoPasso = TIPO_DO_PASSO[passo.acao]
          const caixaAberta = aberta && aberta !== 'balcao'
          const lembrete = mostraLembrete(pedido, agora)
          const naoBuscou = mostraNaoBuscou(pedido, agora)
          const extrasSecundario = pagamentoExtras && passo.acao !== 'RECEBER_EXTRAS'
          const vistoria = acoes.includes('vistoria')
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
                confirmandoBalcao={aberta === 'balcao'}
                aoPedirBalcao={() => abrir('balcao')}
                aoFecharBalcao={() => setAcao(null)}
                aoConcluir={(titulo) => {
                  setAviso({ tom: 'ok', titulo })
                  setVersao((v) => v + 1)
                }}
              />

              {!caixaAberta && passo.etapas.length > 0 && (
                <ol className="ac-etapas" aria-label="Até a retirada">
                  {passo.etapas.map((etapa) => (
                    <li key={etapa.texto} className={etapa.feita ? 'ac-etapa-feita' : undefined}>
                      {etapa.texto}{' '}
                      <span className="ac-etapa-situacao">{etapa.feita ? '✓ feito' : 'ainda não'}</span>
                    </li>
                  ))}
                </ol>
              )}

              {!caixaAberta && tipoDoPasso && (
                <Botao
                  bloco
                  className="ac-proximo-passo"
                  data-acao={tipoDoPasso}
                  onClick={() => abrir(tipoDoPasso)}
                >
                  {passo.rotulo}
                </Botao>
              )}

              {!caixaAberta && (lembrete || naoBuscou || pagamento || extrasSecundario || corrigivel || vistoria) && (
                <div className="ac-equipe-acoes ac-equipe-acoes-cartao">
                  {lembrete && (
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
                  )}
                  {naoBuscou && (
                    <Botao
                      como="a"
                      variante="secundario"
                      className="ac-botao-compacto"
                      href={linkWhatsApp(pedido.clienteCelular, mensagemNaoBuscou(pedido, configuracoes))}
                      target="_blank"
                      rel="noopener noreferrer"
                    >
                      <Icone nome="whatsapp" tamanho={18} />
                      Perguntar se ainda quer
                    </Botao>
                  )}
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
                  {extrasSecundario && (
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
                  {vistoria && (
                    <Botao
                      como={Link}
                      variante="secundario"
                      className="ac-botao-compacto"
                      to={'/equipe/pedidos/' + pedido.id + '/vistoria'}
                      state={{ volta: pathname + search }}
                    >
                      <Icone nome="documento" tamanho={18} />
                      Vistoria
                    </Botao>
                  )}
                </div>
              )}

              {!caixaAberta && acoes.includes('cancelar') && (
                <div className="ac-equipe-cancelar">
                  <button
                    type="button"
                    className="ac-link ac-link-perigo"
                    data-acao="cancelar"
                    onClick={() => abrir('cancelar')}
                  >
                    Cancelar pedido
                  </button>
                </div>
              )}

              {aberta === 'avaliar' && (
                <CaixaAvaliar
                  pedido={pedido}
                  locadora={configuracoes}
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
                  texto="O carro volta a ficar livre nessas datas. O cliente não recebe aviso automático; avise pelo WhatsApp."
                  botao="Sim, cancelar pedido"
                  perigo
                  ocupado={ocupado}
                  aoConfirmar={() => executar(() => cancelarPedidoAprovado(pedido.id), 'Pedido cancelado.')}
                  aoVoltar={fechar}
                />
              )}

              {caixaAberta && erroAcao && (
                <Aviso tom="atencao" icone="alerta" titulo="Não deu para concluir." role="alert" className="ac-equipe-erro">
                  {erroAcao}
                </Aviso>
              )}
            </li>
          )
        })}
      </ul>

      <Paginacao pagina={pagina} aoMudar={trocarPagina} />
    </main>
  )
}

export default Pedidos
