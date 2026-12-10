import { useState } from 'react'
import { apagarFoto, enviarFoto, ordenarFotos } from '../services/api'
import Aviso from '../ui/Aviso'
import FotoCarroEquipe from '../ui/FotoCarroEquipe'
import Icone from '../ui/Icone'
import { reduzirImagem } from '../utils/reduzirImagem'
import { erroDoArquivo, MAXIMO_FOTOS, moverFoto, TIPOS_DE_IMAGEM } from '../utils/frota'
import Confirmar from './Confirmar'

// Fotos de um carro já salvo: envio de várias de uma vez (uma requisição por foto, com o andamento
// de cada uma), capa (a primeira), reordenar e apagar. automovelId vazio é um carro ainda não salvo.
function FotosDoCarro({ automovelId, fotosIniciais = [], categoria, nome }) {
  const [fotos, setFotos] = useState(fotosIniciais)
  const [envios, setEnvios] = useState([]) // { chave, nome, estado: 'enviando' | 'ok' | 'erro', mensagem }
  const [aviso, setAviso] = useState('')
  const [apagando, setApagando] = useState(null)
  const [ocupado, setOcupado] = useState(false)
  const [enviando, setEnviando] = useState(false)

  if (!automovelId) {
    return (
      <section className="ac-fotos" aria-labelledby="titulo-fotos">
        <h3 className="ac-form-secao" id="titulo-fotos">Fotos</h3>
        <p className="ac-suave ac-texto-sm">Salve o carro para enviar fotos</p>
      </section>
    )
  }

  function mudarEnvio(chave, mudanca) {
    setEnvios((atuais) => atuais.map((e) => (e.chave === chave ? { ...e, ...mudanca } : e)))
  }

  async function enviar(evento) {
    const arquivos = Array.from(evento.target.files)
    evento.target.value = '' // deixa escolher o mesmo arquivo de novo
    if (arquivos.length === 0) return
    setAviso('')
    const lote = arquivos.map((arquivo, i) => ({
      arquivo,
      chave: Date.now() + '-' + i,
      nome: arquivo.name,
      estado: 'enviando',
      mensagem: '',
    }))
    setEnvios(lote.map(({ chave, nome, estado, mensagem }) => ({ chave, nome, estado, mensagem })))
    setEnviando(true)
    // Uma de cada vez: o servidor numera as fotos e confere o limite de cada carro
    for (const item of lote) {
      // O limite de 5 MB vale para a foto já reduzida
      const arquivo = await reduzirImagem(item.arquivo, 'foto')
      const erroLocal = erroDoArquivo(arquivo, 'foto')
      if (erroLocal) {
        mudarEnvio(item.chave, { estado: 'erro', mensagem: erroLocal })
        continue
      }
      try {
        const foto = await enviarFoto(automovelId, arquivo)
        setFotos((atuais) => [...atuais, foto])
        mudarEnvio(item.chave, { estado: 'ok' })
      } catch (e) {
        mudarEnvio(item.chave, { estado: 'erro', mensagem: e.message })
      }
    }
    setEnviando(false)
  }

  async function mover(indice, direcao) {
    const antes = fotos
    const nova = moverFoto(fotos, indice, direcao)
    setFotos(nova) // mostra na hora; se o servidor recusar, volta
    setAviso('')
    setOcupado(true)
    try {
      setFotos(await ordenarFotos(automovelId, nova.map((f) => f.id)))
    } catch (e) {
      setFotos(antes)
      setAviso(e.message)
    } finally {
      setOcupado(false)
    }
  }

  async function apagar() {
    setOcupado(true)
    setAviso('')
    try {
      await apagarFoto(automovelId, apagando.id)
      setFotos((atuais) => atuais.filter((f) => f.id !== apagando.id))
    } catch (e) {
      setAviso(e.message)
    } finally {
      setOcupado(false)
      setApagando(null)
    }
  }

  const cheio = fotos.length >= MAXIMO_FOTOS
  // Durante o envio de fotos, a ordem e o apagar ficam parados (o servidor numera as fotos uma a uma)
  const travado = ocupado || enviando

  return (
    <section className="ac-fotos" aria-labelledby="titulo-fotos">
      <h3 className="ac-form-secao" id="titulo-fotos">Fotos</h3>
      <p className="ac-suave ac-texto-sm">
        A primeira é a capa, que aparece na vitrine. JPEG, PNG ou WebP, até 5 MB cada, no máximo {MAXIMO_FOTOS} fotos.
      </p>

      {aviso && (
        <Aviso tom="atencao" icone="alerta" titulo="Não deu para mudar as fotos." role="alert">
          {aviso}
        </Aviso>
      )}

      {fotos.length > 0 && (
        <ul className="ac-fotos-lista">
          {fotos.map((foto, indice) => (
            <li className="ac-foto-item" key={foto.id}>
              <div className="ac-foto-item-imagem">
                <FotoCarroEquipe
                  automovelId={automovelId}
                  fotoId={foto.id}
                  categoria={categoria}
                  nome={'Foto ' + (indice + 1) + ' de ' + nome}
                  aviso={false}
                />
                {indice === 0 && <span className="ac-foto-capa">Capa</span>}
              </div>
              <div className="ac-foto-item-acoes">
                <button
                  type="button"
                  className="ac-foto-botao"
                  aria-label="Mover para a esquerda"
                  disabled={travado || indice === 0}
                  onClick={() => mover(indice, -1)}
                >
                  ←
                </button>
                <button
                  type="button"
                  className="ac-foto-botao"
                  aria-label="Mover para a direita"
                  disabled={travado || indice === fotos.length - 1}
                  onClick={() => mover(indice, 1)}
                >
                  →
                </button>
                <button
                  type="button"
                  className="ac-foto-apagar"
                  disabled={travado}
                  onClick={() => setApagando(foto)}
                >
                  Apagar foto
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}

      {envios.length > 0 && (
        <ul className="ac-envios" aria-live="polite">
          {envios.map((envio) => (
            <li className={'ac-envio-linha ac-envio-' + envio.estado} key={envio.chave}>
              <Icone nome={envio.estado === 'erro' ? 'alerta' : envio.estado === 'ok' ? 'check' : 'relogio'} tamanho={16} />
              <span className="ac-envio-nome">{envio.nome}</span>
              <span className="ac-envio-estado">
                {envio.estado === 'enviando' && 'Enviando…'}
                {envio.estado === 'ok' && 'Enviada'}
                {envio.estado === 'erro' && envio.mensagem}
              </span>
            </li>
          ))}
        </ul>
      )}

      <label className={'ac-botao ac-botao-secundario ac-envio-arquivo' + (cheio || enviando ? ' ac-envio-desligado' : '')}>
        <Icone nome="mais" tamanho={18} />
        {enviando ? 'Enviando…' : cheio ? 'Limite de fotos atingido' : 'Enviar fotos'}
        <input
          type="file"
          className="ac-so-leitor"
          accept={TIPOS_DE_IMAGEM}
          multiple
          disabled={cheio || enviando}
          onChange={enviar}
        />
      </label>

      {apagando && (
        <Confirmar
          titulo="Apagar esta foto?"
          texto="Ela some da vitrine. Isso não dá para desfazer."
          rotulo="Apagar"
          rotuloOcupado="Apagando…"
          ocupado={ocupado}
          aoConfirmar={apagar}
          aoFechar={() => setApagando(null)}
        />
      )}
    </section>
  )
}

export default FotosDoCarro
