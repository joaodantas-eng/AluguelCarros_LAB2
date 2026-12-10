import { useEffect, useState } from 'react'

// Miniatura de uma foto que não é pública (vistoria): buscar(pedidoId, fotoId) devolve o Blob, pedido com o
// token; a imagem aparece por URL.createObjectURL, revogado quando a miniatura sai da tela.
// buscar precisa ser uma função estável (as da services/api). aoAmpliar(url) recebe o endereço da imagem.
function FotoProtegida({ buscar, pedidoId, fotoId, rotulo, aoAmpliar }) {
  const [estado, setEstado] = useState({ chave: null, url: null, erro: false })
  const chave = pedidoId + '/' + fotoId

  useEffect(() => {
    let ativo = true
    let criada = null
    buscar(pedidoId, fotoId)
      .then((blob) => {
        if (!blob) return
        criada = URL.createObjectURL(blob)
        if (ativo) setEstado({ chave: pedidoId + '/' + fotoId, url: criada, erro: false })
        else URL.revokeObjectURL(criada)
      })
      .catch(() => {
        if (ativo) setEstado({ chave: pedidoId + '/' + fotoId, url: null, erro: true })
      })
    return () => {
      ativo = false
      if (criada) URL.revokeObjectURL(criada)
    }
  }, [buscar, pedidoId, fotoId])

  const atual = estado.chave === chave ? estado : { url: null, erro: false }

  if (atual.erro) {
    return <span className="ac-vistoria-foto ac-vistoria-foto-erro">Não deu para abrir a foto</span>
  }
  if (!atual.url) {
    return <span className="ac-vistoria-foto ac-vistoria-foto-carregando" aria-label={'Carregando ' + rotulo} />
  }
  return (
    <button type="button" className="ac-vistoria-foto" aria-label={'Ampliar ' + rotulo} onClick={() => aoAmpliar(atual.url)}>
      <img src={atual.url} alt={rotulo} />
    </button>
  )
}

export default FotoProtegida
