import { useEffect, useState } from 'react'
import { Link, useParams, useSearchParams } from 'react-router-dom'
import { listarAutomoveisVitrine } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import CartaoCarro from '../ui/CartaoCarro'
import Chip, { Chips } from '../ui/Chip'
import { EsqueletoCartoes } from '../ui/Esqueleto'
import { BarraInterna } from '../ui/TopoLocadora'
import { CATEGORIAS, categoriaPorCodigo } from '../utils/categorias'
import { diarias, paraParametro } from '../utils/datas'
import {
  contagemLivres,
  enderecoVitrine,
  ordenarCarros,
  rotuloPeriodo,
  semFiltros,
  temFiltros,
  tituloDaCategoria,
} from '../utils/vitrine'
import AvisoDatasPassadas from './AvisoDatasPassadas'
import { useDatasDaVitrine } from './contexto'
import { useVoltar } from './navegacao'
import SeletorDatas from './SeletorDatas'

const ORDENS = [
  { valor: 'menor', rotulo: 'Menor preço' },
  { valor: 'maior', rotulo: 'Maior preço' },
  { valor: 'novo', rotulo: 'Mais novo' },
]

// Carros da categoria: chips de categoria e "Automático", ordenação e os cartões
// (os livres primeiro). Filtros e busca ficam na URL, junto com as datas.
function Categoria() {
  const { slug } = useParams()
  const voltar = useVoltar()
  const [parametros, setParametros] = useSearchParams()
  const { retirada, devolucao, passaram, mudarDatas } = useDatasDaVitrine()
  const [seletorAberto, setSeletorAberto] = useState(false)
  const [carga, setCarga] = useState({ chave: null, carros: [], erro: null })

  const categoria = categoriaPorCodigo(parametros.get('categoria'))?.codigo || null
  const automatico = parametros.get('cambio') === 'AUTOMATICO'
  const ordem = ORDENS.some((o) => o.valor === parametros.get('ordem')) ? parametros.get('ordem') : 'menor'
  const busca = (parametros.get('busca') || '').trim()
  const textoRetirada = paraParametro(retirada)
  const textoDevolucao = paraParametro(devolucao)
  const cambio = automatico ? 'AUTOMATICO' : null
  const chave = [slug, categoria, cambio, busca, textoRetirada, textoDevolucao].join('|')

  useEffect(() => {
    const pedido = { ativo: true }
    listarAutomoveisVitrine(slug, { categoria, cambio, busca, retirada: textoRetirada, devolucao: textoDevolucao })
      .then((carros) => pedido.ativo && setCarga({ chave, carros, erro: null }))
      .catch((erro) => pedido.ativo && setCarga({ chave, carros: [], erro: erro.message }))
    return () => {
      pedido.ativo = false
    }
  }, [slug, categoria, cambio, busca, textoRetirada, textoDevolucao, chave])

  // Troca um filtro na URL sem criar uma entrada nova no histórico para cada toque
  function mudarFiltro(nome, valor) {
    setParametros(
      (atuais) => {
        const proximos = new URLSearchParams(atuais)
        if (valor) proximos.set(nome, valor)
        else proximos.delete(nome)
        return proximos
      },
      { replace: true },
    )
  }

  function limparFiltros() {
    setParametros((atuais) => semFiltros(atuais), { replace: true })
  }

  const base = '/l/' + slug
  const carregando = carga.chave !== chave
  const carros = ordenarCarros(carga.carros, ordem)
  const livres = carros.filter((c) => c.livre !== false).length
  const quantidade = diarias(retirada, devolucao)
  // Primeira carga (ou nada na tela ainda): a forma dos cartões no lugar da lista
  const esqueleto = carregando && !carga.erro && carros.length === 0
  const mudarDatasBotao = (
    <Botao variante="secundario" onClick={() => setSeletorAberto(true)}>
      Mudar datas
    </Botao>
  )

  return (
    <main className="ac-com-abas">
      <div className="ac-coluna">
        <BarraInterna
          titulo={tituloDaCategoria(categoria)}
          subtitulo={
            rotuloPeriodo(retirada, devolucao) + ' · ' + quantidade + (quantidade === 1 ? ' diária' : ' diárias')
          }
          aoVoltar={() => voltar(enderecoVitrine(base, retirada, devolucao))}
          acao={
            <Botao variante="fantasma" onClick={() => setSeletorAberto(true)}>
              Mudar datas
            </Botao>
          }
        />

        {passaram && (
          <div className="ac-calha ac-aviso-datas">
            <AvisoDatasPassadas aoEscolher={() => setSeletorAberto(true)} />
          </div>
        )}

        <Chips rotulo="Filtros" className="ac-calha ac-chips-categoria">
          {CATEGORIAS.map((c) => (
            <Chip
              key={c.codigo}
              categoria={c.codigo}
              selecionado={categoria === c.codigo}
              onClick={() => mudarFiltro('categoria', categoria === c.codigo ? null : c.codigo)}
            >
              {c.nome}
            </Chip>
          ))}
          <Chip selecionado={automatico} onClick={() => mudarFiltro('cambio', automatico ? null : 'AUTOMATICO')}>
            Automático
          </Chip>
        </Chips>

        <div className="ac-calha">
          {busca && (
            <div className="ac-busca-ativa">
              <span>
                Busca: <b>{busca}</b>
              </span>
              <button type="button" className="ac-link" onClick={() => mudarFiltro('busca', null)}>
                Limpar busca
              </button>
            </div>
          )}

          {/* Sem nenhum carro, a contagem e a ordenação dão lugar ao aviso abaixo */}
          {(carregando || carros.length > 0) && (
            <div className="ac-ordem">
              <p aria-live="polite">
                {esqueleto ? 'Procurando carros…' : contagemLivres(livres)}
              </p>
              <select
                aria-label="Ordenar"
                value={ordem}
                onChange={(e) => mudarFiltro('ordem', e.target.value === 'menor' ? null : e.target.value)}
              >
                {ORDENS.map((o) => (
                  <option key={o.valor} value={o.valor}>
                    {o.rotulo}
                  </option>
                ))}
              </select>
            </div>
          )}

          {carga.erro && (
            <Aviso tom="atencao" titulo="Não deu para carregar os carros">
              {carga.erro}
            </Aviso>
          )}

          {!carga.erro && !carregando && carros.length === 0 && (
            <div className="ac-vazio">
              <p>
                {busca
                  ? 'Nenhum carro encontrado para “' + busca + '”.'
                  : temFiltros(parametros)
                    ? 'Nenhum carro com esses filtros.'
                    : 'Nenhum carro na frota por enquanto.'}
              </p>
              {temFiltros(parametros) && (
                <div className="ac-vazio-acao">
                  <Botao variante="secundario" onClick={limparFiltros}>
                    Limpar filtros
                  </Botao>
                </div>
              )}
            </div>
          )}

          {esqueleto && <EsqueletoCartoes />}

          <ul className="ac-pilha" aria-busy={carregando}>
            {carros.map((carro) => (
              <li key={carro.id}>
                {carro.livre === false ? (
                  <CartaoCarro carro={carro} acao={mudarDatasBotao} />
                ) : (
                  <CartaoCarro
                    carro={carro}
                    como={Link}
                    to={enderecoVitrine(base + '/carros/' + carro.id, retirada, devolucao)}
                  />
                )}
              </li>
            ))}
          </ul>
        </div>
      </div>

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

export default Categoria
