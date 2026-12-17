import { useRef, useState } from 'react'
import { contratoPadrao, ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Campo, { CaixaMarcar } from '../ui/Campo'
import { avisoContratoSemAdicionais, CAMPOS_CONTRATO, EXEMPLO_PREVIA, LIMITE_MODELO, preencherPrevia } from '../utils/contrato'

// Seção "Contrato" da tela da locadora (só o dono): exigir o contrato, o texto do modelo, os campos
// {...} que o site preenche e a prévia com dados de exemplo. Tudo é salvo junto no "Salvar" do formulário.
// padrao: o texto é o contrato padrão do site; adicionais: a lista da seção Adicionais (para o aviso de que o
// modelo próprio não cita os adicionais). semTitulo: o título já está no topo da seção recolhível (com o mesmo id).
function ContratoDaLocadora({ exigir, modelo, padrao = false, adicionais = [], aoMudar, semTitulo = false }) {
  const caixa = useRef(null)
  const [erro, setErro] = useState('')
  const [buscando, setBuscando] = useState(false)
  const semAdicionais = avisoContratoSemAdicionais({ modelo, padrao, adicionais })

  // Põe o {campo} onde está o cursor (ou no lugar do trecho selecionado) e devolve o foco à caixa
  function inserirCampo(campo) {
    const elemento = caixa.current
    const marca = '{' + campo + '}'
    const inicio = elemento ? elemento.selectionStart : modelo.length
    const fim = elemento ? elemento.selectionEnd : modelo.length
    const novo = modelo.slice(0, inicio) + marca + modelo.slice(fim)
    if (novo.length > LIMITE_MODELO) return
    aoMudar('modeloContrato', novo)
    if (elemento) {
      const posicao = inicio + marca.length
      requestAnimationFrame(() => {
        elemento.focus()
        elemento.setSelectionRange(posicao, posicao)
      })
    }
  }

  async function voltarAoPadrao() {
    setErro('')
    setBuscando(true)
    try {
      const padrao = await contratoPadrao()
      if (padrao) aoMudar('modeloContrato', padrao.texto)
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErro(e.message)
    } finally {
      setBuscando(false)
    }
  }

  return (
    <section aria-labelledby="titulo-contrato">
      {!semTitulo && (
        <h2 className="ac-form-secao" id="titulo-contrato">
          Contrato
        </h2>
      )}

      <CaixaMarcar checked={exigir} onChange={(e) => aoMudar('exigirContrato', e.target.checked)}>
        Exigir contrato assinado pelo site
      </CaixaMarcar>

      <Aviso tom="atencao" icone="alerta" titulo="Este é um modelo de partida. Peça a um advogado para revisar antes de usar." className="ac-contrato-aviso" />

      <div className="ac-contrato-modelo">
        <Campo
          como="textarea"
          ref={caixa}
          rotulo="Texto do contrato"
          value={modelo}
          onChange={(e) => aoMudar('modeloContrato', e.target.value)}
          maxLength={LIMITE_MODELO}
          rows={14}
          dica={modelo.length + ' de ' + LIMITE_MODELO}
          className="ac-contrato-texto"
        />

        <div className="ac-contrato-campos">
          <h3 className="ac-campo-rotulo" id="titulo-campos-contrato">Campos que o site preenche</h3>
          <p className="ac-campo-dica">Toque num campo para colocá-lo onde está o cursor.</p>
          <ul aria-labelledby="titulo-campos-contrato">
            {CAMPOS_CONTRATO.map((campo) => (
              <li key={campo}>
                <button type="button" className="ac-contrato-campo" onClick={() => inserirCampo(campo)}>
                  {'{' + campo + '}'}
                </button>
              </li>
            ))}
          </ul>
        </div>
      </div>

      {semAdicionais && (
        <Aviso tom="atencao" icone="alerta" titulo="Os adicionais ficaram fora do contrato.">
          {semAdicionais}
        </Aviso>
      )}

      <div className="ac-equipe-acoes">
        <Botao variante="secundario" className="ac-botao-compacto" disabled={buscando} onClick={voltarAoPadrao}>
          {buscando ? 'Buscando…' : 'Voltar ao contrato padrão'}
        </Botao>
      </div>
      {erro && (
        <Aviso tom="atencao" icone="alerta" titulo="Não deu para buscar o contrato padrão." role="alert">
          {erro}
        </Aviso>
      )}

      <h3 className="ac-campo-rotulo ac-contrato-previa-titulo" id="titulo-previa-contrato">Prévia com dados de exemplo</h3>
      <pre className="ac-contrato-previa" tabIndex={0} aria-labelledby="titulo-previa-contrato">
        {preencherPrevia(modelo, EXEMPLO_PREVIA)}
      </pre>
    </section>
  )
}

export default ContratoDaLocadora
