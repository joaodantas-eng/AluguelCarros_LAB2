import { useState } from 'react'
import Aviso from '../../ui/Aviso'
import Botao from '../../ui/Botao'
import { rotuloData } from '../../utils/datas'
import { corpoDaRetirada, erroDoKm } from '../../utils/extras'
import CamposKmECombustivel from './CamposKmECombustivel'
import useFocoAoAbrir from './useFocoAoAbrir'

// Caixa para registrar a retirada: confirmação, km do painel e combustível
function CaixaRetirar({ pedido, ocupado, aoConfirmar, aoVoltar }) {
  const [km, setKm] = useState('')
  const [combustivel, setCombustivel] = useState('')
  const [erroKm, setErroKm] = useState('')
  const caixa = useFocoAoAbrir()
  return (
    <form
      className="ac-equipe-caixa"
      ref={caixa}
      onSubmit={(evento) => {
        evento.preventDefault()
        const erro = erroDoKm(km, null)
        setErroKm(erro)
        if (!erro) aoConfirmar(corpoDaRetirada(km, combustivel))
      }}
    >
      <Aviso tom="atencao" icone="alerta" titulo="O cliente está retirando o carro agora?">
        {'A retirada estava marcada para ' + rotuloData(pedido.retirada) + '.'}
      </Aviso>
      <CamposKmECombustivel
        km={km}
        combustivel={combustivel}
        erroKm={erroKm}
        dicaKm="Anote para calcular o km rodado na devolução."
        aoMudarKm={setKm}
        aoMudarCombustivel={setCombustivel}
      />
      <div className="ac-equipe-acoes">
        <Botao type="submit" className="ac-botao-compacto" disabled={ocupado}>
          Sim, marcar retirada
        </Botao>
        <Botao variante="secundario" className="ac-botao-compacto" disabled={ocupado} onClick={aoVoltar}>
          Voltar
        </Botao>
      </div>
    </form>
  )
}

export default CaixaRetirar
