import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { meusPedidos, ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Icone from '../ui/Icone'
import { BarraInterna } from '../ui/TopoLocadora'
import ResumoExtras from '../components/ResumoExtras'
import { temResumoDeExtras } from '../utils/extras'
import { statusDoAluguel } from '../utils/aluguel'
import { rotuloDia } from '../utils/datas'
import { avisoSemComprovante, comprovanteDisponivel, frasesDoComprovante, linhasDoComprovante } from '../utils/pagamento'
import { enderecoVitrine } from '../utils/vitrine'
import { useDatasDaVitrine, useLocadora } from './contexto'

// Comprovante do pedido (/l/:slug/pedido/:pedidoId/comprovante): uma folha para imprimir ou salvar em PDF
// pelo navegador. Mostra o pedido como foi gravado: as regras e o desconto daquele momento.
function Comprovante({ sessao }) {
  const { slug, pedidoId } = useParams()
  const navigate = useNavigate()
  const { locadora } = useLocadora()
  const { retirada, devolucao } = useDatasDaVitrine()
  const [carga, setCarga] = useState({ chave: null, pedido: null, erro: null })
  const chave = slug + '|' + pedidoId + '|' + sessao.token

  useEffect(() => {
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
  }, [chave, pedidoId])

  const alugueis = enderecoVitrine('/l/' + slug + '/alugueis', retirada, devolucao)

  if (carga.chave !== chave) {
    return <main className="ac-com-abas" aria-busy="true" />
  }

  const { pedido } = carga
  if (!pedido || !comprovanteDisponivel(pedido)) {
    return (
      <main className="ac-com-abas">
        <div className="ac-coluna ac-calha" style={{ paddingTop: 48 }}>
          <Aviso tom="atencao" icone="alerta" titulo="Este pedido ainda não tem comprovante.">
            {carga.erro || avisoSemComprovante(pedido)}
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

  const regras = frasesDoComprovante(pedido.regras)
  const status = statusDoAluguel(pedido.status)
  const valor = linhasDoComprovante(pedido)

  return (
    <main className="ac-com-abas ac-comprovante-pagina">
      <div className="ac-coluna">
        <BarraInterna titulo="Comprovante" subtitulo={'Pedido nº ' + pedido.id} aoVoltar={() => navigate(alugueis)} className="ac-nao-imprimir" />

        <div className="ac-calha ac-comprovante-fundo">
          <article className="ac-comprovante" aria-label={'Comprovante do pedido nº ' + pedido.id}>
            <header className="ac-comprovante-topo">
              <p className="ac-comprovante-locadora">{locadora.nome}</p>
              {locadora.endereco && <p>{locadora.endereco}</p>}
              {locadora.telefone && <p>Telefone: {locadora.telefone}</p>}
              <h1 className="ac-comprovante-titulo">Comprovante do pedido nº {pedido.id}</h1>
              {pedido.criadoEm && <p>Pedido feito em {rotuloDia(pedido.criadoEm)}</p>}
              <p className="ac-comprovante-situacao">
                <Icone nome={status.icone} tamanho={16} />
                {status.texto}
              </p>
            </header>

            <section aria-labelledby="comprovante-carro">
              <h2 className="ac-comprovante-secao" id="comprovante-carro">
                Carro e cliente
              </h2>
              <dl className="ac-aluguel-linhas ac-comprovante-linhas">
                <div>
                  <dt>Carro</dt>
                  <dd>{pedido.automovelDescricao}</dd>
                </div>
                {pedido.numeroFrota != null && (
                  <div>
                    <dt>Número na frota</dt>
                    <dd>{'Nº ' + String(pedido.numeroFrota).padStart(2, '0')}</dd>
                  </div>
                )}
                <div>
                  <dt>Cliente</dt>
                  <dd>{sessao.nome}</dd>
                </div>
              </dl>
            </section>

            <section aria-labelledby="comprovante-valores">
              <h2 className="ac-comprovante-secao" id="comprovante-valores">
                Datas e valores
              </h2>
              <dl className="ac-aluguel-linhas ac-comprovante-linhas">
                {valor.map(([rotulo, texto]) => (
                  <div key={rotulo}>
                    <dt>{rotulo}</dt>
                    <dd className={rotulo === 'Total' ? 'ac-aluguel-total' : undefined}>{texto}</dd>
                  </div>
                ))}
              </dl>
            </section>

            {temResumoDeExtras(pedido) && (
              <section aria-labelledby="comprovante-extras">
                <h2 className="ac-comprovante-secao" id="comprovante-extras">
                  Retirada, devolução e extras
                </h2>
                <ResumoExtras pedido={pedido} className="ac-comprovante-linhas" />
              </section>
            )}

            {regras.length > 0 && (
              <section aria-labelledby="comprovante-regras">
                <h2 className="ac-comprovante-secao" id="comprovante-regras">
                  Regras do aluguel
                </h2>
                <ul className="ac-comprovante-regras">
                  {regras.map((frase) => (
                    <li key={frase}>{frase}</li>
                  ))}
                </ul>
              </section>
            )}

            <p className="ac-comprovante-rodape">
              Este comprovante registra o pedido como foi feito. O site não processa pagamento: o valor é combinado e recebido pela locadora.
            </p>
          </article>

          <div className="ac-nao-imprimir">
            <Botao bloco onClick={() => window.print()}>
              <Icone nome="documento" tamanho={18} />
              Imprimir ou salvar em PDF
            </Botao>
          </div>
        </div>
      </div>
    </main>
  )
}

export default Comprovante
