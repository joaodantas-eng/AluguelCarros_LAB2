import { useEffect, useState } from 'react'
import { sairDaPlataforma, temSessaoDaPlataforma } from '../services/plataforma'
import { aplicarAba, restaurarAba } from '../utils/aba'
import { aplicarTema } from '../utils/tema'
import EntrarPlataforma from './EntrarPlataforma'
import PainelPlataforma from './PainelPlataforma'

// Painel da plataforma (/plataforma): só o administrador do AlugaCar, para cadastrar as locadoras.
// Uma rota só: sem sessão mostra a entrada; com sessão, o painel.
function Plataforma() {
  const [dentro, setDentro] = useState(temSessaoDaPlataforma)
  const [vencida, setVencida] = useState(false)

  useEffect(() => {
    aplicarTema(null)
    aplicarAba('AlugaCar · Plataforma', null)
    return restaurarAba
  }, [])

  function sair(porVencimento) {
    sairDaPlataforma()
    setVencida(porVencimento)
    setDentro(false)
  }

  return (
    <div className="ac">
      {dentro ? (
        <PainelPlataforma aoSair={() => sair(false)} aoVencer={() => sair(true)} />
      ) : (
        <EntrarPlataforma vencida={vencida} aoEntrar={() => setDentro(true)} />
      )}
    </div>
  )
}

export default Plataforma
