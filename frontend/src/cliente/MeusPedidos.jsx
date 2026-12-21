import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { baixarMeuContrato, cancelarPedido, detalheAutomovel, meusPedidos, ehSessaoVencida } from '../services/api'
import { useDatasDaVitrine, useLocadora } from '../vitrine/contexto'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Icone from '../ui/Icone'
import NumeroFrota from '../ui/NumeroFrota'
import { BarraInterna } from '../ui/TopoLocadora'
import useCarga from '../ui/useCarga'
import CaixaPix from '../vitrine/CaixaPix'
import FotosVistoria from '../vitrine/FotosVistoria'
import MudarDatas from './MudarDatas'
import ResumoExtras from '../components/ResumoExtras'
import { acoesDoAluguel, separarAlugueis, statusDoAluguel } from '../utils/aluguel'
import { avisoDatasAlteradas } from '../utils/mudarDatas'
import { baixarArquivo, etapaDoContratoCliente } from '../utils/contrato'
import { comprovanteDisponivel, situacaoDoPagamento, situacaoDosExtras, textoDoPagamento, tituloDoPix } from '../utils/pagamento'
import { linhasDoValor, temTotalAParte } from '../utils/pedido'
import { rotuloData } from '../utils/datas'
import { temVistoria } from '../utils/vistoria'
import { formatarPreco } from '../utils/dinheiro'
import { enderecoVitrine, primeiroNome } from '../utils/vitrine'
import { linkWhatsApp, mensagemDocumentos } from '../utils/whatsapp'

// Os pedidos trazem o nome cru da FIPE. O nome simplificado ("Hyundai Creta") vem da vitrine, uma
// busca por carro; se o carro não estiver mais lá, fica o nome do pedido.
async function carregarAlugueis(slug) {
  const pedidos = (await meusPedidos()) || []
  const ids = [...new Set(pedidos.map((p) => p.automovelId))]
  const carros = await Promise.all(ids.map((id) => detalheAutomovel(slug, id).catch(() => null)))
  const porId = new Map(ids.map((id, i) => [id, carros[i]]))
  return pedidos
    .map((p) => {
      const carro = porId.get(p.automovelId)
      return carro ? { ...p, marca: carro.marca, modelo: carro.modelo, ano: carro.ano } : p
    })
}

function nomeDoCarro(pedido) {
  return pedido.marca ? pedido.marca + ' ' + pedido.modelo + ' ' + pedido.ano : pedido.automovelDescricao
}

