import { Suspense, useCallback, useEffect, useState } from 'react'
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { buscarConfiguracoes, resumoDoDia, sair, ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Icone from '../ui/Icone'
import Carregando from '../ui/Carregando'
import Folha from '../ui/Folha'
import LimiteDeErro from '../ui/LimiteDeErro'
import LogoLocadora from '../ui/LogoLocadora'
import { aplicarAba, restaurarAba } from '../utils/aba'
import { aplicarLinksDoApp, linksDoApp } from '../utils/app'
import { abasDoCelular, itensDoMais, maisEstaAtivo, navegacaoDaEquipe, tituloDaEquipe } from '../utils/equipe'
import { aplicarTema } from '../utils/tema'

const INTERVALO_DO_RESUMO = 60 * 1000

// Um item da navegação (barra lateral ou aba do celular). Pedidos leva o selo com os que esperam resposta.
function ItemDaNavegacao({ item, pedidosNovos }) {
  return (
    <li>
      <NavLink className="ac-equipe-aba" to={item.para}>
        <Icone nome={item.icone} tamanho={22} />
        {item.rotulo}
        {item.para === '/equipe/pedidos' && pedidosNovos > 0 && (
          <span className="ac-equipe-selo">
            {pedidosNovos}
            <span className="ac-so-leitor"> {pedidosNovos === 1 ? 'pedido esperando resposta' : 'pedidos esperando resposta'}</span>
          </span>
        )}
      </NavLink>
    </li>
  )
}

// Área da equipe (/equipe/...): barra na cor da locadora com o logo e "Sair", navegação
// (quatro abas e "Mais" embaixo no celular, barra lateral a partir de 900px) e a tela escolhida.
// O "Mais" abre uma folha com o resto: Contratos, as telas do dono, Minha conta e Sair.
// As configurações da locadora são buscadas uma vez e chegam às telas por useOutletContext(),
// junto com atualizarConfiguracoes(), que a tela da locadora usa depois de salvar (cor e logo mudam na hora).
function LayoutEquipe({ sessao, setSessao }) {
  const navigate = useNavigate()
  const { pathname } = useLocation()
  const [maisAberto, setMaisAberto] = useState(false)
  // Trocou de tela (link do "Mais", voltar do navegador): a folha fecha
  const [caminhoVisto, setCaminhoVisto] = useState(pathname)
  if (caminhoVisto !== pathname) {
    setCaminhoVisto(pathname)
    setMaisAberto(false)
  }
  const [carga, setCarga] = useState({ pronta: false, configuracoes: null, erro: null })
  const [tentativa, setTentativa] = useState(0)

  useEffect(() => {
    let ativo = true
    buscarConfiguracoes()
      .then((configuracoes) => {
        if (!ativo) return
        aplicarTema(configuracoes.tema)
        setCarga({ pronta: true, configuracoes, erro: null })
      })
      .catch((e) => ativo && !ehSessaoVencida(e) && setCarga({ pronta: true, configuracoes: null, erro: e.message }))
    return () => {
      ativo = false
    }
  }, [tentativa])
  const recarregarConfiguracoes = useCallback(() => setTentativa((n) => n + 1), [])

  // Painel do dia: os números vêm da mesma rota para o menu, o título da aba e a tela de Pedidos.
  // Busca ao abrir e a cada 60 s, só com a aba visível; ao voltar para a aba, busca na hora.
  const [resumo, setResumo] = useState(null)
  const atualizarResumo = useCallback(() => {
    resumoDoDia()
      .then(setResumo)
      .catch(() => {}) // falha de rede: mantém o último número
  }, [])
  useEffect(() => {
    atualizarResumo()
    const sePossivel = () => {
      if (document.visibilityState === 'visible') atualizarResumo()
    }
    const relogio = setInterval(sePossivel, INTERVALO_DO_RESUMO)
    document.addEventListener('visibilitychange', sePossivel)
    return () => {
      clearInterval(relogio)
      document.removeEventListener('visibilitychange', sePossivel)
    }
  }, [atualizarResumo])
  const pedidosNovos = resumo ? resumo.esperandoResposta : 0

  // Título e ícone da aba: "(N) {locadora} · Equipe" e o logo
  const nomeDaAba = carga.configuracoes ? carga.configuracoes.nome : null
  const logoDaAba = carga.configuracoes ? carga.configuracoes.logoUrl : null
  useEffect(() => {
    if (!nomeDaAba) return undefined
    aplicarAba(tituloDaEquipe(nomeDaAba, pedidosNovos), logoDaAba)
    return restaurarAba
  }, [nomeDaAba, logoDaAba, pedidosNovos])

  // Instalar como app: o "AlugaCar Equipe" (o mesmo para todas as locadoras)
  useEffect(() => aplicarLinksDoApp(linksDoApp(null)), [])

  function atualizarConfiguracoes(configuracoes) {
    aplicarTema(configuracoes.tema)
    setCarga({ pronta: true, configuracoes, erro: null })
  }

  function handleSair() {
    sair()
    navigate('/equipe/entrar', { replace: true })
    setSessao(null)
  }

  const { configuracoes } = carga
  const nome = configuracoes ? configuracoes.nome : ''

  return (
    <div className="ac-equipe">
      <header className="ac ac-equipe-topo ac-sobre-marca">
        {configuracoes && <LogoLocadora logoUrl={configuracoes.logoUrl} nome={nome} />}
        <div className="ac-equipe-topo-texto">
          <b>{nome || 'Área da equipe'}</b>
          <span>{nome ? 'Área da equipe · ' + sessao.nome : sessao.nome}</span>
        </div>
        {/* No celular, Minha conta fica no "Mais" */}
        <Botao como={Link} to="/equipe/conta" variante="fantasma" className="ac-equipe-topo-botao ac-equipe-topo-conta">
          <Icone nome="usuario" tamanho={18} />
          Minha conta
        </Botao>
        <Botao variante="fantasma" className="ac-equipe-topo-botao" onClick={handleSair}>
          <Icone nome="sair" tamanho={18} />
          Sair
        </Botao>
      </header>

      <nav className="ac ac-equipe-nav" aria-label="Área da equipe">
        <ul className="ac-equipe-lateral">
          {navegacaoDaEquipe(sessao.perfil).map((item) => (
            <ItemDaNavegacao key={item.para} item={item} pedidosNovos={pedidosNovos} />
          ))}
        </ul>
        <ul className="ac-equipe-abas">
          {abasDoCelular(sessao.perfil).map((item) => (
            <ItemDaNavegacao key={item.para} item={item} pedidosNovos={pedidosNovos} />
          ))}
          <li>
            <button
              type="button"
              className="ac-equipe-aba"
              aria-haspopup="dialog"
              aria-expanded={maisAberto}
              data-ativo={maisEstaAtivo(sessao.perfil, pathname) || undefined}
              aria-current={maisEstaAtivo(sessao.perfil, pathname) ? 'page' : undefined}
              onClick={() => setMaisAberto(true)}
            >
              <Icone nome="pontos" tamanho={22} />
              Mais
            </button>
          </li>
        </ul>
        <Folha aberta={maisAberto} titulo="Mais opções" aoFechar={() => setMaisAberto(false)} botaoFechar className="ac-folha-mais">
          <ul className="ac-mais-lista">
            {itensDoMais(sessao.perfil).map((item) => (
              <li key={item.rotulo}>
                {item.sair ? (
                  <button type="button" className="ac-mais-item" onClick={handleSair}>
                    <Icone nome={item.icone} tamanho={22} />
                    {item.rotulo}
                  </button>
                ) : (
                  <NavLink className="ac-mais-item" to={item.para} onClick={() => setMaisAberto(false)}>
                    <Icone nome={item.icone} tamanho={22} />
                    {item.rotulo}
                    <Icone nome="avancar" tamanho={18} />
                  </NavLink>
                )}
              </li>
            ))}
          </ul>
        </Folha>
      </nav>

      <div className="ac-equipe-conteudo ac" aria-busy={!carga.pronta}>
        {carga.erro && (
          <div className="ac ac-equipe-pagina">
            <Aviso tom="atencao" icone="alerta" titulo="Não deu para carregar os dados da locadora." role="alert">
              {carga.erro}
            </Aviso>
          </div>
        )}
        {carga.pronta && (
          <LimiteDeErro inicio="/equipe/pedidos">
            <Suspense fallback={<Carregando />}>
              <Outlet context={{ configuracoes, sessao, atualizarConfiguracoes, recarregarConfiguracoes, resumo, atualizarResumo }} />
            </Suspense>
          </LimiteDeErro>
        )}
      </div>
    </div>
  )
}

export default LayoutEquipe
