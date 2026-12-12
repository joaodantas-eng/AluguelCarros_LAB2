import { useState } from 'react'
import { ehSessaoVencida } from '../services/api'
import { erroDoArquivo } from '../utils/frota'
import { reduzirImagem } from '../utils/reduzirImagem'

// O envio de várias fotos de uma vez, usado nas fotos do carro e na vistoria: uma requisição por foto,
// uma de cada vez (o servidor numera as fotos e confere o limite), com o andamento de cada uma.
// enviar(arquivo) manda uma foto e devolve a foto salva; aoEnviar(foto) recebe cada uma que deu certo
// (resposta vazia é ignorada, nunca vira item nulo na lista). aoMudarEnviando(bool) avisa quem trava a tela.
// Devolve { envios, enviando, escolher }: escolher é o onChange do <input type="file" multiple>;
// envios: [{ chave, nome, estado: 'enviando' | 'ok' | 'erro', mensagem }].
export function useEnvioDeFotos(enviar, { aoEnviar, aoMudarEnviando } = {}) {
  const [envios, setEnvios] = useState([])
  const [enviando, setEnviando] = useState(false)

  function mudarEnvio(chave, mudanca) {
    setEnvios((atuais) => atuais.map((e) => (e.chave === chave ? { ...e, ...mudanca } : e)))
  }

  function marcarEnviando(valor) {
    setEnviando(valor)
    if (aoMudarEnviando) aoMudarEnviando(valor)
  }

  async function escolher(evento) {
    const arquivos = Array.from(evento.target.files)
    evento.target.value = '' // deixa escolher o mesmo arquivo de novo
    if (arquivos.length === 0) return
    const lote = arquivos.map((arquivo, i) => ({ arquivo, chave: Date.now() + '-' + i, nome: arquivo.name }))
    setEnvios(lote.map(({ chave, nome }) => ({ chave, nome, estado: 'enviando', mensagem: '' })))
    marcarEnviando(true)
    for (const item of lote) {
      // O limite de 5 MB vale para a foto já reduzida
      const arquivo = await reduzirImagem(item.arquivo, 'foto')
      const erroLocal = erroDoArquivo(arquivo, 'foto')
      if (erroLocal) {
        mudarEnvio(item.chave, { estado: 'erro', mensagem: erroLocal })
        continue
      }
      try {
        const foto = await enviar(arquivo)
        if (foto && aoEnviar) aoEnviar(foto)
        mudarEnvio(item.chave, { estado: 'ok' })
      } catch (e) {
        // Sessão vencida: a pessoa já está indo para a tela de entrada; as outras fotos não vão
        if (ehSessaoVencida(e)) {
          marcarEnviando(false)
          return
        }
        mudarEnvio(item.chave, { estado: 'erro', mensagem: e.message })
      }
    }
    marcarEnviando(false)
  }

  return { envios, enviando, escolher }
}
