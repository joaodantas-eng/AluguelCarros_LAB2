import { useEffect, useState } from 'react'
import { Link, Navigate, useOutletContext } from 'react-router-dom'
import { cadastrarAtendente, gerarSenhaProvisoriaDoAtendente, membrosDaEquipe, mudarAtivoDaEquipe, ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Campo from '../ui/Campo'
import Icone from '../ui/Icone'
import { acaoDoMembro, podeGerarSenhaProvisoria } from '../utils/equipe'
import Confirmar from './Confirmar'

const VAZIO = { nome: '', email: '', senha: '' }

// Formulário "Adicionar atendente": nome, e-mail (o login dele) e a senha inicial
function NovoAtendente({ aoCadastrar }) {
  const [dados, setDados] = useState(VAZIO)
  const [ocupado, setOcupado] = useState(false)
  const [erro, setErro] = useState('')

  function alterar(campo, valor) {
    setDados((atual) => ({ ...atual, [campo]: valor }))
  }

  async function enviar(evento) {
    evento.preventDefault()
    setErro('')
    setOcupado(true)
    try {
      const novo = await cadastrarAtendente(dados)
      setDados(VAZIO)
      aoCadastrar(novo)
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErro(e.message)
    } finally {
      setOcupado(false)
    }
  }

  return (
    <form className="ac-form-carro" onSubmit={enviar} aria-labelledby="titulo-novo-atendente">
      <section>
        <h2 className="ac-form-secao" id="titulo-novo-atendente">
          Adicionar atendente
        </h2>
        <p className="ac-suave ac-texto-sm">
          O atendente entra na{' '}
          <Link className="ac-link" to="/equipe/entrar">
            página de entrada da equipe
          </Link>{' '}
          com este e-mail e a senha inicial. Ele vê pedidos, contratos, clientes e frota.
        </p>
        {erro && (
          <Aviso tom="atencao" icone="alerta" titulo="Não deu para adicionar." role="alert">
            {erro}
          </Aviso>
        )}
        <div className="ac-form-grade">
          <Campo rotulo="Nome" value={dados.nome} onChange={(e) => alterar('nome', e.target.value)} maxLength={255} required />
          <Campo
            rotulo="E-mail"
            type="email"
            autoComplete="off"
            value={dados.email}
            onChange={(e) => alterar('email', e.target.value)}
            maxLength={255}
            required
          />
        </div>
        <Campo
          rotulo="Senha inicial"
          type="password"
          autoComplete="new-password"
          dica="Pelo menos 6 caracteres. Passe para o atendente. Se o atendente esquecer a senha, gere uma nova aqui."
          value={dados.senha}
          onChange={(e) => alterar('senha', e.target.value)}
          minLength={6}
          required
        />
      </section>
      <div className="ac-equipe-acoes">
        <Botao type="submit" disabled={ocupado}>
          {ocupado ? 'Adicionando…' : 'Adicionar atendente'}
        </Botao>
      </div>
    </form>
  )
}

// Tela Equipe (só o dono): quem usa a área da equipe, cadastrar atendente, desativar ou reativar e
// gerar senha provisória para atendente
function Equipe() {
  const { sessao } = useOutletContext()
  const ehDono = sessao.perfil === 'DONO'
  const [carga, setCarga] = useState({ pronta: false, membros: [] })
  const [aviso, setAviso] = useState(null) // { tom: 'ok' | 'atencao', titulo, texto }
  const [mudando, setMudando] = useState(null) // { membro, acao } com a confirmação aberta
  const [ocupado, setOcupado] = useState(false)
  const [gerandoSenha, setGerandoSenha] = useState(null) // atendente com a confirmação da senha provisória aberta
  // Senhas provisórias geradas nesta visita ({ [id]: senha }): só na memória da tela, somem ao sair dela
  const [senhas, setSenhas] = useState({})

  useEffect(() => {
    if (!ehDono) return undefined
    let ativo = true
    membrosDaEquipe()
      .then((membros) => ativo && setCarga({ pronta: true, membros }))
      .catch((e) => {
        if (!ativo || ehSessaoVencida(e)) return
        setCarga({ pronta: true, membros: [] })
        setAviso({ tom: 'atencao', titulo: 'Não deu para carregar a equipe.', texto: e.message })
      })
    return () => {
      ativo = false
    }
  }, [ehDono])

  if (!ehDono) return <Navigate to="/equipe/pedidos" replace />

  function aoCadastrar(novo) {
    setCarga((atual) => ({ ...atual, membros: [...atual.membros, novo] }))
    setAviso({ tom: 'ok', titulo: novo.nome + ' foi adicionado à equipe.' })
  }

  async function confirmarMudanca() {
    const { membro, acao } = mudando
    setAviso(null)
    setOcupado(true)
    try {
      const atualizado = await mudarAtivoDaEquipe(membro.id, acao.ativo)
      setCarga((atual) => ({ ...atual, membros: atual.membros.map((m) => (m.id === membro.id ? atualizado : m)) }))
      setAviso({ tom: 'ok', titulo: membro.nome + (acao.ativo ? ' foi reativado.' : ' foi desativado.') })
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setAviso({ tom: 'atencao', titulo: 'Não deu para mudar.', texto: e.message })
    } finally {
      setOcupado(false)
      setMudando(null)
    }
  }

  async function gerarSenha(membro) {
    setAviso(null)
    setOcupado(true)
    try {
      const { senha } = await gerarSenhaProvisoriaDoAtendente(membro.id)
      setSenhas((atual) => ({ ...atual, [membro.id]: senha }))
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setAviso({ tom: 'atencao', titulo: 'Não deu para gerar a senha provisória.', texto: e.message })
    } finally {
      setOcupado(false)
      setGerandoSenha(null)
    }
  }

  return (
    <main className="ac-equipe-pagina">
      <header className="ac-equipe-cabecalho">
        <h1 className="ac-titulo">Equipe</h1>
        <p className="ac-suave ac-texto-sm">Quem usa a área da equipe. Desative quem saiu da locadora: ele não consegue mais entrar.</p>
      </header>

      {aviso && (
        <Aviso
          tom={aviso.tom}
          icone={aviso.tom === 'ok' ? 'check' : 'alerta'}
          titulo={aviso.titulo}
          role={aviso.tom === 'ok' ? 'status' : 'alert'}
          className="ac-equipe-aviso"
        >
          {aviso.texto}
        </Aviso>
      )}

      <ul className="ac-clientes" aria-busy={!carga.pronta}>
        {carga.membros.map((membro) => {
          const acao = acaoDoMembro(membro)
          const senha = senhas[membro.id]
          return (
            <li className="ac-cliente" key={membro.id}>
              <div className="ac-cliente-nome">
                <b>{membro.nome}</b>
                <span>{membro.papel === 'DONO' ? 'Dono' : 'Atendente'}</span>
              </div>
              <p className="ac-cliente-dados">
                <span className="ac-sem-quebra">{membro.email}</span>
              </p>
              <span
                className={
                  'ac-cliente-situacao ac-aluguel-status ac-aluguel-status-' + (membro.ativo ? 'ok' : 'espera')
                }
              >
                <Icone nome={membro.ativo ? 'check' : 'alerta'} tamanho={16} />
                {membro.ativo ? 'Ativo' : 'Desativado'}
              </span>
              <div className="ac-cliente-acoes">
                {acao && (
                  <Botao
                    variante={acao.perigo ? 'perigo' : 'secundario'}
                    className="ac-botao-compacto"
                    disabled={ocupado}
                    onClick={() => setMudando({ membro, acao })}
                  >
                    {acao.rotulo}
                  </Botao>
                )}
                {podeGerarSenhaProvisoria(membro) && (
                  <Botao
                    variante="secundario"
                    className="ac-botao-compacto"
                    disabled={ocupado}
                    onClick={() => setGerandoSenha(membro)}
                  >
                    Gerar senha provisória
                  </Botao>
                )}
              </div>
              {senha && (
                <Aviso
                  icone="cadeado"
                  className="ac-cliente-senha"
                  role="status"
                  titulo={
                    <>
                      Senha provisória: <span className="ac-senha-provisoria">{senha}</span>
                    </>
                  }
                >
                  <p>
                    Ela aparece só agora. Passe para o atendente; ele entra com ela na{' '}
                    <Link className="ac-link" to="/equipe/entrar">
                      página de entrada da equipe
                    </Link>
                    .
                  </p>
                </Aviso>
              )}
            </li>
          )
        })}
      </ul>

      <NovoAtendente aoCadastrar={aoCadastrar} />

      {mudando && (
        <Confirmar
          titulo={mudando.acao.titulo}
          texto={mudando.acao.texto}
          rotulo={mudando.acao.rotulo}
          rotuloOcupado={mudando.acao.ativo ? 'Reativando…' : 'Desativando…'}
          ocupado={ocupado}
          perigo={mudando.acao.perigo}
          aoConfirmar={confirmarMudanca}
          aoFechar={() => setMudando(null)}
        />
      )}

      {gerandoSenha && (
        <Confirmar
          titulo={'Gerar senha provisória para ' + gerandoSenha.nome + '?'}
          texto="A senha atual deixa de valer e o atendente sai dos aparelhos em que estava logado. Depois, passe a nova para ele."
          rotulo="Gerar senha"
          rotuloOcupado="Gerando…"
          perigo={false}
          ocupado={ocupado}
          aoConfirmar={() => gerarSenha(gerandoSenha)}
          aoFechar={() => setGerandoSenha(null)}
        />
      )}
    </main>
  )
}

export default Equipe
