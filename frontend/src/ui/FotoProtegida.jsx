import { useImagemProtegida } from './useImagemProtegida'

// Miniatura de uma foto que não é pública (vistoria): buscar(pedidoId, fotoId) devolve o Blob, pedido com o
// token (veja useImagemProtegida). aoAmpliar(url) recebe o endereço da imagem.
function FotoProtegida({ buscar, pedidoId, fotoId, rotulo, aoAmpliar }) {
  const atual = useImagemProtegida(buscar, pedidoId, fotoId)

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