// Cartão de um aluguel: número da frota, carro, datas, total e status (ícone e texto), mais as ações.
function CartaoAluguel({ pedido, locadora, aoVerComprovante, cancelando, aoPedirCancelar, aoDesistir, aoCancelar, ocupado, aoAssinar, aoBaixar, aoMudarDatas, avisoDasDatas }) {
  const status = statusDoAluguel(pedido.status)
  const acoes = acoesDoAluguel(pedido.status)
  // Pedido antigo já retirado ou devolvido, sem contrato, não mostra nada sobre contrato
  const encerrado = pedido.status === 'RETIRADO' || pedido.status === 'DEVOLVIDO'
  const contrato = encerrado && pedido.situacaoContrato === 'AGUARDANDO_CLIENTE'
    ? null
    : etapaDoContratoCliente(pedido.situacaoContrato)

  // A conta das diárias e, com desconto ou adicionais, as linhas deles e o total à parte
  const valor = linhasDoValor(pedido)
  const totalAParte = temTotalAParte(pedido)
  const pagamento = situacaoDoPagamento(pedido)
  const extras = situacaoDosExtras(pedido)

  return (
    <li className="ac-aluguel">
      <div className="ac-aluguel-topo">
        <NumeroFrota numero={pedido.numeroFrota} categoria={pedido.categoria} comCategoria />
        <span className={'ac-aluguel-status ac-aluguel-status-' + status.tom}>
          <Icone nome={status.icone} tamanho={16} />
          {status.texto}
        </span>
      </div>

      <h3 className="ac-aluguel-nome">{nomeDoCarro(pedido)}</h3>
      <p className="ac-aluguel-numero">Pedido nº {pedido.id}</p>

      <dl className="ac-aluguel-linhas">
        <div>
          <dt>Retirada</dt>
          <dd>{rotuloData(pedido.retirada)}</dd>
        </div>
        <div>
          <dt>Devolução</dt>
          <dd>{rotuloData(pedido.devolucao)}</dd>
        </div>
        {valor.map(([rotulo, texto]) => (
          <div key={rotulo}>
            <dt>{rotulo}</dt>
            <dd className={totalAParte ? undefined : 'ac-aluguel-total'}>{texto}</dd>
          </div>
        ))}
        {totalAParte && (
          <div>
            <dt>Total</dt>
            <dd className="ac-aluguel-total">{formatarPreco(pedido.valorTotal)}</dd>
          </div>
        )}
      </dl>

      {avisoDasDatas && (
        <Aviso tom="ok" icone="check" titulo={avisoDasDatas.titulo} role="status">
          {avisoDasDatas.texto}
        </Aviso>
      )}

      <ResumoExtras pedido={pedido} />

      {temVistoria(pedido.status) && <FotosVistoria pedidoId={pedido.id} />}

      {pagamento && (
        <p className={'ac-aluguel-status ac-aluguel-status-' + pagamento.tom + ' ac-pagamento-etiqueta'}>
          <Icone nome={pagamento.icone} tamanho={16} />
          {textoDoPagamento(pedido)}
        </p>
      )}

      {extras && (
        <p className={'ac-aluguel-status ac-aluguel-status-' + extras.tom + ' ac-pagamento-etiqueta'}>
          <Icone nome={extras.icone} tamanho={16} />
          {extras.texto}
        </p>
      )}

      {pedido.chavePix && <CaixaPix chave={pedido.chavePix} titulo={tituloDoPix(pedido)} />}

      {pedido.parecer && (pedido.status === 'CANCELADO' || pedido.status === 'REPROVADO') && (
        <p className="ac-aluguel-parecer">
          <b>Recado da locadora</b>
          {pedido.parecer}
        </p>
      )}

      {contrato && (
        <div className="ac-aluguel-contrato">
          <p>
            <Icone nome={pedido.situacaoContrato === 'AGUARDANDO_CLIENTE' ? 'alerta' : 'check'} tamanho={16} />
            {contrato.texto}
          </p>
          {contrato.acao && (
            <Botao
              bloco
              variante={pedido.situacaoContrato === 'AGUARDANDO_CLIENTE' ? 'primario' : 'secundario'}
              onClick={pedido.situacaoContrato === 'AGUARDANDO_CLIENTE' ? aoAssinar : aoBaixar}
              disabled={ocupado}
            >
              {contrato.acao}
            </Botao>
          )}
        </div>
      )}

      {comprovanteDisponivel(pedido) && (
        <div className="ac-aluguel-acoes">
          <Botao variante="secundario" bloco onClick={aoVerComprovante}>
            <Icone nome="documento" tamanho={18} />
            Ver comprovante
          </Botao>
        </div>
      )}

      {(acoes.documentos || acoes.cancelar || acoes.mudarDatas) && !cancelando && (
        <div className="ac-aluguel-acoes">
          {acoes.documentos && locadora.whatsapp && (
            <Botao
              como="a"
              bloco
              href={linkWhatsApp(locadora.whatsapp, mensagemDocumentos(pedido, locadora))}
              target="_blank"
              rel="noopener noreferrer"
            >
              <Icone nome="whatsapp" />
              Enviar documentos pelo WhatsApp
            </Botao>
          )}
          {acoes.mudarDatas && (
            <Botao variante="secundario" bloco onClick={aoMudarDatas}>
              <Icone nome="calendario" tamanho={18} />
              Mudar datas
            </Botao>
          )}
          {acoes.cancelar && (
            <Botao variante="secundario" bloco onClick={aoPedirCancelar}>
              Cancelar pedido
            </Botao>
          )}
        </div>
      )}

      {pedido.status === 'APROVADO' && !cancelando && (
        <p className="ac-aluguel-nota">Para cancelar um pedido aprovado, fale com a locadora pelo WhatsApp.</p>
      )}

      {cancelando && (
        <Aviso tom="atencao" icone="alerta" titulo="Cancelar este pedido?">
          O carro volta a ficar livre para outras pessoas nessas datas.
          <div className="ac-aviso-acao ac-aviso-acoes">
            <Botao onClick={aoCancelar} disabled={ocupado}>
              {ocupado ? 'Cancelando…' : 'Sim, cancelar pedido'}
            </Botao>
            <Botao variante="secundario" onClick={aoDesistir} disabled={ocupado}>
              Voltar
            </Botao>
          </div>
        </Aviso>
      )}
    </li>
  )
}

