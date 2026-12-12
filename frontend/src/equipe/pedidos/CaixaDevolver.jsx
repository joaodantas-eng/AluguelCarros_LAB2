import { useState } from 'react'
import { previaDaDevolucao, ehSessaoVencida } from '../../services/api'
import Aviso from '../../ui/Aviso'
import Botao from '../../ui/Botao'
import Campo from '../../ui/Campo'
import {
  camposDaDevolucao,
  corpoDaDevolucao,
  corpoDaPrevia,
  erroDoKm,
  linhasDaPrevia,
  nomeDoNivel,
  perguntaDosExtras,
} from '../../utils/extras'
import CamposKmECombustivel from './CamposKmECombustivel'
import useFocoAoAbrir from './useFocoAoAbrir'
import usePrevia from './usePrevia'

// Data e hora de agora no formato do campo datetime-local (hora do computador)
function agoraParaCampo() {
  const agora = new Date()
  agora.setMinutes(agora.getMinutes() - agora.getTimezoneOffset())
  return agora.toISOString().slice(0, 16)
}

// O que a prévia mostra: "Km rodado: 520 km", os extras e o total deles (ou o erro, ou "Calculando...")
function ResumoDaPrevia({ previa }) {
  if (!previa) return null
  return (
    <div className="ac-previa-devolucao" aria-live="polite">
      {previa.calculando && <p className="ac-suave ac-texto-sm">Calculando os extras...</p>}
      {previa.erro && <p className="ac-campo-erro">{previa.erro}</p>}
      {previa.dados && (
        <ul className="ac-previa-linhas">
          {linhasDaPrevia(previa.dados).map((linha) => (
            <li key={linha}>{linha}</li>
          ))}
        </ul>
      )}
    </div>
  )
}

// Caixa para registrar a devolução: dia e hora em que o carro voltou, km do painel e combustível, com a prévia
// do km rodado e dos extras. Com extras, pede uma segunda confirmação. corrigindo = o dono corrigindo uma
// devolução já registrada (os campos começam com o que foi gravado).
function CaixaDevolver({ pedido, corrigindo = false, ocupado, aoConfirmar, aoVoltar }) {
  const [campos] = useState(() => camposDaDevolucao(pedido, corrigindo))
  const [quando, setQuando] = useState(() => campos.quando || agoraParaCampo())
  const [km, setKm] = useState(campos.km)
  const [combustivel, setCombustivel] = useState(campos.combustivel)
  const [erroKm, setErroKm] = useState('')
  const [conferindo, setConferindo] = useState(false)
  const [confirmacao, setConfirmacao] = useState(null) // { corpo, pergunta, linhas }
  const kmRetirada = pedido.kmRetirada ?? null
  const previa = usePrevia(pedido.id, corpoDaPrevia(quando, km, combustivel, kmRetirada))
  const botao = corrigindo ? 'Salvar correção' : 'Confirmar devolução'
  // A caixa troca entre o formulário e a segunda confirmação: o foco acompanha a etapa
  const caixa = useFocoAoAbrir(Boolean(confirmacao))

  // Antes de gravar, confere os extras com uma prévia nova (a da tela pode estar atrasada)
  async function enviar(evento) {
    evento.preventDefault()
    const erro = erroDoKm(km, kmRetirada)
    setErroKm(erro)
    if (erro) return
    const corpo = corpoDaDevolucao(quando, km, combustivel)
    setConferindo(true)
    try {
      const dados = await previaDaDevolucao(pedido.id, corpo)
      const pergunta = perguntaDosExtras(dados)
      if (pergunta) {
        setConfirmacao({ corpo, pergunta, linhas: linhasDaPrevia(dados) })
        return
      }
    } catch (e) {
      // Sessão vencida: a pessoa já está indo para a tela de entrada
      if (ehSessaoVencida(e)) return
      // Outro erro: a devolução de verdade responde com o mesmo erro, mostrado no cartão
    } finally {
      setConferindo(false)
    }
    aoConfirmar(corpo)
  }

  if (confirmacao) {
    return (
      <div className="ac-equipe-caixa" ref={caixa}>
        <Aviso tom="atencao" icone="alerta" titulo={confirmacao.pergunta}>
          <ul className="ac-previa-linhas">
            {confirmacao.linhas.map((linha) => (
              <li key={linha}>{linha}</li>
            ))}
          </ul>
          <div className="ac-aviso-acao ac-aviso-acoes">
            <Botao className="ac-botao-compacto" disabled={ocupado} onClick={() => aoConfirmar(confirmacao.corpo)}>
              {corrigindo ? 'Sim, salvar correção' : 'Sim, confirmar devolução'}
            </Botao>
            <Botao variante="secundario" className="ac-botao-compacto" disabled={ocupado} onClick={() => setConfirmacao(null)}>
              Voltar e conferir
            </Botao>
          </div>
        </Aviso>
      </div>
    )
  }

  return (
    <form className="ac-equipe-caixa" ref={caixa} onSubmit={enviar}>
      {corrigindo && (
        <Aviso tom="atencao" icone="alerta" titulo={'Corrigir a devolução do pedido nº ' + pedido.id}>
          Os extras são calculados de novo com as regras gravadas neste pedido.
        </Aviso>
      )}
      <Campo
        rotulo="Quando o carro voltou (dia e hora)"
        type="datetime-local"
        value={quando}
        onChange={(e) => setQuando(e.target.value)}
        required
      />
      <CamposKmECombustivel
        km={km}
        combustivel={combustivel}
        erroKm={erroKm}
        dicaKm={kmRetirada !== null ? 'Na retirada: ' + kmRetirada.toLocaleString('pt-BR') + ' km' : undefined}
        dicaCombustivel={pedido.combustivelRetirada ? 'Na retirada: ' + nomeDoNivel(pedido.combustivelRetirada) : undefined}
        aoMudarKm={setKm}
        aoMudarCombustivel={setCombustivel}
      />
      <ResumoDaPrevia previa={previa} />
      <div className="ac-equipe-acoes">
        <Botao type="submit" className="ac-botao-compacto" disabled={ocupado || conferindo}>
          {botao}
        </Botao>
        <Botao variante="secundario" className="ac-botao-compacto" disabled={ocupado || conferindo} onClick={aoVoltar}>
          Voltar
        </Botao>
      </div>
    </form>
  )
}

export default CaixaDevolver
