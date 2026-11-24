import { Link } from 'react-router-dom'
import Campo from '../ui/Campo'
import { mascararCpf } from '../utils/pedido'

// Os quatro campos do cadastro (nome, CPF, celular e senha), com as regras do cadastro antigo:
// tudo obrigatório e senha de 6 caracteres ou mais; CPF e celular aceitam pontuação.
// Usado na revisão do pedido e na tela de cadastro.
export function CamposDeCadastro({ dados, aoMudar, desabilitado }) {
  function mudar(campo) {
    return (evento) => aoMudar({ ...dados, [campo]: evento.target.value })
  }

  return (
    <fieldset className="ac-calha ac-cadastro" disabled={desabilitado}>
      <legend className="ac-so-leitor">Cadastro</legend>
      <Campo
        rotulo="Nome completo"
        placeholder="Como está no documento"
        autoComplete="name"
        value={dados.nome}
        onChange={mudar('nome')}
        required
      />
      <Campo
        rotulo="CPF"
        inputMode="numeric"
        placeholder="000.000.000-00"
        value={dados.cpf}
        onChange={mudar('cpf')}
        required
      />
      <Campo
        rotulo="Celular (WhatsApp)"
        type="tel"
        autoComplete="tel-national"
        placeholder="(31) 90000-0000"
        dica="A locadora avisa por aqui quando o pedido for aprovado."
        value={dados.celular}
        onChange={mudar('celular')}
        required
      />
      <Campo
        rotulo="Crie uma senha"
        type="password"
        autoComplete="new-password"
        placeholder="Pelo menos 6 caracteres"
        minLength={6}
        value={dados.senha}
        onChange={mudar('senha')}
        required
      />
    </fieldset>
  )
}

// "Seus dados" na revisão do pedido.
// Logado (cliente: { nome, cpf }): mostra o nome e o CPF mascarado.
// Sem login: o cadastro na hora e o link para entrar.
function DadosDoCliente({ cliente, dados, aoMudar, enderecoEntrar, desabilitado }) {
  if (cliente) {
    return (
      <>
        <h2 className="ac-secao">Seus dados</h2>
        <div className="ac-calha">
          <div className="ac-dados">
            <b>{cliente.nome}</b>
            {cliente.cpf && <span>CPF {mascararCpf(cliente.cpf)}</span>}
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
      <CamposDeCadastro dados={dados} aoMudar={aoMudar} desabilitado={desabilitado} />
    </>
  )
}

export default DadosDoCliente
