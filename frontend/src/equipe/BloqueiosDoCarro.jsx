import { useEffect, useState } from 'react'
import { bloquearCarro, bloqueiosDoCarro, tirarBloqueio, ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Campo from '../ui/Campo'
import { bloqueiosVigentes, corpoDoBloqueio, periodoDoBloqueio, proximoFimDeBloqueio } from '../utils/bloqueio'
import Confirmar from './Confirmar'

const VAZIO = { primeiroDia: '', ultimoDia: '', motivo: '' }

// "Bloquear datas" de um carro já salvo (revisão, funilaria...): nesses dias o carro aparece ocupado
// na vitrine e não aceita pedidos. Lista os bloqueios que ainda não terminaram. automovelId vazio é carro novo.
function BloqueiosDoCarro({ automovelId }) {
  const [bloqueios, setBloqueios] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [novo, setNovo] = useState(VAZIO)
  const [salvando, setSalvando] = useState(false)
  const [erro, setErro] = useState('')
  const [tirando, setTirando] = useState(null)
  const [ocupado, setOcupado] = useState(false)
  const [agora, setAgora] = useState(() => new Date()) // sobe quando um bloqueio termina, para ele sair da lista

  useEffect(() => {
    if (!automovelId) return undefined
    let ativo = true
    bloqueiosDoCarro(automovelId)
      .then((lista) => ativo && setBloqueios(lista))
      .catch((e) => ativo && !ehSessaoVencida(e) && setErro(e.message))
      .finally(() => ativo && setCarregando(false))
    return () => {
      ativo = false
    }
  }, [automovelId])

  // Um bloqueio que termina com a tela aberta some da lista sem recarregar
  useEffect(() => {
    const fim = proximoFimDeBloqueio(bloqueios, new Date())
    if (!fim) return undefined
    const espera = Math.min(fim.getTime() - Date.now() + 50, 2147483647)
    const relogio = setTimeout(() => setAgora(new Date()), espera)
    return () => clearTimeout(relogio)
  }, [bloqueios, agora])

  if (!automovelId) {
    return (
      <section className="ac-fotos" aria-labelledby="titulo-bloqueios">
        <h3 className="ac-form-secao" id="titulo-bloqueios">Bloquear datas</h3>
        <p className="ac-suave ac-texto-sm">Salve o carro para bloquear datas</p>
      </section>
    )
  }

  function alterar(campo, valor) {
    setNovo((atual) => ({ ...atual, [campo]: valor }))
  }

  async function bloquear(evento) {
    evento.preventDefault()
    setSalvando(true)
    setErro('')
    try {
      const criado = await bloquearCarro(automovelId, corpoDoBloqueio(novo))
      setBloqueios((atuais) => [...atuais, criado].sort((a, b) => a.inicio.localeCompare(b.inicio)))
      setNovo(VAZIO)
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErro(e.message)
    } finally {
      setSalvando(false)
    }
  }

  async function tirar() {
    setOcupado(true)
    setErro('')
    try {
      await tirarBloqueio(automovelId, tirando.id)
      setBloqueios((atuais) => atuais.filter((b) => b.id !== tirando.id))
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErro(e.message)
    } finally {
      setOcupado(false)
      setTirando(null)
    }
  }

  const vigentes = bloqueiosVigentes(bloqueios, agora)

  return (
    <section className="ac-fotos" aria-labelledby="titulo-bloqueios">
      <h3 className="ac-form-secao" id="titulo-bloqueios">Bloquear datas</h3>
      <p className="ac-suave ac-texto-sm">
        Nesses dias o carro aparece ocupado na vitrine e não aceita pedidos. Ele volta a ficar livre no dia seguinte
        ao último dia.
      </p>

      {erro && (
        <Aviso tom="atencao" icone="alerta" titulo="Não deu para mudar os bloqueios." role="alert">
          {erro}
        </Aviso>
      )}

      {carregando ? (
        <p className="ac-suave ac-texto-sm">Carregando bloqueios…</p>
      ) : (
        vigentes.length > 0 && (
          <ul className="ac-bloqueios">
            {vigentes.map((b) => (
              <li className="ac-bloqueio" key={b.id}>
                <div>
                  <strong>{periodoDoBloqueio(b)}</strong>
                  <span className="ac-suave ac-texto-sm">{b.motivo}</span>
                </div>
                <Botao
                  variante="secundario"
                  className="ac-botao-compacto"
                  disabled={ocupado}
                  onClick={() => setTirando(b)}
                >
                  Tirar bloqueio
                </Botao>
              </li>
            ))}
          </ul>
        )
      )}

      <form className="ac-bloqueio-form" onSubmit={bloquear}>
        <div className="ac-form-grade">
          <Campo
            rotulo="Primeiro dia"
            type="date"
            value={novo.primeiroDia}
            onChange={(e) => alterar('primeiroDia', e.target.value)}
            required
          />
          <Campo
            rotulo="Último dia"
            type="date"
            value={novo.ultimoDia}
            min={novo.primeiroDia || undefined}
            onChange={(e) => alterar('ultimoDia', e.target.value)}
            required
          />
        </div>
        <Campo
          rotulo="Motivo"
          value={novo.motivo}
          onChange={(e) => alterar('motivo', e.target.value)}
          placeholder="Ex.: Revisão"
          minLength={3}
          maxLength={80}
          required
        />
        <Botao type="submit" variante="secundario" className="ac-botao-compacto" disabled={salvando}>
          {salvando ? 'Bloqueando…' : 'Bloquear datas'}
        </Botao>
      </form>

      {tirando && (
        <Confirmar
          titulo="Tirar este bloqueio?"
          texto={'O carro volta a aceitar pedidos em ' + periodoDoBloqueio(tirando) + '.'}
          rotulo="Tirar bloqueio"
          rotuloOcupado="Tirando…"
          ocupado={ocupado}
          perigo={false}
          aoConfirmar={tirar}
          aoFechar={() => setTirando(null)}
        />
      )}
    </section>
  )
}

export default BloqueiosDoCarro
