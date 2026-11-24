import { useState } from 'react'
import { formatarMoeda } from '../utils/formatar'
import SeletorFipe from './SeletorFipe'
import Mensagem from './Mensagem'

const CATEGORIAS = { HATCH: 'Hatch', SEDA: 'Sedã', SUV: 'SUV' }
const CAMBIOS = { MANUAL: 'Manual', AUTOMATICO: 'Automático' }
const DOCUMENTOS = {
  CNH: 'CNH',
  COMPROVANTE_RESIDENCIA: 'Comprovante de residência',
  COMPROVANTE_RENDA: 'Comprovante de renda',
  CAUCAO: 'Caução',
  OUTRO: 'Outro',
}

const CARRO_VAZIO = {
  marca: '',
  modelo: '',
  ano: '',
  cor: '',
  placa: '',
  numeroFrota: '',
  categoria: 'HATCH',
  cambio: 'MANUAL',
  lugares: 5,
  malas: 2,
  valorDiaria: '',
  documentosExigidos: [],
  observacaoDocumentos: '',
  codigoFipe: '',
  combustivel: '',
}

// Código de ano que a tabela FIPE usa para carro zero km
const ANO_ZERO_KM_FIPE = 32000

/**
 * Formulário de carro da frota.
 * A FIPE preenche marca, modelo, ano, combustível e código; tudo pode ser corrigido à mão.
 * O valor da diária só pode ser mudado pelo dono (para o atendente o campo fica travado).
 * Documentos: só dizemos quais a locadora pede. Nunca há envio de arquivo (LGPD).
 */
