import { useState } from 'react'

const CLIENTE_VAZIO = { nome: '', cpf: '', celular: '', senha: '' }

/**
 * Formulário de cliente, usado em dois lugares:
 *  - Cadastro (modoEdicao = false): nome, CPF, celular e senha
 *  - Meu perfil (modoEdicao = true): CPF travado e senha opcional
 */
function FormCliente({ valoresIniciais, modoEdicao, textoBotao, onSalvar }) {
  const [cliente, setCliente] = useState({ ...CLIENTE_VAZIO, ...valoresIniciais, senha: '' })
  const [salvando, setSalvando] = useState(false)

  function alterarCampo(campo, valor) {
    setCliente({ ...cliente, [campo]: valor })
  }

  async function handleSubmit(evento) {
    evento.preventDefault()
    setSalvando(true)

    // No cadastro vai tudo; na edição o CPF não muda e a senha nova é opcional
    const dados = modoEdicao
      ? { nome: cliente.nome, celular: cliente.celular, senhaNova: cliente.senha }
      : { nome: cliente.nome, cpf: cliente.cpf, celular: cliente.celular, senha: cliente.senha }

    try {
      await onSalvar(dados)
    } finally {
      setSalvando(false)
    }
  }

  return (
    <form onSubmit={handleSubmit}>
      <div className="grade">
        <label>
          Nome completo
          <input value={cliente.nome} onChange={(e) => alterarCampo('nome', e.target.value)} required />
        </label>
        <label>
          CPF
          <input
            value={cliente.cpf}
            onChange={(e) => alterarCampo('cpf', e.target.value)}
            placeholder="000.000.000-00"
            inputMode="numeric"
            disabled={modoEdicao}
            required
          />
        </label>
        <label>
          Celular (com DDD)
          <input
            value={cliente.celular}
            onChange={(e) => alterarCampo('celular', e.target.value)}
            placeholder="(31) 99999-9999"
            inputMode="tel"
            required
          />
        </label>
        <label>
          {modoEdicao ? 'Nova senha (opcional)' : 'Senha (mínimo 6 caracteres)'}
          <input
            type="password"
            value={cliente.senha}
            onChange={(e) => alterarCampo('senha', e.target.value)}
            placeholder={modoEdicao ? 'Deixe em branco para manter' : ''}
            minLength={6}
            required={!modoEdicao}
          />
        </label>
      </div>

      <button type="submit" className="botao" disabled={salvando}>
        {salvando ? 'Salvando...' : textoBotao}
      </button>
    </form>
  )
}

export default FormCliente
