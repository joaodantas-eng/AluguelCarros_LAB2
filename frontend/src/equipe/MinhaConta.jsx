import { useEffect, useState } from 'react'
import { minhaConta, sessaoSalva, trocarSenhaDaConta, ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Campo from '../ui/Campo'

const VAZIO = { senhaAtual: '', senhaNova: '', confirmacao: '' }

// Minha conta (/equipe/conta, dono e atendente): nome e e-mail (só leitura) e a troca da própria senha.
// A troca pede a senha atual. Com ela trocada, o api.js já guardou o token novo (as outras sessões caem);
// o App passa a usar a sessão atualizada.
function MinhaConta({ setSessao }) {
  const [conta, setConta] = useState(null)
  const [erroCarga, setErroCarga] = useState('')
  const [dados, setDados] = useState(VAZIO)
  const [ocupado, setOcupado] = useState(false)
  const [aviso, setAviso] = useState(null) // { tom, titulo, texto }

  useEffect(() => {
    let ativo = true
    minhaConta()
      .then((resposta) => ativo && setConta(resposta))
      .catch((e) => ativo && !ehSessaoVencida(e) && setErroCarga(e.message))
    return () => {
      ativo = false
    }
  }, [])

  function alterar(campo, valor) {
    setDados((atual) => ({ ...atual, [campo]: valor }))
  }

  async function trocar(evento) {
    evento.preventDefault()
    setAviso(null)
    if (dados.senhaNova !== dados.confirmacao) {
      setAviso({ tom: 'atencao', titulo: 'Não deu para trocar a senha.', texto: 'A confirmação não é igual à senha nova.' })
      return
    }
    setOcupado(true)
    try {
      await trocarSenhaDaConta({ senhaAtual: dados.senhaAtual, senhaNova: dados.senhaNova })
      setSessao(sessaoSalva())
      setDados(VAZIO)
      setAviso({
        tom: 'ok',
        titulo: 'Senha trocada.',
        texto: 'Use a senha nova na próxima vez que entrar. Nos outros aparelhos, você vai precisar entrar de novo.',
      })
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setAviso({ tom: 'atencao', titulo: 'Não deu para trocar a senha.', texto: e.message })
    } finally {
      setOcupado(false)
    }
  }

  return (
    <main className="ac-equipe-pagina">
      <header className="ac-equipe-cabecalho">
        <h1 className="ac-titulo">Minha conta</h1>
        <p className="ac-suave ac-texto-sm">Seus dados de acesso à área da equipe e a troca da sua senha.</p>
      </header>

      {erroCarga && (
        <Aviso tom="atencao" icone="alerta" titulo="Não deu para abrir sua conta." role="alert" className="ac-equipe-aviso">
          {erroCarga}
        </Aviso>
      )}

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

      {conta && (
        <div className="ac-form-carro">
          <section aria-labelledby="titulo-meus-dados">
            <h2 className="ac-form-secao" id="titulo-meus-dados">
              Seus dados
            </h2>
            <div className="ac-form-grade">
              <Campo rotulo="Nome" value={conta.nome} disabled readOnly />
              <Campo
                rotulo="E-mail"
                value={conta.email}
                dica="É o e-mail que você usa para entrar. Ele não muda aqui."
                disabled
                readOnly
              />
            </div>
          </section>
        </div>
      )}

      {conta && (
        <form className="ac-form-carro" onSubmit={trocar} aria-labelledby="titulo-trocar-senha">
          <section>
            <h2 className="ac-form-secao" id="titulo-trocar-senha">
              Trocar senha
            </h2>
            <Campo
              rotulo="Senha atual"
              type="password"
              autoComplete="current-password"
              value={dados.senhaAtual}
              onChange={(e) => alterar('senhaAtual', e.target.value)}
              required
            />
            <div className="ac-form-grade">
              <Campo
                rotulo="Senha nova"
                type="password"
                autoComplete="new-password"
                dica="Pelo menos 6 caracteres."
                minLength={6}
                value={dados.senhaNova}
                onChange={(e) => alterar('senhaNova', e.target.value)}
                required
              />
              <Campo
                rotulo="Repita a senha nova"
                type="password"
                autoComplete="new-password"
                minLength={6}
                value={dados.confirmacao}
                onChange={(e) => alterar('confirmacao', e.target.value)}
                required
              />
            </div>
          </section>
          <div className="ac-equipe-acoes">
            <Botao type="submit" disabled={ocupado}>
              {ocupado ? 'Trocando…' : 'Trocar senha'}
            </Botao>
          </div>
        </form>
      )}
    </main>
  )
}

export default MinhaConta
