import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { resumoVitrine, sessaoSalva } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import { BotaoData, Busca } from '../ui/Campo'
import Etiqueta from '../ui/Etiqueta'
import FotoCarro from '../ui/FotoCarro'
import Icone from '../ui/Icone'
import TopoLocadora from '../ui/TopoLocadora'
import { CATEGORIAS, categoriaPorCodigo } from '../utils/categorias'
import { paraParametro, rotuloData } from '../utils/datas'
import { formatarPreco } from '../utils/dinheiro'
import { detalhesDoCarro } from '../utils/formatar'
import { enderecoVitrine, nomePlural, primeiroNome, rotuloPeriodo } from '../utils/vitrine'
import { useDatasDaVitrine, useLocadora } from './contexto'
import { NaDoca } from './LayoutVitrine'
import SeletorDatas from './SeletorDatas'

function textoLivres(livres) {
  return livres === 1 ? '1 livre' : livres + ' livres'
}

// Props da etiqueta a partir do resumo (sem resumo ainda, só o nome e a frase)
function dadosDaEtiqueta(resumo, frase) {
  if (!resumo) return { frase }
  if (resumo.livres === 0) return { frase: 'Nenhum livre nessas datas', canto: '0 livres' }
  return { frase, canto: textoLivres(resumo.livres), desde: resumo.desdeDiaria }
}

// Início da locadora: topo com as datas, busca, as 4 etiquetas, "Mais alugados" e o porta-chaves.
function Inicio() {
  const { slug } = useParams()
  const navigate = useNavigate()
  const { locadora } = useLocadora()
  const { retirada, devolucao, mudarDatas } = useDatasDaVitrine()
  const [escolhida, setEscolhida] = useState(null) // código da categoria; null = "Ver todos"
  const [seletorAberto, setSeletorAberto] = useState(false)
  const [termo, setTermo] = useState('')
  const [carga, setCarga] = useState({ chave: null, resumo: null, erro: null })

  const textoRetirada = paraParametro(retirada)
  const textoDevolucao = paraParametro(devolucao)
  const chave = slug + '|' + textoRetirada + '|' + textoDevolucao

  useEffect(() => {
    const pedido = { ativo: true }
    resumoVitrine(slug, textoRetirada, textoDevolucao)
      .then((resumo) => pedido.ativo && setCarga({ chave, resumo, erro: null }))
      .catch((erro) => pedido.ativo && setCarga({ chave, resumo: null, erro: erro.message }))
    return () => {
      pedido.ativo = false
    }
  }, [slug, textoRetirada, textoDevolucao, chave])

  // Enquanto as datas novas carregam, as contagens antigas continuam na tela
  const resumo = carga.resumo
  const base = '/l/' + slug

  const sessao = sessaoSalva()
  const cliente = sessao && sessao.perfil === 'CLIENTE' && sessao.slug === slug ? sessao : null
  const acaoTopo = cliente ? (
    <Botao variante="fantasma" como={Link} to={base + '/perfil'}>
      <Icone nome="usuario" tamanho={18} />
      {primeiroNome(cliente.nome)}
    </Botao>
  ) : (
    <Botao variante="fantasma" como={Link} to={base + '/entrar'}>
      Entrar
    </Botao>
  )

  function buscar(evento) {
    evento.preventDefault()
    navigate(enderecoVitrine(base + '/carros', retirada, devolucao, { busca: termo.trim() }))
  }

  const categoria = categoriaPorCodigo(escolhida)
  const destino = enderecoVitrine(base + '/carros', retirada, devolucao, { categoria: escolhida })

  return (
    <main className="ac-com-doca">
      <div className="ac-coluna">
        <TopoLocadora
          locadora={locadora}
          acao={acaoTopo}
          titulo="Escolha seu carro e pegue a chave"
          lead="Veja o preço por dia e o total antes de pedir."
        >
          <div className="ac-datas">
            <BotaoData rotulo="Retirada" valor={rotuloData(retirada)} onClick={() => setSeletorAberto(true)} />
            <BotaoData rotulo="Devolução" valor={rotuloData(devolucao)} onClick={() => setSeletorAberto(true)} />
          </div>
        </TopoLocadora>

        <form className="ac-calha ac-busca-inicio" role="search" onSubmit={buscar}>
          <Busca
            rotulo="Buscar carro"
            placeholder="Buscar modelo ou marca, ex.: Onix"
            value={termo}
            onChange={(e) => setTermo(e.target.value)}
            enterKeyHint="search"
          />
        </form>

        <h2 className="ac-secao">Que tipo de carro você procura?</h2>
        {carga.erro && (
          <div className="ac-calha ac-pilha" style={{ marginBottom: 12 }}>
            <Aviso tom="atencao" titulo="Não deu para carregar os carros">
              {carga.erro}
            </Aviso>
          </div>
        )}
        <div className="ac-etiquetas ac-calha" aria-busy={carga.chave !== chave}>
          {CATEGORIAS.map((c) => (
            <Etiqueta
              key={c.codigo}
              categoria={c.codigo}
              nome={c.nome}
              {...dadosDaEtiqueta(
                resumo?.categorias.find((r) => r.categoria === c.codigo),
                c.frase,
              )}
              selecionada={escolhida === c.codigo}
              onClick={() => setEscolhida(c.codigo)}
            />
          ))}
          <Etiqueta
            nome="Ver todos"
            {...dadosDaEtiqueta(resumo?.todos, 'Toda a frota')}
            selecionada={escolhida === null}
            onClick={() => setEscolhida(null)}
          />
        </div>

        {resumo && resumo.maisAlugados.length > 0 && (
          <>
            <h2 className="ac-secao">Mais alugados</h2>
            <div className="ac-calha">
              <ul className="ac-lista">
                {resumo.maisAlugados.map((carro) => {
                  const nome = carro.marca + ' ' + carro.modelo
                  return (
                    <li key={carro.id}>
                      <Link
                        className="ac-lista-item"
                        to={enderecoVitrine(base + '/carros/' + carro.id, retirada, devolucao)}
                      >
                        <span className="ac-miniatura">
                          <FotoCarro url={carro.capaUrl} categoria={carro.categoria} nome={nome} aviso={false} />
                        </span>
                        <span className="ac-lista-texto">
                          <b>
                            {nome} {carro.ano}
                          </b>
                          <span>
                            {categoriaPorCodigo(carro.categoria)?.nome} · {detalhesDoCarro(carro)}
                          </span>
                        </span>
                        <span className="ac-lista-preco">
                          <b>{formatarPreco(carro.valorDiaria)}</b>
                          <span>por dia</span>
                        </span>
                      </Link>
                    </li>
                  )
                })}
              </ul>
            </div>
          </>
        )}
      </div>

      <NaDoca>
        <div className={'ac-porta-chaves ac-cat-' + (categoria?.classe || 'todos')}>
          <span className="ac-porta-chaves-argola" aria-hidden="true">
            <Icone nome="chave" tamanho={22} espessura={2.2} />
          </span>
          <span className="ac-porta-chaves-texto" aria-live="polite">
            <small>Sua chave · {rotuloPeriodo(retirada, devolucao)}</small>
            <b>{categoria ? 'Categoria: ' + categoria.nome : 'Toda a frota'}</b>
          </span>
          <Botao como={Link} to={destino}>
            {categoria ? 'Ver ' + nomePlural(escolhida) : 'Ver carros'}
          </Botao>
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

export default Inicio
