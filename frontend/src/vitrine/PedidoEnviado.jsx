import { useEffect, useState } from 'react'
import { Link, Navigate, useLocation, useParams } from 'react-router-dom'
import { detalheAutomovel, meusPedidos, ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import { Chaveiro } from '../ui/Etiqueta'
import Icone from '../ui/Icone'
import { formatarPreco } from '../utils/dinheiro'
import { linhasDoResumo } from '../utils/pedido'
import { enderecoVitrine } from '../utils/vitrine'
import { linkWhatsApp, mensagemDocumentos } from '../utils/whatsapp'
import { useDatasDaVitrine, useLocadora } from './contexto'

// Busca o pedido entre os do cliente (não há rota de um pedido só) e o nome simplificado do carro
// na vitrine (o pedido traz o nome cru da FIPE). Sem o carro na vitrine, fica o nome do pedido.
async function carregarPedido(slug, pedidoId) {
  const pedidos = await meusPedidos()
  const pedido = (pedidos || []).find((p) => String(p.id) === String(pedidoId))
  if (!pedido) return null
  const carro = await detalheAutomovel(slug, pedido.automovelId).catch(() => null)
  return carro ? { ...pedido, marca: carro.marca, modelo: carro.modelo, ano: carro.ano } : pedido
}

// Pedido enviado (/l/:slug/pedido/:pedidoId): "Pedido enviado" ou "Pedido aprovado", o número e o
// resumo, o botão "Enviar documentos pelo WhatsApp" e o link para "Meus aluguéis".
function PedidoEnviado({ sessao }) {
  const { slug, pedidoId } = useParams()
  const { pathname, search } = useLocation()
  const { locadora } = useLocadora()
  const { retirada, devolucao } = useDatasDaVitrine()
  const [carga, setCarga] = useState({ chave: null, pedido: null, erro: null })

  const cliente = sessao && sessao.perfil === 'CLIENTE' && sessao.slug === slug ? sessao : null
  const token = cliente ? cliente.token : null
  const chave = slug + '|' + pedidoId

  useEffect(() => {
    if (!token) return undefined
    const pedido = { ativo: true }
    carregarPedido(slug, pedidoId)
      .then((encontrado) => pedido.ativo && setCarga({ chave, pedido: encontrado, erro: null }))
      .catch((e) => pedido.ativo && !ehSessaoVencida(e) && setCarga({ chave, pedido: null, erro: e.message }))
    return () => {
      pedido.ativo = false
    }
  }, [slug, pedidoId, chave, token])

  if (!cliente) {
    return <Navigate to={'/l/' + slug + '/entrar?volta=' + encodeURIComponent(pathname + search)} replace />
  }

  const base = '/l/' + slug
  const alugueis = enderecoVitrine(base + '/alugueis', retirada, devolucao)

  if (carga.chave !== chave) {
    return <main className="ac-com-abas" aria-busy="true" />
  }

  const pedido = carga.pedido
  if (!pedido) {
    return (
      <main className="ac-com-abas">
        <div className="ac-coluna ac-calha" style={{ paddingTop: 48 }}>
          <Aviso tom="atencao" icone="alerta" titulo="Não encontramos este pedido.">
            {carga.erro || 'Confira em Meus aluguéis.'}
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

  const aprovado = pedido.status === 'APROVADO'
  const nome = pedido.marca ? pedido.marca + ' ' + pedido.modelo + ' ' + pedido.ano : pedido.automovelDescricao

  return (
    <main className="ac-com-abas">
      <div className={'ac-coluna ac-calha ac-enviado' + (aprovado ? ' ac-enviado-aprovado' : '')}>
        <span className="ac-enviado-icone">
          <Icone nome="check" tamanho={32} espessura={2.4} />
        </span>
        <h1 className="ac-headline">{aprovado ? 'Pedido aprovado' : 'Pedido enviado'}</h1>
        <p>
          {aprovado
            ? 'Agora é só mandar os documentos e combinar a retirada com a locadora.'
            : 'A locadora confere seus documentos e responde pelo WhatsApp se aprova.'}
        </p>
        <p className="ac-rotulo">Pedido nº {pedido.id}</p>

        <Chaveiro
          categoria={pedido.categoria}
          numero={pedido.numeroFrota}
          nome={nome}
          linhas={linhasDoResumo(pedido)}
          total={formatarPreco(pedido.valorTotal)}
        />

        <div className="ac-enviado-acoes">
          {locadora.whatsapp && (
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
          <Link className="ac-link" to={alugueis}>
            Ver meus aluguéis
          </Link>
        </div>
      </div>
    </main>
  )
}

export default PedidoEnviado
