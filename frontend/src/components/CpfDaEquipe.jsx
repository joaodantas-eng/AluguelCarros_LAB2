import { useState } from 'react'
import { formatarCpf } from '../utils/formatar'
import { ocultarCpf } from '../utils/pedido'

// CPF do cliente nas telas da equipe: começa mascarado (quem passa pelo balcão não lê) e o botão mostra o número
// inteiro para conferir com o documento. nome entra no rótulo do botão para o leitor de tela.
function CpfDaEquipe({ cpf, nome }) {
  const [aberto, setAberto] = useState(false)
  if (!cpf) return null
  const texto = aberto ? 'Esconder CPF' : 'Mostrar CPF'
  return (
    <span className="ac-cpf-equipe">
      <span className="ac-sem-quebra">CPF {aberto ? formatarCpf(cpf) : ocultarCpf(cpf)}</span>
      <button type="button" className="ac-link" aria-label={texto + ' de ' + nome} onClick={() => setAberto(!aberto)}>
        {texto}
      </button>
    </span>
  )
}

export default CpfDaEquipe
