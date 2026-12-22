import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { atualizarPerfil, buscarPerfil, excluirConta, sair, sessaoSalva, ehSessaoVencida } from '../services/api'
import { useDatasDaVitrine, useLocadora } from '../vitrine/contexto'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Campo, { CampoMascarado, CampoSenha } from '../ui/Campo'
import Icone from '../ui/Icone'
import { BarraInterna } from '../ui/TopoLocadora'
import { situacaoDoCadastro } from '../utils/aluguel'
import { aprovaPorCliente } from '../utils/aprovacao'
import { erroDoCelular } from '../utils/cadastro'
import { corpoDaTrocaDeSenha, corpoDosDados, pedeSenhaAtual } from '../utils/perfil'
import { formatarCpf } from '../utils/formatar'
import { mascararCelular } from '../utils/mascaras'
import { enderecoVitrine } from '../utils/vitrine'
import { linkWhatsApp, mensagemCadastro } from '../utils/whatsapp'

const ICONE_DO_TOM = { ok: 'check', espera: 'relogio' }

// Meu perfil (/l/:slug/perfil): a situação do cadastro, os dados, a troca de senha, a saída e a
// exclusão da conta. Os dados e a senha usam o mesmo PUT da etapa 1 (senhaNova vazia mantém a senha).
function Perfil({ setSessao }) {
  const { slug } = useParams()
  const navigate = useNavigate()
  const { retirada, devolucao } = useDatasDaVitrine()
  const { locadora } = useLocadora()
  const [perfil, setPerfil] = useState(null)
  const [nome, setNome] = useState('')
  const [celular, setCelular] = useState('')
  const [senhaNova, setSenhaNova] = useState('')
  const [senhaAtual, setSenhaAtual] = useState('')
  const [senhaParaExcluir, setSenhaParaExcluir] = useState('')
  const [erroCarga, setErroCarga] = useState('')
  const [aviso, setAviso] = useState(null) // { tom, titulo, texto }
  const [ocupado, setOcupado] = useState(null) // 'dados' | 'senha' | 'conta' enquanto espera a API
  const [confirmandoExclusao, setConfirmandoExclusao] = useState(false)
  const [erroCelular, setErroCelular] = useState(null)
  const campoCelular = useRef(null)
  const saiu = useRef(false)

  // Ao sair ou excluir a conta, a sessão só sai do estado do App depois que a tela já mudou para a
  // vitrine; se saísse antes, a rota protegida mandaria a pessoa para "entrar" em vez da vitrine.
  useEffect(
    () => () => {
      if (saiu.current) setSessao(null)
    },
    [setSessao],
  )

  useEffect(() => {
    const busca = { ativo: true }
    buscarPerfil()
      .then((dados) => {
        if (!busca.ativo) return
        setPerfil(dados)
        setNome(dados.nome)
        setCelular(mascararCelular(dados.celular))
      })
      .catch((e) => busca.ativo && !ehSessaoVencida(e) && setErroCarga(e.message))
    return () => {
      busca.ativo = false
    }
  }, [])

  // O aviso fica no topo da página: leva a tela até ele
  function mostrar(novo) {
    setAviso(novo)
    window.scrollTo(0, 0)
  }

  async function salvar(evento, { trocandoSenha }) {
    evento.preventDefault()
    setAviso(null)
    // O celular passa pela mesma conferência do cadastro; o erro fica no campo
    if (!trocandoSenha) {
      const erro = erroDoCelular(celular)
      setErroCelular(erro)
      if (erro) {
        campoCelular.current?.focus()
        return
      }
    }
    setOcupado(trocandoSenha ? 'senha' : 'dados')
    try {
      // "Trocar senha" manda só a senha (nome e celular vão como estão salvos, sem o que foi editado e não salvo)
      const atualizado = await atualizarPerfil(trocandoSenha ? corpoDaTrocaDeSenha(perfil, senhaAtual, senhaNova) : corpoDosDados({ nome, celular }))
      // Com a senha trocada, o api.js já guardou o token novo; o App passa a usar a sessão atualizada
      if (atualizado.token) setSessao(sessaoSalva())
      setPerfil(atualizado)
      // Trocar a senha não mexe no que a pessoa está editando nos dados
      if (!trocandoSenha) {
        setNome(atualizado.nome)
        setCelular(mascararCelular(atualizado.celular))
      }
      setSenhaNova('')
      setSenhaAtual('')
      mostrar({
        tom: 'ok',
        titulo: trocandoSenha ? 'Senha trocada.' : 'Dados atualizados.',
        texto: trocandoSenha ? 'Use a senha nova na próxima vez que entrar.' : 'Está tudo salvo.',
      })
    } catch (e) {
      if (ehSessaoVencida(e)) return
      mostrar({ tom: 'atencao', titulo: 'Não deu para salvar.', texto: e.message })
    } finally {
      setOcupado(null)
    }
  }

  function sairDaConta() {
    sair()
    saiu.current = true
    navigate('/l/' + slug)
  }

  async function excluir() {
    setAviso(null)
    setOcupado('conta')
    try {
      await excluirConta(senhaParaExcluir)
      sair()
      saiu.current = true
      navigate('/l/' + slug)
    } catch (e) {
      if (ehSessaoVencida(e)) return
      mostrar({ tom: 'atencao', titulo: 'Não deu para excluir a conta.', texto: e.message })
      // A confirmação continua aberta: a pessoa corrige a senha e tenta de novo sem recomeçar
      setSenhaParaExcluir('')
      setOcupado(null)
    }
  }

  const situacao = perfil ? situacaoDoCadastro(perfil.situacao) : null
  // No modo "pedido por pedido" ninguém aprova o cadastro: "aguardando" ali não pede nada da pessoa
  const aguardando = perfil?.situacao === 'AGUARDANDO'
  const mostraSituacao = !aguardando || aprovaPorCliente(locadora?.modoAprovacao)

  return (
    <main className="ac-com-abas">
      <div className="ac-coluna">
        <BarraInterna
          titulo="Meu perfil"
          subtitulo="Seus dados e sua conta"
          aoVoltar={() => navigate(enderecoVitrine('/l/' + slug + '/alugueis', retirada, devolucao))}
        />

        <div className="ac-calha ac-formulario">
          {erroCarga && (
            <Aviso tom="atencao" icone="alerta" titulo="Não deu para abrir seu perfil." role="alert">
              {erroCarga}
            </Aviso>
          )}

          {aviso && (
            <Aviso
              tom={aviso.tom}
              icone={aviso.tom === 'ok' ? 'check' : 'alerta'}
              titulo={aviso.titulo}
              role={aviso.tom === 'ok' ? 'status' : 'alert'}
            >
              {aviso.texto}
            </Aviso>
          )}

          {perfil && (
            <>
              {mostraSituacao && (
                <Aviso tom={situacao.tom === 'ok' ? 'ok' : 'atencao'} icone={ICONE_DO_TOM[situacao.tom] || 'alerta'} titulo={situacao.texto}>
                  {aguardando &&
                    'Para aprovar seu cadastro, mande sua CNH (frente e verso) e os documentos que a locadora pedir pelo WhatsApp.'}
                </Aviso>
              )}
              {mostraSituacao && aguardando && locadora?.whatsapp && (
                <Botao
                  como="a"
                  bloco
                  href={linkWhatsApp(locadora.whatsapp, mensagemCadastro(perfil, locadora))}
                  target="_blank"
                  rel="noopener noreferrer"
                >
                  <Icone nome="whatsapp" />
                  Enviar documentos pelo WhatsApp
                </Botao>
              )}

              <h2 className="ac-bloco">Seus dados</h2>
              <form className="ac-formulario" onSubmit={(e) => salvar(e, { trocandoSenha: false })}>
                <Campo rotulo="Nome completo" autoComplete="name" value={nome} onChange={(e) => setNome(e.target.value)} required />
                <Campo
                  rotulo="CPF"
                  value={formatarCpf(perfil.cpf)}
                  dica="O CPF não muda."
                  disabled
                  readOnly
                />
                <CampoMascarado
                  ref={campoCelular}
                  rotulo="Celular (WhatsApp)"
                  type="tel"
                  inputMode="numeric"
                  autoComplete="tel-national"
                  mascarar={mascararCelular}
                  value={celular}
                  aoMudar={(texto) => {
                    setCelular(texto)
                    setErroCelular(null)
                  }}
                  erro={erroCelular}
                  required
                />
                <Botao type="submit" bloco disabled={ocupado !== null}>
                  {ocupado === 'dados' ? 'Salvando…' : 'Salvar dados'}
                </Botao>
              </form>

              <h2 className="ac-bloco">Trocar senha</h2>
              <form className="ac-formulario" onSubmit={(e) => salvar(e, { trocandoSenha: true })}>
                <CampoSenha
                  rotulo="Senha nova"
                  autoComplete="new-password"
                  placeholder="Pelo menos 6 caracteres"
                  minLength={6}
                  value={senhaNova}
                  onChange={(e) => setSenhaNova(e.target.value)}
                  required
                />
                {pedeSenhaAtual(senhaNova) && (
                  <CampoSenha
                    rotulo="Senha atual"
                    autoComplete="current-password"
                    dica="Para sua segurança, confirme a senha que você usa hoje."
                    value={senhaAtual}
                    onChange={(e) => setSenhaAtual(e.target.value)}
                    required
                  />
                )}
                <Botao type="submit" variante="secundario" bloco disabled={ocupado !== null}>
                  {ocupado === 'senha' ? 'Trocando…' : 'Trocar senha'}
                </Botao>
              </form>

              <h2 className="ac-bloco">Sua conta</h2>
              <div className="ac-formulario">
                <p className="ac-politica-atalho">
                  <Link className="ac-link" to={'/l/' + slug + '/privacidade'} state={{ de: 'perfil' }}>
                    Como cuidamos dos seus dados
                  </Link>
                </p>
                <Botao variante="secundario" bloco onClick={sairDaConta}>
                  Sair da conta
                </Botao>

                {!confirmandoExclusao ? (
                  <Botao variante="perigo" bloco onClick={() => setConfirmandoExclusao(true)}>
                    Excluir minha conta
                  </Botao>
                ) : (
                  <Aviso tom="atencao" icone="alerta" titulo="Excluir sua conta?">
                    Seus pedidos também serão apagados e não dá para desfazer. Quem tem pedido em andamento não consegue
                    excluir a conta.
                    <div className="ac-aviso-acao">
                      <CampoSenha
                        rotulo="Senha atual"
                        autoComplete="current-password"
                        dica="Digite a senha que você usa hoje para confirmar."
                        value={senhaParaExcluir}
                        onChange={(e) => setSenhaParaExcluir(e.target.value)}
                      />
                    </div>
                    <div className="ac-aviso-acao ac-aviso-acoes">
                      <Botao variante="perigo" onClick={excluir} disabled={ocupado !== null || senhaParaExcluir === ''}>
                        {ocupado === 'conta' ? 'Excluindo…' : 'Sim, excluir minha conta'}
                      </Botao>
                      <Botao
                        variante="secundario"
                        onClick={() => {
                          setSenhaParaExcluir('')
                          setConfirmandoExclusao(false)
                        }}
                        disabled={ocupado !== null}
                      >
                        Voltar
                      </Botao>
                    </div>
                  </Aviso>
                )}
              </div>
            </>
          )}
        </div>
      </div>
    </main>
  )
}

export default Perfil
