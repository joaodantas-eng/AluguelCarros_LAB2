import { useEffect, useRef } from 'react'
import { Link, useParams } from 'react-router-dom'
import Campo, { CampoMascarado, CampoSenha } from '../ui/Campo'
import { mascararCelular, mascararCpf } from '../utils/mascaras'
import { ocultarCpf } from '../utils/pedido'

const ORDEM = ['nome', 'cpf', 'celular', 'senha']

// Os quatro campos do cadastro (nome, CPF, celular e senha): tudo obrigatório e senha de 6 caracteres ou mais.
// CPF e celular ganham a pontuação enquanto a pessoa digita (para a API vão só os dígitos, em corpoDoCadastro).
// erros: { campo: mensagem }, mostrados embaixo de cada campo. A cada "tentativa" nova (envio recusado), o foco vai
// ao primeiro campo com erro. aoMudar(dados, campo) recebe os dados novos e o campo que mudou.
// Usado na revisão do pedido e na tela de cadastro.
export function CamposDeCadastro({ dados, aoMudar, desabilitado, erros = {}, tentativa = 0 }) {
  const { slug } = useParams()
  const campos = useRef({})
  const errosAtuais = useRef(erros)

  useEffect(() => {
    errosAtuais.current = erros
  })

  useEffect(() => {
    if (tentativa === 0) return
    const primeiro = ORDEM.find((campo) => errosAtuais.current[campo])
    if (primeiro) campos.current[primeiro]?.focus()
  }, [tentativa])

  function mudar(campo) {
    return (evento) => aoMudar({ ...dados, [campo]: evento.target.value }, campo)
  }

  function mudarMascarado(campo) {
    return (texto) => aoMudar({ ...dados, [campo]: texto }, campo)
  }

  function guardar(campo) {
    return (elemento) => {
      campos.current[campo] = elemento
    }
  }

  return (
    <fieldset className="ac-calha ac-cadastro" disabled={desabilitado}>
      <legend className="ac-so-leitor">Cadastro</legend>
      <Campo
        ref={guardar('nome')}
        rotulo="Nome completo"
        placeholder="Como está no documento"
        autoComplete="name"
        value={dados.nome}
        onChange={mudar('nome')}
        erro={erros.nome}
        required
      />
      <CampoMascarado
        ref={guardar('cpf')}
        rotulo="CPF"
        inputMode="numeric"
        placeholder="000.000.000-00"
        mascarar={mascararCpf}
        value={dados.cpf}
        aoMudar={mudarMascarado('cpf')}
        erro={erros.cpf}
        required
      />
      <CampoMascarado
        ref={guardar('celular')}
        rotulo="Celular (WhatsApp)"
        type="tel"
        inputMode="numeric"
        autoComplete="tel-national"
        placeholder="(31) 90000-0000"
        dica="A locadora avisa por aqui quando o pedido for aprovado."
        mascarar={mascararCelular}
        value={dados.celular}
        aoMudar={mudarMascarado('celular')}
        erro={erros.celular}
        required
      />
      <CampoSenha
        ref={guardar('senha')}
        rotulo="Crie uma senha"
        autoComplete="new-password"
        placeholder="Pelo menos 6 caracteres"
        minLength={6}
        value={dados.senha}
        onChange={mudar('senha')}
        erro={erros.senha}
        required
      />
      {/* Em outra aba: quem está no meio do formulário não perde o que digitou */}
      <p className="ac-politica-atalho">
        A locadora usa seus dados só para o aluguel.{' '}
        <a className="ac-link" href={'/l/' + slug + '/privacidade'} target="_blank" rel="noopener">
          Como cuidamos dos seus dados
        </a>
      </p>
    </fieldset>
  )
}

// "Seus dados" na revisão do pedido.
// Logado (cliente: { nome, cpf }): mostra o nome e o CPF mascarado.
// Sem login: o cadastro na hora e o link para entrar.
function DadosDoCliente({ cliente, dados, aoMudar, enderecoEntrar, desabilitado, erros, tentativa }) {
  if (cliente) {
    return (
      <>
        <h2 className="ac-secao">Seus dados</h2>
        <div className="ac-calha">
          <div className="ac-dados">
            <b>{cliente.nome}</b>
            {cliente.cpf && <span>CPF {ocultarCpf(cliente.cpf)}</span>}
          </div>
        </div>
      </>
    )
  }

  return (
    <>
      <h2 className="ac-secao">Seus dados</h2>
      <p className="ac-secao-nota">
        Já alugou com a gente?{' '}
        <Link className="ac-link" to={enderecoEntrar}>
          Entrar na minha conta
        </Link>
      </p>
      <CamposDeCadastro dados={dados} aoMudar={aoMudar} desabilitado={desabilitado} erros={erros} tentativa={tentativa} />
    </>
  )
}

export default DadosDoCliente
