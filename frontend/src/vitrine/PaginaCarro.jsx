import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { detalheAutomovel } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import { BotaoData } from '../ui/Campo'
import { EsqueletoCarro } from '../ui/Esqueleto'
import Icone from '../ui/Icone'
import { rotuloDoAdicional } from '../utils/adicionais'
import { categoriaPorCodigo } from '../utils/categorias'
import { paraParametro, rotuloData, rotuloDia } from '../utils/datas'
import { formatarPreco } from '../utils/dinheiro'
import { enderecoNoMapa } from '../utils/galeria'
import { documentosDoCarro, textoDisponibilidade } from '../utils/pedido'
import { enderecoVitrine } from '../utils/vitrine'
import AvisoDatasPassadas from './AvisoDatasPassadas'
import CaixaRegras from './CaixaRegras'
import { useDatasDaVitrine, useLocadora } from './contexto'
import GaleriaFotos from './GaleriaFotos'
import { NaDoca } from './LayoutVitrine'
import { useVoltar } from './navegacao'
import SeletorDatas from './SeletorDatas'

// Especificações em cartões: lugares, câmbio, malas e ar-condicionado (quando tem)
function especificacoes(carro) {
  const lista = []
  if (carro.lugares) lista.push({ icone: 'lugares', texto: carro.lugares + ' lugares' })
  lista.push({ icone: 'cambio', texto: carro.cambio === 'AUTOMATICO' ? 'Automático' : 'Manual' })
  if (carro.malas) lista.push({ icone: 'mala', texto: carro.malas + (carro.malas === 1 ? ' mala' : ' malas') })
  if (carro.arCondicionado) lista.push({ icone: 'ar', texto: 'Ar-condicionado' })
  return lista
}

