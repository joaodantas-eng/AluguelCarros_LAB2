import { useState } from 'react'
import { entrarNaPlataforma } from '../services/plataforma'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Campo, { CampoSenha } from '../ui/Campo'
import TopoLocadora from '../ui/TopoLocadora'

const MARCA = { nome: 'AlugaCar', logoUrl: null }

function EntrarPlataforma({ vencida, aoEntrar }) {
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState('')
  const [ocupado, setOcupado] = useState(false)

  async function entrar(evento) {
    evento.preventDefault()
    setErro('')
    setOcupado(true)
    try {
      await entrarNaPlataforma(email, senha)
      aoEntrar()
    } catch (e) {
      setErro(e.message)
      setOcupado(false)
    }
  }

  return (
    <main className="ac-coluna">
      <TopoLocadora locadora={MARCA} titulo="Plataforma" lead="Só para quem administra o AlugaCar e cadastra as locadoras." />
      <form className="ac-calha ac-formulario" onSubmit={entrar}>
        {vencida && !erro && <Aviso tom="atencao" titulo="Sua sessão terminou.">Entre de novo para continuar.</Aviso>}
        {erro && (
          <Aviso tom="atencao" icone="alerta" titulo="Não deu para entrar." role="alert">
            {erro}
          </Aviso>
        )}
        <Campo
          rotulo="E-mail"
          type="email"
          autoComplete="username"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          required
          autoFocus
        />
        <CampoSenha
          rotulo="Senha"
          autoComplete="current-password"
          value={senha}
          onChange={(e) => setSenha(e.target.value)}
          required
        />
        <Botao type="submit" bloco disabled={ocupado}>
          {ocupado ? 'Entrando…' : 'Entrar'}
        </Botao>
      </form>
    </main>
  )
}

export default EntrarPlataforma
