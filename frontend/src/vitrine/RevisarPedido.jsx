import { useEffect, useRef, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { buscarPerfil, cadastrarCliente, criarPedido, detalheAutomovel } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import { CaixaMarcar } from '../ui/Campo'
import { Chaveiro } from '../ui/Etiqueta'
import Icone from '../ui/Icone'
import { BarraInterna } from '../ui/TopoLocadora'
import { saiAprovado } from '../utils/aprovacao'
import { paraParametro } from '../utils/datas'
import { criarTrava } from '../utils/envioUnico'
import { formatarPreco } from '../utils/formatar'
import { avisoDoPedido, documentosDoCarro, linhasDoResumo } from '../utils/pedido'
import { enderecoVitrine } from '../utils/vitrine'
import CaixaRegras from './CaixaRegras'
import { useDatasDaVitrine, useLocadora } from './contexto'
import DadosDoCliente from './DadosDoCliente'
import RegrasAluguel from './RegrasAluguel'

const CPF_REPETIDO = 'Já existe uma conta com este CPF'
const DADOS_VAZIOS = { nome: '', cpf: '', celular: '', senha: '' }

// Revisar e enviar o pedido (/l/:slug/pedir/:id): o chaveiro com o resumo, "Seus dados" (cadastro na
// hora para quem não tem login), os documentos pelo WhatsApp, o aviso e o aceite das regras.
// Sem login, o envio cadastra a pessoa (a sessão fica salva) e depois cria o pedido.
function RevisarPedido({ sessao, setSessao }) {
  const { slug, id } = useParams()
  const navigate = useNavigate()
  const { pathname, search } = useLocation()
  const { locadora } = useLocadora()
  const { retirada, devolucao } = useDatasDaVitrine()
  const [carga, setCarga] = useState({ chave: null, carro: null, erro: null })
  const [perfil, setPerfil] = useState({ token: null, dados: null })
  const [dados, setDados] = useState(DADOS_VAZIOS)
  const [aceitou, setAceitou] = useState(false)
  const [regrasAbertas, setRegrasAbertas] = useState(false)
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState(null) // { tipo: 'cadastro' | 'pedido', mensagem }
  // Trava síncrona: um segundo clique antes da tela redesenhar não envia o pedido de novo
  const trava = useRef(criarTrava()).current

  const textoRetirada = paraParametro(retirada)
  const textoDevolucao = paraParametro(devolucao)
  const chave = [slug, id, textoRetirada, textoDevolucao].join('|')
  const cliente = sessao && sessao.perfil === 'CLIENTE' && sessao.slug === slug ? sessao : null
  const token = cliente ? cliente.token : null

  useEffect(() => {
    const pedido = { ativo: true }
    detalheAutomovel(slug, id, textoRetirada, textoDevolucao)
      .then((carro) => pedido.ativo && setCarga({ chave, carro, erro: null }))
      .catch((e) => pedido.ativo && setCarga({ chave, carro: null, erro: e }))
    return () => {
      pedido.ativo = false
    }
  }, [slug, id, textoRetirada, textoDevolucao, chave])

  // A situação do cliente (para o texto do aviso) e o CPF só existem com login desta locadora
  useEffect(() => {
    if (!token) return undefined
    const pedido = { ativo: true }
    buscarPerfil()
      .then((dadosPerfil) => pedido.ativo && setPerfil({ token, dados: dadosPerfil }))
      .catch(() => pedido.ativo && setPerfil({ token, dados: null }))
    return () => {
      pedido.ativo = false
    }
  }, [token])

  const base = '/l/' + slug
  const enderecoCarro = enderecoVitrine(base + '/carros/' + id, retirada, devolucao)
  const enderecoEntrar = base + '/entrar?volta=' + encodeURIComponent(pathname + search)
  const outrosCarros = enderecoVitrine(base + '/carros', retirada, devolucao)
  const carro = carga.carro
  const perfilAtual = cliente && perfil.token === token ? perfil.dados : null

  const barra = (
    <BarraInterna titulo="Revisar pedido" subtitulo="Falta só um passo" aoVoltar={() => navigate(enderecoCarro)} />
  )

  if (carga.erro) {
    return (
      <main className="ac-com-abas">
        <div className="ac-coluna">
          {barra}
          <div className="ac-calha" style={{ paddingTop: 16 }}>
            <Aviso tom="atencao" icone="alerta" titulo="Não deu para abrir o pedido.">
              {carga.erro.status === 404 ? 'Não encontramos este carro.' : carga.erro.message}
              <div className="ac-aviso-acao">
                <Botao variante="secundario" como={Link} to={outrosCarros}>
                  Ver outros carros
                </Botao>
              </div>
            </Aviso>
          </div>
        </div>
      </main>
    )
  }

  if (!carro) {
    return (
      <main className="ac-com-abas" aria-busy="true">
        <div className="ac-coluna">{barra}</div>
      </main>
    )
  }

  const situacao = perfilAtual ? perfilAtual.situacao : 'AGUARDANDO'
  const aviso = avisoDoPedido(saiAprovado(locadora.modoAprovacao, situacao, carro.aprovacaoPropria), carro.caucao)
  const documentos = documentosDoCarro(carro)
  const temRegras = Boolean(locadora.regrasAluguel)
  const livre = carro.livre !== false

  function enviar(evento) {
    evento.preventDefault()
    return trava(() => enviarTravado())
  }

  async function enviarTravado() {
    setErro(null)
    setEnviando(true)
    try {
      // 1. Sem login: cadastra (a sessão fica salva e o topo e as abas passam a ver a pessoa)
      if (!cliente) {
        try {
          const nova = await cadastrarCliente(slug, dados)
          setSessao(nova)
          setDados(DADOS_VAZIOS)
        } catch (e) {
          setErro({ tipo: 'cadastro', mensagem: e.message })
          return
        }
      }
      // 2. O pedido, já com o token da pessoa
      try {
        const pedido = await criarPedido({
          automovelId: carro.id,
          retirada: textoRetirada,
          devolucao: textoDevolucao,
          aceitouRegras: aceitou,
        })
        navigate(enderecoVitrine(base + '/pedido/' + pedido.id, retirada, devolucao))
      } catch (e) {
        setErro({ tipo: 'pedido', mensagem: e.message })
      }
    } finally {
      setEnviando(false)
    }
  }

  return (
    <main className="ac-com-abas ac-revisar">
      <div className="ac-coluna">
        {barra}

        <div className="ac-calha">
          <Chaveiro
            categoria={carro.categoria}
            numero={carro.numeroFrota}
            nome={carro.marca + ' ' + carro.modelo + ' ' + carro.ano}
            linhas={linhasDoResumo({ retirada, devolucao, ...carro })}
            total={formatarPreco(carro.valorTotal)}
            acao={<Link to={enderecoCarro}>Alterar</Link>}
          />
        </div>

        <form onSubmit={enviar}>
          <DadosDoCliente
            cliente={cliente && { nome: perfilAtual?.nome || cliente.nome, cpf: perfilAtual?.cpf }}
            dados={dados}
            aoMudar={setDados}
            enderecoEntrar={enderecoEntrar}
            desabilitado={enviando}
          />

          <CaixaRegras regras={locadora.regras} classeTitulo="ac-secao" className="ac-itens-calha" />

          <h2 className="ac-secao">Documentos pelo WhatsApp</h2>
          <div className="ac-calha">
            <div className="ac-wa">
              <div className="ac-wa-topo">
                <span className="ac-wa-icone">
                  <Icone nome="whatsapp" tamanho={18} />
                </span>
                <span>
                  <b>Depois de enviar o pedido</b>
                  <span>você manda para a {locadora.nome}, no WhatsApp:</span>
                </span>
              </div>
              {documentos.length > 0 && (
                <ul>
                  {documentos.map((doc) => (
                    <li key={doc.texto}>{doc.texto}</li>
                  ))}
                </ul>
              )}
              <p className="ac-wa-seguro">
                <Icone nome="cadeado" tamanho={14} />
                Seus documentos não ficam salvos no site.
              </p>
            </div>

            <Aviso titulo={aviso.titulo}>{aviso.texto}</Aviso>

            {temRegras && (
              <CaixaMarcar checked={aceitou} onChange={(e) => setAceitou(e.target.checked)}>
                Li e aceito as{' '}
                <button type="button" className="ac-link" onClick={() => setRegrasAbertas(true)}>
                  regras de aluguel
                </button>{' '}
                da locadora
              </CaixaMarcar>
            )}

            <div className="ac-envio">
              {!livre && !erro && (
                <Aviso tom="atencao" titulo="Alugado nessas datas">
                  Este carro não está livre nessas datas.
                  <div className="ac-aviso-acao">
                    <Botao variante="secundario" como={Link} to={outrosCarros}>
                      Ver outros carros
                    </Botao>
                  </div>
                </Aviso>
              )}
              {erro && (
                <Aviso tom="atencao" icone="alerta" titulo="Não deu para enviar o pedido." role="alert">
                  {erro.mensagem}
                  {erro.tipo === 'cadastro' && erro.mensagem === CPF_REPETIDO && (
                    <div className="ac-aviso-acao">
                      <Botao variante="secundario" como={Link} to={enderecoEntrar}>
                        Entrar na minha conta
                      </Botao>
                    </div>
                  )}
                  {erro.tipo === 'pedido' && (
                    <div className="ac-aviso-acao">
                      <Botao variante="secundario" como={Link} to={outrosCarros}>
                        Ver outros carros
                      </Botao>
                    </div>
                  )}
                </Aviso>
              )}
              <Botao type="submit" bloco disabled={enviando || !livre || (temRegras && !aceitou)}>
                {enviando ? 'Enviando…' : 'Enviar pedido'}
              </Botao>
            </div>
          </div>
        </form>
      </div>

      {regrasAbertas && <RegrasAluguel texto={locadora.regrasAluguel} aoFechar={() => setRegrasAbertas(false)} />}
    </main>
  )
}

export default RevisarPedido