// Página do carro (/l/:slug/carros/:id): galeria, especificações, datas com o total, o que está
// incluído, os documentos que a locadora pede e a barra de compra "Quero este carro" na doca.
function PaginaCarro() {
  const { slug, id } = useParams()
  const navigate = useNavigate()
  const voltar = useVoltar()
  const { retirada, devolucao, passaram, mudarDatas } = useDatasDaVitrine()
  const { locadora } = useLocadora()
  const [seletorAberto, setSeletorAberto] = useState(false)
  const [carga, setCarga] = useState({ chave: null, carro: null, erro: null })

  const textoRetirada = paraParametro(retirada)
  const textoDevolucao = paraParametro(devolucao)
  const chave = [slug, id, textoRetirada, textoDevolucao].join('|')

  useEffect(() => {
    const pedido = { ativo: true }
    detalheAutomovel(slug, id, textoRetirada, textoDevolucao)
      .then((carro) => pedido.ativo && setCarga({ chave, carro, erro: null }))
      .catch((erro) => pedido.ativo && setCarga({ chave, carro: null, erro }))
    return () => {
      pedido.ativo = false
    }
  }, [slug, id, textoRetirada, textoDevolucao, chave])

  const base = '/l/' + slug
  // Ao trocar as datas, o carro anterior continua na tela até o novo total chegar
  const carro = carga.carro

  if (carga.erro) {
    const naoExiste = carga.erro.status === 404
    return (
      <main className="ac-com-abas">
        <div className="ac-coluna ac-calha" style={{ paddingTop: 48 }}>
          <Aviso tom="atencao" icone="alerta" titulo={naoExiste ? 'Não encontramos este carro.' : 'Não deu para abrir o carro.'}>
            {naoExiste ? 'Ele pode ter saído da frota.' : carga.erro.message}
            <div className="ac-aviso-acao">
              <Botao variante="secundario" como={Link} to={enderecoVitrine(base + '/carros', retirada, devolucao)}>
                Ver outros carros
              </Botao>
            </div>
          </Aviso>
        </div>
      </main>
    )
  }

  if (!carro) {
    return (
      <main className="ac-com-doca" aria-busy="true">
        <div className="ac-coluna">
          <p className="ac-so-leitor" role="status">
            Carregando o carro…
          </p>
          <EsqueletoCarro />
        </div>
      </main>
    )
  }

  const nome = carro.marca + ' ' + carro.modelo
  const categoria = categoriaPorCodigo(carro.categoria)
  const livre = carro.livre !== false
  const documentos = documentosDoCarro(carro)
  const temCaucao = Boolean(carro.caucao) || (carro.documentosExigidos || []).includes('CAUCAO')
  const itens = carro.itensIncluidos || []
  const adicionais = carro.adicionais || []
  const quantidade = carro.quantidadeDiarias
  const endereco = (locadora?.endereco || '').trim()

  return (
    <main className="ac-com-doca" aria-busy={carga.chave !== chave}>
      <div className="ac-coluna">
        <GaleriaFotos
          key={carro.id}
          carro={carro}
          aoVoltar={() =>
            voltar(enderecoVitrine(base + '/carros', retirada, devolucao, { categoria: carro.categoria }))
          }
        />

        <div className="ac-carro-sec">
          <div className="ac-carro-titulo">
            <div>
              <h1 className="ac-headline">{nome}</h1>
              <span>{[carro.ano, categoria?.nome, carro.cor].filter(Boolean).join(' · ')}</span>
            </div>
            <div className="ac-preco">
              <b>{formatarPreco(carro.valorDiaria)}</b>
              <span>por dia</span>
            </div>
          </div>

          <ul className={'ac-specs ac-cat-' + (categoria?.classe || 'todos')}>
            {especificacoes(carro).map((spec) => (
              <li className="ac-spec" key={spec.icone}>
                <Icone nome={spec.icone} />
                {spec.texto}
              </li>
            ))}
          </ul>

          <h2 className="ac-bloco">Quando você vai usar?</h2>
          {passaram && <AvisoDatasPassadas className="ac-aviso-datas-carro" aoEscolher={() => setSeletorAberto(true)} />}
          <div className="ac-datas">
            <BotaoData rotulo="Retirada" valor={rotuloData(retirada)} onClick={() => setSeletorAberto(true)} />
            <BotaoData rotulo="Devolução" valor={rotuloData(devolucao)} onClick={() => setSeletorAberto(true)} />
          </div>
          <div aria-live="polite">
            {livre ? (
              <Aviso tom="ok" titulo="Livre nessas datas">
                {textoDisponibilidade(
                  quantidade,
                  carro.valorDiaria,
                  carro.valorTotal,
                  carro.descontoPct,
                  carro.valorDesconto,
                  carro.faixaDescontoDias,
                )}
              </Aviso>
            ) : (
              <Aviso tom="atencao" titulo="Alugado nessas datas">
                {carro.livreAPartirDe
                  ? 'Livre a partir de ' + rotuloDia(carro.livreAPartirDe) + '. Escolha outras datas para alugar.'
                  : 'Escolha outras datas para alugar.'}
              </Aviso>
            )}
          </div>

          {itens.length > 0 && (
            <>
              <h2 className="ac-bloco">O que está incluído</h2>
              <ul className="ac-itens ac-itens-ok">
                {itens.map((item) => (
                  <li key={item}>
                    <Icone nome="check" tamanho={18} espessura={2.2} />
                    {item}
                  </li>
                ))}
              </ul>
            </>
          )}

          {adicionais.length > 0 && (
            <>
              <h2 className="ac-bloco">Adicionais disponíveis</h2>
              <ul className="ac-itens">
                {adicionais.map((adicional) => (
                  <li key={adicional.id}>
                    <Icone nome="ponto" tamanho={18} />
                    {rotuloDoAdicional(adicional)}
                  </li>
                ))}
              </ul>
              <p className="ac-nota">Você escolhe na revisão do pedido.</p>
            </>
          )}

          {endereco && (
            <>
              <h2 className="ac-bloco">Retirada e devolução</h2>
              <p className="ac-retirada">
                <span>{endereco}</span>
                <a href={enderecoNoMapa(endereco)} target="_blank" rel="noopener noreferrer">
                  Ver no mapa
                </a>
              </p>
            </>
          )}

          <CaixaRegras regras={locadora?.regras} />

          {(documentos.length > 0 || temCaucao) && (
            <>
              <h2 className="ac-bloco">Para alugar, a locadora pede</h2>
              <ul className="ac-itens">
                {documentos.map((doc) => (
                  <li key={doc.texto}>
                    <Icone nome={doc.icone} tamanho={18} />
                    {doc.texto}
                  </li>
                ))}
                {temCaucao && (
                  <li>
                    <Icone nome="dinheiro" tamanho={18} />
                    <span>
                      {carro.caucao ? 'Caução de ' + formatarPreco(carro.caucao) : 'Caução'}, combinada na retirada
                      <small className="ac-item-explica">
                        Valor que fica reservado e volta no fim do aluguel.
                      </small>
                    </span>
                  </li>
                )}
              </ul>
              <p className="ac-nota">
                Você manda os documentos direto para a locadora pelo WhatsApp depois de fazer o pedido. Nada fica
                salvo no site.
              </p>
            </>
          )}
        </div>
      </div>

      <NaDoca>
        <div className="ac-porta-chaves">
          <div className="ac-porta-chaves-texto ac-barra-compra-total">
            <b>{formatarPreco(carro.valorTotal)}</b>
            <span>total · {quantidade + (quantidade === 1 ? ' diária' : ' diárias')}</span>
          </div>
          {livre ? (
            // O carro já carregado vai junto: a revisão aparece na hora e só confere os valores
            <Botao
              onClick={() =>
                navigate(enderecoVitrine(base + '/pedir/' + carro.id, retirada, devolucao), {
                  state: { carro, chave: carga.chave },
                })
              }
            >
              Quero este carro
            </Botao>
          ) : (
            <Botao onClick={() => setSeletorAberto(true)}>Mudar datas</Botao>
          )}
        </div>
      </NaDoca>

      {seletorAberto && (
        <SeletorDatas
          retirada={retirada}
          devolucao={devolucao}
          aoFechar={() => setSeletorAberto(false)}
          aoEscolher={(r, d) => {
            mudarDatas(r, d)
            setSeletorAberto(false)
          }}
        />
      )}
    </main>
  )
}

export default PaginaCarro
