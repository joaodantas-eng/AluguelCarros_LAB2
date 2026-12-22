import { Suspense, useContext, useEffect, useMemo, useState } from 'react'
import { createPortal } from 'react-dom'
import { Outlet, useLocation, useParams } from 'react-router-dom'
import { buscarLocadora } from '../services/api'
import Aviso from '../ui/Aviso'
import BarraAbas from '../ui/BarraAbas'
import Carregando from '../ui/Carregando'
import LimiteDeErro from '../ui/LimiteDeErro'
import { aplicarAba, restaurarAba, tituloDaAba } from '../utils/aba'
import { aplicarLinksDoApp, linksDoApp } from '../utils/app'
import { aplicarTema } from '../utils/tema'
import { enderecoVitrine } from '../utils/vitrine'
import { ContextoVitrine, useDatasDaVitrine } from './contexto'
import { useRolagemDaVitrine } from './navegacao'

// Vitrine pública da locadora (/l/:slug): carrega a locadora, aplica a cor dela, mostra a barra
// de abas e entrega a locadora às telas filhas pelo contexto (useLocadora e useDatasDaVitrine,
// em ./contexto).

// Põe o conteúdo (o porta-chaves) na doca fixa, logo acima das abas
export function NaDoca({ children }) {
  const { vaga } = useContext(ContextoVitrine)
  return vaga ? createPortal(children, vaga) : null
}

function LayoutVitrine() {
  const { slug } = useParams()
  const { pathname } = useLocation()
  const { retirada, devolucao } = useDatasDaVitrine()
  const [carga, setCarga] = useState({ slug: null, locadora: null, erro: null })
  const [vaga, setVaga] = useState(null)
  useRolagemDaVitrine()

  useEffect(() => {
    let ativo = true
    buscarLocadora(slug)
      .then((locadora) => {
        if (!ativo) return
        aplicarTema(locadora.tema)
        setCarga({ slug, locadora, erro: null })
      })
      .catch((erro) => {
        if (ativo) setCarga({ slug, locadora: null, erro })
      })
    return () => {
      ativo = false
    }
  }, [slug])

  // Título e ícone da aba com a marca da locadora; ao sair da vitrine, volta ao AlugaCar
  const nomeLocadora = carga.locadora ? carga.locadora.nome : null
  const logoLocadora = carga.locadora ? carga.locadora.logoUrl : null
  useEffect(() => {
    if (!nomeLocadora) return undefined
    aplicarAba(tituloDaAba(nomeLocadora), logoLocadora)
    return restaurarAba
  }, [nomeLocadora, logoLocadora])

  // Instalar como app: manifest e ícone da locadora no <head> (só de locadora que existe); ao sair, saem
  const slugCarregado = carga.locadora ? carga.locadora.slug : null
  useEffect(() => {
    if (!slugCarregado) return undefined
    return aplicarLinksDoApp(linksDoApp(slugCarregado))
  }, [slugCarregado])

  const contexto = useMemo(() => ({ locadora: carga.locadora, vaga }), [carga.locadora, vaga])

  if (carga.slug !== slug) {
    return <div className="ac" aria-busy="true" />
  }

  if (carga.erro) {
    const naoExiste = carga.erro.status === 404
    return (
      <div className="ac">
        <main className="ac-coluna ac-calha" style={{ paddingTop: 48 }}>
          <Aviso
            tom="atencao"
            icone="alerta"
            titulo={naoExiste ? 'Não encontramos esta locadora.' : 'Não deu para abrir a vitrine.'}
          >
            {naoExiste ? 'Confira o endereço que você recebeu.' : carga.erro.message}
          </Aviso>
        </main>
      </div>
    )
  }

  const base = '/l/' + slug
  const caminho = pathname.replace(/\/$/, '')
  const naAjuda = caminho.endsWith('/ajuda') || caminho.endsWith('/privacidade')
  const nosAlugueis = caminho.endsWith('/alugueis') || caminho.endsWith('/perfil')
  const abas = [
    { rotulo: 'Início', icone: 'inicio', para: enderecoVitrine(base, retirada, devolucao), ativa: !naAjuda && !nosAlugueis },
    { rotulo: 'Meus aluguéis', icone: 'chave', para: enderecoVitrine(base + '/alugueis', retirada, devolucao), ativa: nosAlugueis },
    { rotulo: 'Ajuda', icone: 'ajuda', para: enderecoVitrine(base + '/ajuda', retirada, devolucao), ativa: naAjuda },
  ]

  return (
    <ContextoVitrine.Provider value={contexto}>
      <div className="ac">
        <LimiteDeErro inicio={base}>
          <Suspense fallback={<Carregando />}>
            <Outlet />
          </Suspense>
        </LimiteDeErro>
        <BarraAbas abas={abas} acima={<div className="ac-doca-vaga" ref={setVaga} />} />
      </div>
    </ContextoVitrine.Provider>
  )
}

export default LayoutVitrine
