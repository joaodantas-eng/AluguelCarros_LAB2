import { useEffect, useState } from 'react'
import { ehSessaoVencida } from '../services/api'

// Imagem que não é pública (vistoria, fotos dos carros na equipe): buscar(a, b) devolve o Blob, pedido com o
// token; a imagem vira endereço por URL.createObjectURL, revogado quando quem usa sai da tela.
// buscar precisa ser uma função estável (as da services/api). Com b vazio não busca nada.
// Devolve { url, erro }: url nula enquanto carrega (ou sem b); erro quando a busca falhou.
export function useImagemProtegida(buscar, a, b) {
  const [estado, setEstado] = useState({ chave: null, url: null, erro: false })
  const chave = a + '/' + b
  const vazio = b === null || b === undefined

  useEffect(() => {
    if (vazio) return undefined
    let ativo = true
    let criada = null
    const minhaChave = a + '/' + b
    buscar(a, b)
      .then((blob) => {
        criada = URL.createObjectURL(blob)
        if (ativo) setEstado({ chave: minhaChave, url: criada, erro: false })
        else URL.revokeObjectURL(criada)
      })
      .catch((e) => {
        if (ativo && !ehSessaoVencida(e)) setEstado({ chave: minhaChave, url: null, erro: true })
      })
    return () => {
      ativo = false
      if (criada) URL.revokeObjectURL(criada)
    }
  }, [buscar, a, b, vazio])

  if (vazio || estado.chave !== chave) return { url: null, erro: false }
  return { url: estado.url, erro: estado.erro }
}
