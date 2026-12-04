import { useEffect, useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { buscarConfiguracoes, sair } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Icone from '../ui/Icone'
import LogoLocadora from '../ui/LogoLocadora'
import { aplicarAba, restaurarAba, tituloDaAba } from '../utils/aba'
import { navegacaoDaEquipe } from '../utils/equipe'
import { aplicarTema } from '../utils/tema'

// Área da equipe (/equipe/...): barra na cor da locadora com o logo e "Sair", navegação
// (abas embaixo no celular, barra lateral a partir de 900px) e a tela escolhida.
// As configurações da locadora são buscadas uma vez e chegam às telas por useOutletContext(),
// junto com atualizarConfiguracoes(), que a tela da locadora usa depois de salvar (cor e logo mudam na hora).
function LayoutEquipe({ sessao, setSessao }) {
  const navigate = useNavigate()
  const [carga, setCarga] = useState({ pronta: false, configuracoes: null, erro: null })

  useEffect(() => {
    let ativo = true
    buscarConfiguracoes()
      .then((configuracoes) => {
        if (!ativo) return
        aplicarTema(configuracoes.tema)
        setCarga({ pronta: true, configuracoes, erro: null })
      })
      .catch((e) => ativo && setCarga({ pronta: true, configuracoes: null, erro: e.message }))
    return () => {
      ativo = false
    }
  }, [])

  // Título e ícone da aba: "{locadora} · Equipe" e o logo (a contagem "(N) " entra na Task 4, sobre tituloDaAba)
  const nomeDaAba = carga.configuracoes ? carga.configuracoes.nome : null
  const logoDaAba = carga.configuracoes ? carga.configuracoes.logoUrl : null
  useEffect(() => {
    if (!nomeDaAba) return undefined
    aplicarAba(tituloDaAba(nomeDaAba, 'equipe'), logoDaAba)
    return restaurarAba
  }, [nomeDaAba, logoDaAba])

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
        <Botao variante="fantasma" onClick={handleSair}>
          <Icone nome="sair" tamanho={18} />
          Sair
        </Botao>
      </header>

      <nav className="ac ac-equipe-nav" aria-label="Área da equipe">
        <ul>
          {navegacaoDaEquipe(sessao.perfil).map((item) => (
            <li key={item.para}>
              <NavLink className="ac-equipe-aba" to={item.para}>
                <Icone nome={item.icone} tamanho={22} />
                {item.rotulo}
              </NavLink>
            </li>
          ))}
        </ul>
      </nav>

      <div className="ac-equipe-conteudo ac" aria-busy={!carga.pronta}>
        {carga.erro && (
          <div className="ac ac-equipe-pagina">
            <Aviso tom="atencao" icone="alerta" titulo="Não deu para carregar os dados da locadora." role="alert">
              {carga.erro}
            </Aviso>
          </div>
        )}
        {carga.pronta && <Outlet context={{ configuracoes, sessao, atualizarConfiguracoes }} />}
      </div>
    </div>
  )
}

export default LayoutEquipe
