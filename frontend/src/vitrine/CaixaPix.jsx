import { useState } from 'react'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Icone from '../ui/Icone'

// "Pague pelo Pix" com a chave da locadora e o botão "Copiar chave". O site não processa o pagamento.
function CaixaPix({ chave }) {
  const [aviso, setAviso] = useState(null) // { tom: 'ok' | 'atencao', texto }

  async function copiar() {
    try {
      await navigator.clipboard.writeText(chave)
      setAviso({ tom: 'ok', texto: 'Chave copiada' })
    } catch {
      // sem permissão ou sem a função (endereço sem https): a pessoa copia o texto à mão
      setAviso({ tom: 'atencao', texto: 'Não deu para copiar. Selecione a chave e copie.' })
    }
  }

  return (
    <div className="ac-pix">
      <p className="ac-pix-titulo">
        <Icone nome="dinheiro" tamanho={16} />
        Pague pelo Pix
      </p>
      <p className="ac-pix-chave">{chave}</p>
      <Botao variante="secundario" bloco onClick={copiar}>
        Copiar chave
      </Botao>
      <div role="status">
        {aviso && (
          <Aviso tom={aviso.tom} icone={aviso.tom === 'ok' ? 'check' : 'alerta'} titulo={aviso.texto} className="ac-pix-aviso" />
        )}
      </div>
    </div>
  )
}

export default CaixaPix
