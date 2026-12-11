import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { apagarFotoVistoria, enviarFotoVistoria, fotoDaVistoria, vistoriaDoPedido } from '../services/api'
import Aviso from '../ui/Aviso'
import AvisoFalhaCarga from '../ui/AvisoFalhaCarga'
import FotoAmpliada from '../ui/FotoAmpliada'
import FotoProtegida from '../ui/FotoProtegida'
import Icone from '../ui/Icone'
import { linkDoPedido } from '../utils/agenda'
import { erroDoArquivo } from '../utils/frota'
import { reduzirImagem } from '../utils/reduzirImagem'
import {
  fotosDoMomento,
  MAXIMO_FOTOS_VISTORIA,
  MOMENTOS,
  podeApagarFoto,
  podeEnviarNoMomento,
  podeTentarDeNovo,
  textoDoPrazo,
} from '../utils/vistoria'
import Confirmar from './Confirmar'

// Uma seção da vistoria ("Na retirada" ou "Na devolução"): as fotos, o apagar (dentro do prazo) e o envio
// de várias de uma vez, pela câmera ou pela galeria, uma requisição por foto.
function SecaoDoMomento({ pedidoId, momento, vistoria, agora, travado, aoEnviar, aoPedirApagar, aoAmpliar, setEnviando }) {
  const [envios, setEnvios] = useState([]) // { chave, nome, estado: 'enviando' | 'ok' | 'erro', mensagem }
  const fotos = fotosDoMomento(vistoria.fotos, momento.codigo)
  const aceita = podeEnviarNoMomento(momento.codigo, vistoria.status)
  const cheio = fotos.length >= MAXIMO_FOTOS_VISTORIA

  function mudarEnvio(chave, mudanca) {
    setEnvios((atuais) => atuais.map((e) => (e.chave === chave ? { ...e, ...mudanca } : e)))
  }

  async function enviar(evento) {
    const arquivos = Array.from(evento.target.files)
    evento.target.value = '' // deixa escolher o mesmo arquivo de novo
    if (arquivos.length === 0) return
    const lote = arquivos.map((arquivo, i) => ({ arquivo, chave: Date.now() + '-' + i, nome: arquivo.name }))
    setEnvios(lote.map(({ chave, nome }) => ({ chave, nome, estado: 'enviando', mensagem: '' })))
    setEnviando(true)
    // Uma de cada vez: o servidor numera as fotos e confere o limite de cada momento
    for (const item of lote) {
      const arquivo = await reduzirImagem(item.arquivo, 'foto')
      const erroLocal = erroDoArquivo(arquivo, 'foto')
      if (erroLocal) {
        mudarEnvio(item.chave, { estado: 'erro', mensagem: erroLocal })
        continue
      }
      try {
        const foto = await enviarFotoVistoria(pedidoId, momento.codigo, arquivo)
        if (foto) aoEnviar(foto)
        mudarEnvio(item.chave, { estado: 'ok' })
      } catch (e) {
        mudarEnvio(item.chave, { estado: 'erro', mensagem: e.message })
      }
    }
    setEnviando(false)
  }

  const idTitulo = 'titulo-vistoria-' + momento.codigo
  return (
    <section className="ac-fotos" aria-labelledby={idTitulo}>
      <h2 className="ac-form-secao" id={idTitulo}>
        {momento.titulo}
      </h2>

      {fotos.length === 0 && (
        <p className="ac-suave ac-texto-sm">
          {aceita
            ? 'Nenhuma foto ainda.'
            : 'As fotos da devolução entram depois de registrar a devolução do carro.'}
        </p>
      )}

      {fotos.length > 0 && (
        <ul className="ac-fotos-lista">
          {fotos.map((foto, indice) => {
            const rotulo = momento.titulo + ', foto ' + (indice + 1) + ' de ' + fotos.length
            return (
              <li className="ac-foto-item" key={foto.id}>
                <FotoProtegida
                  buscar={fotoDaVistoria}
                  pedidoId={pedidoId}
                  fotoId={foto.id}
                  rotulo={rotulo}
                  aoAmpliar={(url) => aoAmpliar({ url, rotulo })}
                />
                {podeApagarFoto(foto, vistoria, agora) && (
                  <div className="ac-foto-item-acoes">
                    <button type="button" className="ac-foto-apagar" disabled={travado} onClick={() => aoPedirApagar(foto)}>
                      Apagar foto
                    </button>
                  </div>
                )}
              </li>
            )
          })}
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

      {aceita && (
        <label className={'ac-botao ac-botao-secundario ac-envio-arquivo' + (cheio || travado ? ' ac-envio-desligado' : '')}>
          <Icone nome="mais" tamanho={18} />
          {cheio ? 'Limite de ' + MAXIMO_FOTOS_VISTORIA + ' fotos atingido' : 'Tirar ou escolher fotos'}
          <input
            type="file"
            className="ac-so-leitor"
            accept="image/*"
            capture="environment"
            multiple
            disabled={cheio || travado}
            onChange={enviar}
          />
        </label>
      )}
    </section>
  )
}

// Vistoria do pedido (/equipe/pedidos/:id/vistoria): fotos do carro na retirada e na devolução.
// As fotos protegem o cliente e a locadora: passado o prazo, ficam fixas.
function Vistoria() {
  const { id } = useParams()
  const [carga, setCarga] = useState({ id: null, vistoria: null, erro: null })
  const [apagando, setApagando] = useState(null)
  const [ocupado, setOcupado] = useState(false)
  const [enviando, setEnviando] = useState(false)
  const [aviso, setAviso] = useState('')
  const [ampliada, setAmpliada] = useState(null) // { url, rotulo }
  const [tentativa, setTentativa] = useState(0)
  // A hora usada para o prazo de apagar: a da carga, renovada a cada envio ou apagar (o servidor confere de novo)
  const [agora, setAgora] = useState(() => new Date())

  useEffect(() => {
    let ativo = true
    vistoriaDoPedido(id)
      .then((vistoria) => {
        if (!ativo) return
        setAgora(new Date())
        setCarga({ id, vistoria, erro: null })
      })
      .catch((e) => ativo && setCarga({ id, vistoria: null, erro: e.message, repetir: podeTentarDeNovo(e) }))
    return () => {
      ativo = false
    }
  }, [id, tentativa])

  const carregando = carga.id !== id
  const vistoria = carregando ? null : carga.vistoria

  function adicionarFoto(foto) {
    setAgora(new Date())
    setCarga((atual) => ({ ...atual, vistoria: { ...atual.vistoria, fotos: [...atual.vistoria.fotos, foto] } }))
  }

  async function apagar() {
    setAgora(new Date())
    setOcupado(true)
    setAviso('')
    try {
      await apagarFotoVistoria(id, apagando.id)
      // As que sobraram no momento são renumeradas pelo servidor; aqui basta tirar da lista
      setCarga((atual) => ({
        ...atual,
        vistoria: { ...atual.vistoria, fotos: atual.vistoria.fotos.filter((f) => f.id !== apagando.id) },
      }))
    } catch (e) {
      setAviso(e.message)
    } finally {
      setOcupado(false)
      setApagando(null)
    }
  }

  return (
    <main className="ac-equipe-pagina">
      <header className="ac-equipe-cabecalho">
        <h1 className="ac-titulo">Vistoria do pedido nº {id}</h1>
        <p className="ac-suave ac-texto-sm">
          Fotos do carro na retirada e na devolução, no máximo {MAXIMO_FOTOS_VISTORIA} em cada uma. O cliente vê as
          fotos em Meus aluguéis.
        </p>
        <Link to={linkDoPedido(id)}>Voltar ao pedido</Link>
      </header>

      {carregando && <p className="ac-suave ac-texto-sm">Carregando a vistoria…</p>}

      {!carregando && carga.erro && !carga.repetir && (
        <Aviso tom="atencao" icone="alerta" titulo={carga.erro} role="alert" />
      )}

      {!carregando && carga.erro && carga.repetir && (
        <AvisoFalhaCarga
          oque="as fotos da vistoria"
          aoTentarDeNovo={() => {
            setCarga({ id: null, vistoria: null, erro: null })
            setTentativa((n) => n + 1)
          }}
        />
      )}

      {vistoria && (
        <>
          <p className="ac-campo-dica">{textoDoPrazo(vistoria, agora)}</p>

          {aviso && (
            <Aviso tom="atencao" icone="alerta" titulo="Não deu para apagar a foto." role="alert">
              {aviso}
            </Aviso>
          )}

          {MOMENTOS.map((momento) => (
            <SecaoDoMomento
              key={momento.codigo}
              pedidoId={id}
              momento={momento}
              vistoria={vistoria}
              agora={agora}
              travado={ocupado || enviando}
              setEnviando={setEnviando}
              aoEnviar={adicionarFoto}
              aoPedirApagar={setApagando}
              aoAmpliar={setAmpliada}
            />
          ))}
        </>
      )}

      {apagando && (
        <Confirmar
          titulo="Apagar esta foto?"
          texto="Ela sai da vistoria do pedido. Isso não dá para desfazer."
          rotulo="Apagar"
          rotuloOcupado="Apagando…"
          ocupado={ocupado}
          aoConfirmar={apagar}
          aoFechar={() => setApagando(null)}
        />
      )}

      {ampliada && <FotoAmpliada url={ampliada.url} rotulo={ampliada.rotulo} aoFechar={() => setAmpliada(null)} />}
    </main>
  )
}

export default Vistoria