function FormAutomovel({ valoresIniciais, ehDono, textoBotao, onSalvar, onCancelar }) {
  const [carro, setCarro] = useState({ ...CARRO_VAZIO, ...valoresIniciais })
  const [valorFipe, setValorFipe] = useState(null)
  const [salvando, setSalvando] = useState(false)
  const [erro, setErro] = useState('')

  // Atendente só pode cadastrar carro novo quando a diária for informada pelo dono; na edição ela fica travada
  const diariaTravada = !ehDono && !!valoresIniciais

  function alterarCampo(campo, valor) {
    setCarro((atual) => ({ ...atual, [campo]: valor }))
  }

  function aplicarFipe(veiculo) {
    setCarro((atual) => ({
      ...atual,
      marca: veiculo.marca || '',
      modelo: veiculo.modelo || '',
      // A FIPE usa 32000 para zero km: vira o ano que vem (o modelo do ano atual + 1)
      ano: veiculo.ano === ANO_ZERO_KM_FIPE ? new Date().getFullYear() + 1 : veiculo.ano || '',
      combustivel: veiculo.combustivel || '',
      codigoFipe: veiculo.codigoFipe || '',
    }))
    setValorFipe(veiculo.valor)
  }

  function alternarDocumento(documento) {
    const atuais = carro.documentosExigidos
    alterarCampo(
      'documentosExigidos',
      atuais.includes(documento) ? atuais.filter((d) => d !== documento) : [...atuais, documento],
    )
  }

  async function handleSubmit(evento) {
    evento.preventDefault()
    setSalvando(true)
    setErro('')
    try {
      await onSalvar({
        ...carro,
        ano: Number(carro.ano),
        numeroFrota: Number(carro.numeroFrota),
        lugares: Number(carro.lugares),
        malas: Number(carro.malas),
        valorDiaria: Number(carro.valorDiaria),
        placa: carro.placa.trim().toUpperCase(),
      })
    } catch (e) {
      setErro(e.message)
    } finally {
      setSalvando(false)
    }
  }

  return (
    <form onSubmit={handleSubmit}>
      <h3 className="secao-form">
        Buscar na tabela FIPE <small>(opcional, preenche marca, modelo e ano para você)</small>
      </h3>
      <SeletorFipe onSelecionar={aplicarFipe} />
      {valorFipe !== null && <p className="texto-suave">Valor FIPE: {formatarMoeda(valorFipe)} (só uma referência)</p>}

      <h3 className="secao-form">Dados do carro</h3>
      <div className="grade">
        <label>
          Marca
          <input value={carro.marca} onChange={(e) => alterarCampo('marca', e.target.value)} required />
        </label>
        <label>
          Modelo
          <input value={carro.modelo} onChange={(e) => alterarCampo('modelo', e.target.value)} required />
        </label>
        <label>
          Ano
          <input
            type="number"
            value={carro.ano}
            onChange={(e) => alterarCampo('ano', e.target.value)}
            min="1990"
            required
          />
        </label>
        <label>
          Cor
          <input value={carro.cor} onChange={(e) => alterarCampo('cor', e.target.value)} required />
        </label>
        <label>
          Placa
          <input value={carro.placa} onChange={(e) => alterarCampo('placa', e.target.value)} maxLength={10} required />
        </label>
        <label>
          Número da frota
          <input
            type="number"
            value={carro.numeroFrota}
            onChange={(e) => alterarCampo('numeroFrota', e.target.value)}
            min="1"
            required
          />
        </label>
        <label>
          Categoria
          <select value={carro.categoria} onChange={(e) => alterarCampo('categoria', e.target.value)}>
            {Object.entries(CATEGORIAS).map(([valor, texto]) => (
              <option key={valor} value={valor}>
                {texto}
              </option>
            ))}
          </select>
        </label>
        <label>
          Câmbio
          <select value={carro.cambio} onChange={(e) => alterarCampo('cambio', e.target.value)}>
            {Object.entries(CAMBIOS).map(([valor, texto]) => (
              <option key={valor} value={valor}>
                {texto}
              </option>
            ))}
          </select>
        </label>
        <label>
          Lugares
          <input
            type="number"
            value={carro.lugares}
            onChange={(e) => alterarCampo('lugares', e.target.value)}
            min="1"
            max="9"
            required
          />
        </label>
        <label>
          Malas
          <input
            type="number"
            value={carro.malas}
            onChange={(e) => alterarCampo('malas', e.target.value)}
            min="0"
            max="10"
            required
          />
        </label>
        <label>
          Combustível
          <input value={carro.combustivel ?? ''} onChange={(e) => alterarCampo('combustivel', e.target.value)} />
        </label>
        <label>
          Valor da diária (R$)
          <input
            type="number"
            step="0.01"
            min="0.01"
            value={carro.valorDiaria}
            onChange={(e) => alterarCampo('valorDiaria', e.target.value)}
            disabled={diariaTravada}
            required
          />
          {diariaTravada && <small className="texto-suave">Só o dono da locadora pode mudar a diária.</small>}
        </label>
      </div>

      <h3 className="secao-form">
        Documentos que a locadora vai pedir <small>(o cliente envia pelo WhatsApp antes da retirada; o site não guarda arquivos)</small>
      </h3>
      <div className="botoes">
        {Object.entries(DOCUMENTOS).map(([valor, texto]) => (
          <label key={valor} className="opcao-caixa">
            <input
              type="checkbox"
              checked={carro.documentosExigidos.includes(valor)}
              onChange={() => alternarDocumento(valor)}
            />
            {texto}
          </label>
        ))}
      </div>
      <label>
        Observação sobre os documentos (opcional)
        <textarea
          value={carro.observacaoDocumentos || ''}
          onChange={(e) => alterarCampo('observacaoDocumentos', e.target.value)}
          maxLength={300}
          rows={2}
        />
      </label>

      <Mensagem tipo="erro">{erro}</Mensagem>

      <div className="botoes">
        <button type="submit" className="botao" disabled={salvando}>
          {salvando ? 'Salvando...' : textoBotao}
        </button>
        <button type="button" className="botao botao-secundario" onClick={onCancelar}>
          Cancelar
        </button>
      </div>
    </form>
  )
}

export default FormAutomovel
