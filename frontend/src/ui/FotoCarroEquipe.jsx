import { fotoDoCarroDaEquipe } from '../services/api'
import FotoCarro from './FotoCarro'
import { useImagemProtegida } from './useImagemProtegida'

// FotoCarro nas telas da equipe: os bytes vêm pela rota com token (/api/locadora/automoveis/{id}/fotos/{fotoId}),
// que mostra também a foto de carro desativado. Enquanto carrega, sem foto ou com erro, fica o desenho da categoria.
function FotoCarroEquipe({ automovelId, fotoId, ...resto }) {
  const { url } = useImagemProtegida(fotoDoCarroDaEquipe, automovelId, fotoId)
  return <FotoCarro url={url} {...resto} />
}

export default FotoCarroEquipe
