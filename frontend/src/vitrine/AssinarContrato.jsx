import { useEffect, useState } from 'react'
import { Link, Navigate, useLocation, useNavigate, useParams } from 'react-router-dom'
import { enviarContratoAssinado, gerarContrato, meusPedidos, ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Campo from '../ui/Campo'
import Icone from '../ui/Icone'
import { BarraInterna } from '../ui/TopoLocadora'
import { baixarArquivo, chaveContrato, conferirArquivoContrato, validarDadosContrato } from '../utils/contrato'
import { linkWhatsApp } from '../utils/whatsapp'
import { enderecoVitrine } from '../utils/vitrine'
import { useDatasDaVitrine, useLocadora } from './contexto'

const ASSINADOR = 'https://assinador.iti.br'

// Os três campos ficam lembrados só neste aparelho, por cliente (nunca vão para o servidor a não ser dentro do contrato)
function lerLembrados(chave) {
  try {
    const salvo = chave ? JSON.parse(localStorage.getItem(chave)) : null
    return {
      endereco: (salvo && salvo.endereco) || '',
      cnh: (salvo && salvo.cnh) || '',
      rg: (salvo && salvo.rg) || '',
    }
  } catch {
    return { endereco: '', cnh: '', rg: '' }
  }
}

function lembrar(chave, dados) {
  try {
    if (chave) localStorage.setItem(chave, JSON.stringify(dados))
  } catch {
    // sem armazenamento (modo privado, cheio): a pessoa só digita de novo da próxima vez
  }
}

// Assinar o contrato (/l/:slug/pedido/:pedidoId/contrato): 1) dados e PDF, 2) como assinar no gov.br,
// 3) envio do PDF assinado. Depois de enviar, volta para Meus aluguéis com o aviso.
function AssinarContrato({ sessao }) {
  const { slug, pedidoId } = useParams()
  const { pathname, search } = useLocation()
  const navigate = useNavigate()
  const { locadora } = useLocadora()
  const { retirada, devolucao } = useDatasDaVitrine()
  const [carga, setCarga] = useState({ chave: null, pedido: null, erro: null })
  const chaveLembrada = chaveContrato(slug, sessao && sessao.token)
  const [dados, setDados] = useState(() => lerLembrados(chaveLembrada))
  const [baixado, setBaixado] = useState(false)
  const [erroDados, setErroDados] = useState(null)
  const [gerando, setGerando] = useState(false)
  const [arquivo, setArquivo] = useState(null)
  const [erroEnvio, setErroEnvio] = useState(null)
  const [enviando, setEnviando] = useState(false)

  const cliente = sessao && sessao.perfil === 'CLIENTE' && sessao.slug === slug ? sessao : null
  const token = cliente ? cliente.token : null
  const chave = slug + '|' + pedidoId

  useEffect(() => {
    if (!token) return undefined
    const busca = { ativo: true }
    meusPedidos()
      .then((pedidos) => {
        const pedido = (pedidos || []).find((p) => String(p.id) === String(pedidoId)) || null
        if (busca.ativo) setCarga({ chave, pedido, erro: null })
      })
      .catch((e) => busca.ativo && !ehSessaoVencida(e) && setCarga({ chave, pedido: null, erro: e.message }))
    return () => {
      busca.ativo = false
    }
  }, [chave, pedidoId, token])

  if (!cliente) {
    return <Navigate to={'/l/' + slug + '/entrar?volta=' + encodeURIComponent(pathname + search)} replace />
  }

  const base = '/l/' + slug
  const alugueis = enderecoVitrine(base + '/alugueis', retirada, devolucao)

  if (carga.chave !== chave) {
    return <main className="ac-com-abas" aria-busy="true" />
  }

  const pedido = carga.pedido
  const podeAssinar =
    pedido && pedido.status === 'APROVADO' &&
    (pedido.situacaoContrato === 'AGUARDANDO_CLIENTE' || pedido.situacaoContrato === 'ASSINADO_CLIENTE')

  if (!podeAssinar) {
    return (
      <main className="ac-com-abas">
        <div className="ac-coluna ac-calha" style={{ paddingTop: 48 }}>
          <Aviso tom="atencao" icone="alerta" titulo="Este pedido não tem contrato para assinar.">
            {carga.erro || 'Confira a situação do pedido em Meus aluguéis.'}
            <div className="ac-aviso-acao">
              <Botao variante="secundario" como={Link} to={alugueis}>
                Ver meus aluguéis
              </Botao>
            </div>
          </Aviso>
        </div>
      </main>
    )
  }

  function mudar(campo, valor) {
    setDados((atual) => ({ ...atual, [campo]: valor }))
    setErroDados(null)
  }

  async function gerar(e) {
    e.preventDefault()
    const erro = validarDadosContrato(dados)
    if (erro) {
      setErroDados(erro)
      return
    }
    setGerando(true)
    setErroDados(null)
    setBaixado(false)
    try {
      // Com a sessão vencida, gerarContrato lança SessaoVencida: os dados não são gravados de novo no aparelho
      const pdf = await gerarContrato(pedido.id, dados)
      lembrar(chaveLembrada, dados)
      baixarArquivo(pdf, 'contrato-pedido-' + pedido.id + '.pdf')
      setBaixado(true)
    } catch (e2) {
      if (ehSessaoVencida(e2)) return
      setErroDados(e2.message)
    } finally {
      setGerando(false)
    }
  }

  function escolherArquivo(e) {
    const escolhido = e.target.files && e.target.files[0] ? e.target.files[0] : null
    setArquivo(escolhido)
    setErroEnvio(escolhido ? conferirArquivoContrato(escolhido) : null)
  }

  async function enviar(e) {
    e.preventDefault()
    if (!arquivo) {
      setErroEnvio('Escolha o contrato assinado')
      return
    }
    const erro = conferirArquivoContrato(arquivo)
    if (erro) {
      setErroEnvio(erro)
      return
    }
    setEnviando(true)
    setErroEnvio(null)
    try {
      await enviarContratoAssinado(pedido.id, arquivo)
      navigate(alugueis, {
        state: { aviso: { tom: 'ok', titulo: 'Contrato enviado.', texto: 'Contrato enviado. Agora falta a assinatura da locadora.' } },
      })
    } catch (e2) {
      if (ehSessaoVencida(e2)) return
      setErroEnvio(e2.message)
      setEnviando(false)
    }
  }

  const mensagemAjuda =
    'Olá, ' + locadora.nome + '! Não estou conseguindo assinar o contrato do pedido nº ' + pedido.id + ' pelo gov.br.'

  return (
    <main className="ac-com-abas">
      <div className="ac-coluna">
        <BarraInterna
          titulo="Assinar contrato"
          subtitulo={'Pedido nº ' + pedido.id}
          aoVoltar={() => navigate(alugueis)}
        />

        <div className="ac-calha ac-contrato">
          <section className="ac-contrato-passo" aria-labelledby="contrato-passo-1">
            <h2 className="ac-bloco" id="contrato-passo-1">
              <span className="ac-contrato-numero" aria-hidden="true">1</span>
              Seus dados para o contrato
            </h2>
            <form className="ac-formulario" onSubmit={gerar} noValidate>
              <Campo
                rotulo="Endereço completo"
                autoComplete="street-address"
                value={dados.endereco}
                onChange={(e) => mudar('endereco', e.target.value)}
                maxLength={200}
                dica="Rua, número, bairro, cidade e estado"
              />
              <Campo
                rotulo="Número da CNH"
                inputMode="numeric"
                value={dados.cnh}
                onChange={(e) => mudar('cnh', e.target.value)}
                maxLength={14}
              />
              <Campo rotulo="RG" value={dados.rg} onChange={(e) => mudar('rg', e.target.value)} maxLength={20} />
              <p className="ac-contrato-nota">Esses dados vão só para dentro do contrato. O site não guarda; só este aparelho lembra para você não digitar de novo.</p>
              {erroDados && (
                <Aviso tom="atencao" icone="alerta" titulo="Não deu para gerar o contrato." role="alert">
                  {erroDados}
                </Aviso>
              )}
              {baixado && (
                <Aviso tom="ok" icone="check" titulo="Contrato baixado." role="status">
                  Agora assine pelo gov.br (passo 2).
                </Aviso>
              )}
              <Botao type="submit" bloco disabled={gerando}>
                {gerando ? 'Gerando…' : 'Gerar e baixar contrato'}
              </Botao>
            </form>
          </section>

          <section className="ac-contrato-passo" aria-labelledby="contrato-passo-2">
            <h2 className="ac-bloco" id="contrato-passo-2">
              <span className="ac-contrato-numero" aria-hidden="true">2</span>
              Assine pelo gov.br
            </h2>
            <ol className="ac-contrato-lista">
              <li>
                Abra o assinador do gov.br:{' '}
                <a className="ac-link" href={ASSINADOR} target="_blank" rel="noopener noreferrer">
                  assinador.iti.br
                </a>
              </li>
              <li>Entre com a sua conta gov.br.</li>
              <li>Escolha o contrato em PDF que você baixou no passo 1.</li>
              <li>Assine o contrato.</li>
              <li>Baixe o arquivo assinado.</li>
            </ol>
            <p className="ac-contrato-nota">
              Precisa de conta gov.br nível prata ou ouro. Se não conseguir, fale com a locadora pelo WhatsApp.
            </p>
            {locadora.whatsapp && (
              <Botao
                como="a"
                variante="secundario"
                bloco
                href={linkWhatsApp(locadora.whatsapp, mensagemAjuda)}
                target="_blank"
                rel="noopener noreferrer"
              >
                <Icone nome="whatsapp" />
                Falar com a locadora
              </Botao>
            )}
          </section>

          <section className="ac-contrato-passo" aria-labelledby="contrato-passo-3">
            <h2 className="ac-bloco" id="contrato-passo-3">
              <span className="ac-contrato-numero" aria-hidden="true">3</span>
              Envie o contrato assinado
            </h2>
            <form className="ac-formulario" onSubmit={enviar} noValidate>
              <Campo
                rotulo="Contrato assinado (PDF)"
                type="file"
                accept="application/pdf,.pdf"
                onChange={escolherArquivo}
                dica="PDF de até 10 MB"
              />
              {erroEnvio && (
                <Aviso tom="atencao" icone="alerta" titulo="Não deu para enviar o contrato." role="alert">
                  {erroEnvio}
                </Aviso>
              )}
              <Botao type="submit" bloco disabled={enviando}>
                {enviando ? 'Enviando…' : 'Enviar contrato assinado'}
              </Botao>
            </form>
          </section>
        </div>
      </div>
    </main>
  )
}

export default AssinarContrato
