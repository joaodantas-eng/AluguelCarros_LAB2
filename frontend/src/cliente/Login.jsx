import { useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { entrarCliente, ehEquipe } from '../services/api'
import AvisoEquipe from '../vitrine/AvisoEquipe'
import { useLocadora } from '../vitrine/contexto'
import { useVoltar } from '../vitrine/navegacao'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Campo, { CampoSenha } from '../ui/Campo'
import { BarraInterna } from '../ui/TopoLocadora'
import { mascararCpf, soDigitos } from '../utils/mascaras'
import { destinoDepoisDoLogin } from '../utils/volta'
import { linkWhatsApp, mensagemEsqueciSenha } from '../utils/whatsapp'

// Entrar do cliente (/l/:slug/entrar): CPF e senha. Depois do login vai para "volta" (se for um
// caminho desta locadora) ou para a vitrine. "Voltar" leva ao mesmo lugar, sem entrar.
function Login({ sessao, setSessao }) {
  const { slug } = useParams()
  const { locadora } = useLocadora()
  const [parametros] = useSearchParams()
  const navigate = useNavigate()
  const voltar = useVoltar()
  const [cpf, setCpf] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState('')
  const [carregando, setCarregando] = useState(false)

  if (ehEquipe(sessao)) return <AvisoEquipe setSessao={setSessao} />

  const volta = parametros.get('volta')
  const cadastro = '/l/' + slug + '/cadastro' + (volta ? '?volta=' + encodeURIComponent(volta) : '')

  async function entrar(evento) {
    evento.preventDefault() // impede o formulário de recarregar a página
    setErro('')
    setCarregando(true)
    try {
      const nova = await entrarCliente(slug, soDigitos(cpf), senha)
      setSessao(nova)
      navigate(destinoDepoisDoLogin(volta, slug), { replace: true })
    } catch (e) {
      setErro(e.message)
    } finally {
      setCarregando(false)
    }
  }

  return (
    <main className="ac-com-abas">
      <div className="ac-coluna">
        <BarraInterna titulo="Entrar" subtitulo={locadora.nome} aoVoltar={() => voltar(destinoDepoisDoLogin(volta, slug))} />

        <form className="ac-calha ac-formulario" onSubmit={entrar}>
          <p className="ac-suave">Entre com seu CPF e sua senha para ver seus aluguéis.</p>

          {erro && (
            <Aviso tom="atencao" icone="alerta" titulo="Não deu para entrar." role="alert">
              {erro}
            </Aviso>
          )}

          <Campo
            rotulo="CPF"
            inputMode="numeric"
            autoComplete="username"
            placeholder="000.000.000-00"
            maxLength={14}
            value={cpf}
            onChange={(e) => setCpf(mascararCpf(e.target.value))}
            required
          />
          <CampoSenha
            rotulo="Senha"
            autoComplete="current-password"
            value={senha}
            onChange={(e) => setSenha(e.target.value)}
            required
          />

          <Botao type="submit" bloco disabled={carregando}>
            {carregando ? 'Entrando…' : 'Entrar'}
          </Botao>

          {/* Sem e-mail: a locadora gera uma senha provisória e manda pelo WhatsApp */}
          {locadora.whatsapp && (
            <p className="ac-formulario-rodape">
              <a
                className="ac-link"
                href={linkWhatsApp(locadora.whatsapp, mensagemEsqueciSenha(locadora))}
                target="_blank"
                rel="noopener noreferrer"
              >
                Esqueci minha senha
              </a>
            </p>
          )}

          <p className="ac-formulario-rodape">
            Ainda não tem conta?{' '}
            <Link className="ac-link" to={cadastro}>
              Cadastre-se
            </Link>
          </p>
        </form>
      </div>
    </main>
  )
}

export default Login