// Meus aluguéis (/l/:slug/alugueis): os pedidos da pessoa nesta locadora, em "Próximos" e "Anteriores".
function MeusPedidos({ sessao }) {
  const { slug } = useParams()
  const navigate = useNavigate()
  const location = useLocation()
  const { locadora } = useLocadora()
  const { retirada, devolucao } = useDatasDaVitrine()
  const [confirmando, setConfirmando] = useState(null) // id do pedido com o "Cancelar?" aberto
  const [cancelandoAgora, setCancelandoAgora] = useState(false)
  const [mudandoDatas, setMudandoDatas] = useState(null) // pedido com a folha "Mudar as datas" aberta
  // "Datas alteradas." fica no próprio cartão, onde a pessoa está olhando (o aviso do topo pode estar fora da tela)
  const [avisoDasDatas, setAvisoDasDatas] = useState(null) // { id, titulo, texto }
  // O aviso pode vir da tela de assinar o contrato (navigate com state)
  const [aviso, setAviso] = useState((location.state && location.state.aviso) || null) // { tom: 'ok' | 'atencao', titulo, texto }

  const token = sessao ? sessao.token : null

  // O aviso já está no estado; limpa o state da rota para não reaparecer ao recarregar
  useEffect(() => {
    if (location.state && location.state.aviso) {
      navigate(location.pathname + location.search, { replace: true, state: null })
    }
  }, [location, navigate])

  const carga = useCarga(() => carregarAlugueis(slug), [slug, token])

  async function cancelar(pedido) {
    setCancelandoAgora(true)
    setAviso(null)
    setAvisoDasDatas(null)
    try {
      const atualizado = await cancelarPedido(pedido.id)
      carga.mudarDados((pedidos) => pedidos && pedidos.map((p) => (p.id === pedido.id ? { ...p, ...atualizado } : p)))
      setAviso({ tom: 'ok', titulo: 'Pedido cancelado.', texto: 'O pedido nº ' + pedido.id + ' foi cancelado.' })
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setAviso({ tom: 'atencao', titulo: 'Não deu para cancelar.', texto: e.message })
    } finally {
      setCancelandoAgora(false)
      setConfirmando(null)
    }
  }

  // Depois de salvar: o aviso no cartão e a lista de novo do servidor (o total e as datas que ficaram gravados)
  function datasAlteradas(atualizado) {
    setMudandoDatas(null)
    setAvisoDasDatas({ id: atualizado.id, ...avisoDatasAlteradas(atualizado) })
    // O retorno do PUT já é o pedido atualizado: entra na lista sem buscar de novo (uma busca que falhasse
    // apagaria a lista e o aviso, com a mudança já salva)
    carga.mudarDados((lista) => (lista || []).map((p) => (p.id === atualizado.id ? { ...p, ...atualizado } : p)))
  }

  async function baixarContrato(pedido) {
    setAviso(null)
    try {
      baixarArquivo(await baixarMeuContrato(pedido.id), 'contrato-pedido-' + pedido.id + '-assinado.pdf')
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setAviso({ tom: 'atencao', titulo: 'Não deu para baixar o contrato.', texto: e.message })
    }
  }

  const base = '/l/' + slug
  const { carregando, erro } = carga
  const pedidos = carga.dados || []
  const { proximos, anteriores } = separarAlugueis(pedidos)

  return (
    <main className="ac-com-abas">
      <div className="ac-coluna">
        <BarraInterna
          titulo="Meus aluguéis"
          subtitulo={'Olá, ' + primeiroNome(sessao.nome)}
          aoVoltar={() => navigate(enderecoVitrine(base, retirada, devolucao))}
          acao={
            <Botao variante="fantasma" como={Link} to={base + '/perfil'}>
              <Icone nome="usuario" tamanho={18} />
              Perfil
            </Botao>
          }
        />

        <div className="ac-calha ac-aluguel-pagina" aria-busy={carregando}>
          {aviso && (
            <Aviso tom={aviso.tom} icone={aviso.tom === 'ok' ? 'check' : 'alerta'} titulo={aviso.titulo} role="status">
              {aviso.texto}
            </Aviso>
          )}

          {erro && (
            <Aviso tom="atencao" icone="alerta" titulo="Não deu para carregar seus aluguéis." role="alert">
              {erro}
            </Aviso>
          )}

          {!carregando && !erro && pedidos.length === 0 && (
            <div className="ac-vazio">
              <p>Você ainda não alugou nenhum carro.</p>
              <div className="ac-vazio-acao">
                <Botao como={Link} to={enderecoVitrine(base + '/carros', retirada, devolucao)}>
                  Escolher um carro
                </Botao>
              </div>
            </div>
          )}

          {[
            { id: 'proximos', titulo: 'Próximos', lista: proximos },
            { id: 'anteriores', titulo: 'Anteriores', lista: anteriores },
          ].map(
            ({ id, titulo, lista }) =>
              lista.length > 0 && (
                <section key={id} className="ac-aluguel-secao" aria-labelledby={'alugueis-' + id}>
                  <h2 id={'alugueis-' + id} className="ac-aluguel-secao-titulo">
                    {titulo}
                  </h2>
                  <ul className="ac-aluguel-lista">
                    {lista.map((pedido) => (
                      <CartaoAluguel
                        key={pedido.id}
                        pedido={pedido}
                        locadora={locadora}
                        cancelando={confirmando === pedido.id}
                        ocupado={cancelandoAgora}
                        aoPedirCancelar={() => setConfirmando(pedido.id)}
                        aoDesistir={() => setConfirmando(null)}
                        aoCancelar={() => cancelar(pedido)}
                        aoAssinar={() => navigate(enderecoVitrine(base + '/pedido/' + pedido.id + '/contrato', retirada, devolucao))}
                        aoBaixar={() => baixarContrato(pedido)}
                        avisoDasDatas={avisoDasDatas && avisoDasDatas.id === pedido.id ? avisoDasDatas : null}
                        aoMudarDatas={() => {
                          setAviso(null)
                          setAvisoDasDatas(null)
                          setMudandoDatas(pedido)
                        }}
                        aoVerComprovante={() => navigate(enderecoVitrine(base + '/pedido/' + pedido.id + '/comprovante', retirada, devolucao))}
                      />
                    ))}
                  </ul>
                </section>
              ),
          )}
        </div>
      </div>

      {mudandoDatas && (
        <MudarDatas
          pedido={mudandoDatas}
          slug={slug}
          nome={nomeDoCarro(mudandoDatas)}
          aoFechar={() => setMudandoDatas(null)}
          aoSalvar={datasAlteradas}
        />
      )}
    </main>
  )
}

export default MeusPedidos
