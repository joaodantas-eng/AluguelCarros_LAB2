import { useRef, useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { cadastrarCliente, ehEquipe } from '../services/api'
import AvisoEquipe from '../vitrine/AvisoEquipe'
import { useLocadora } from '../vitrine/contexto'
import { CamposDeCadastro } from '../vitrine/DadosDoCliente'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import { BarraInterna } from '../ui/TopoLocadora'
import { criarTrava } from '../utils/envioUnico'
import { destinoDepoisDoLogin } from '../utils/volta'

const CPF_REPETIDO = 'Já existe uma conta com este CPF'
const DADOS_VAZIOS = { nome: '', cpf: '', celular: '', senha: '' }

// Cadastro do cliente (/l/:slug/cadastro): nome, CPF, celular e senha. Já entra logado e vai para
// "volta" (se for um caminho desta locadora) ou para a vitrine.
function Cadastro({ sessao, setSessao }) {
  const { slug } = useParams()
  const { locadora } = useLocadora()
  const [parametros] = useSearchParams()
  const navigate = useNavigate()
  const [dados, setDados] = useState(DADOS_VAZIOS)
  const [erro, setErro] = useState('')
  const [enviando, setEnviando] = useState(false)
  const trava = useRef(criarTrava()).current // um segundo clique antes da tela redesenhar não cadastra de novo

  if (ehEquipe(sessao)) return <AvisoEquipe setSessao={setSessao} />

  const volta = parametros.get('volta')
  const entrar = '/l/' + slug + '/entrar' + (volta ? '?volta=' + encodeURIComponent(volta) : '')

  function cadastrar(evento) {
    evento.preventDefault()
    return trava(() => cadastrarTravado())
  }

  async function cadastrarTravado() {
    setErro('')
    setEnviando(true)
    try {
      const nova = await cadastrarCliente(slug, dados)
      setSessao(nova)
      navigate(destinoDepoisDoLogin(volta, slug), { replace: true })
    } catch (e) {
      setErro(e.message)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <main className="ac-com-abas">
      <div className="ac-coluna">
        <BarraInterna titulo="Criar conta" subtitulo={locadora.nome} aoVoltar={() => navigate('/l/' + slug)} />

        <form className="ac-formulario ac-formulario-cadastro" onSubmit={cadastrar}>
          <p className="ac-calha ac-suave">Leva um minuto. Os documentos você manda depois, pelo WhatsApp.</p>

          <CamposDeCadastro dados={dados} aoMudar={setDados} desabilitado={enviando} />

          <div className="ac-calha ac-formulario">
            {erro && (
              <Aviso tom="atencao" icone="alerta" titulo="Não deu para criar a conta." role="alert">
                {erro}
                {erro === CPF_REPETIDO && (
                  <div className="ac-aviso-acao">
                    <Botao variante="secundario" como={Link} to={entrar}>
                      Entrar na minha conta
                    </Botao>
                  </div>
                )}
              </Aviso>
            )}

            <Botao type="submit" bloco disabled={enviando}>
              {enviando ? 'Criando…' : 'Criar conta'}
            </Botao>

            <p className="ac-formulario-rodape">
              Já tem conta?{' '}
              <Link className="ac-link" to={entrar}>
                Entrar
              </Link>
            </p>
          </div>
        </form>
      </div>
    </main>
  )
}

export default Cadastro
