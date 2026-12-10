import { useState } from 'react'
import { categoriaPorCodigo } from '../utils/categorias'
import DesenhoCategoria from './DesenhoCategoria'

// Foto do carro, ou o desenho da categoria sobre a cor "soft" dela quando ainda não há foto.
// Ocupa a caixa onde estiver (quem usa define a altura).
// aviso={false} esconde o texto em espaços pequenos (faixa do cartão, miniatura).
// Se a imagem não abrir (apagada, carro saiu da vitrine), cai no desenho da categoria.
function FotoCarro({ url, categoria, nome, aviso = true, className = '' }) {
  const [urlComErro, setUrlComErro] = useState(null)
  const classeCategoria = 'ac-cat-' + (categoriaPorCodigo(categoria)?.classe || 'todos')
  if (url && url !== urlComErro) {
    return (
      <div className={['ac-foto', classeCategoria, className].filter(Boolean).join(' ')}>
        <img src={url} alt={nome} loading="lazy" onError={() => setUrlComErro(url)} />
      </div>
    )
  }
  return (
    <div className={['ac-foto', 'ac-foto-sem', classeCategoria, className].filter(Boolean).join(' ')}>
      <DesenhoCategoria categoria={categoria} />
      {aviso ? (
        <p className="ac-foto-aviso">A locadora vai adicionar as fotos em breve</p>
      ) : (
        <span className="ac-so-leitor">{nome}, sem foto ainda</span>
      )}
    </div>
  )
}

export default FotoCarro
