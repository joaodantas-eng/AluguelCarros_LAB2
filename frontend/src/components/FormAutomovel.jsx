import { useState } from 'react'
import BloqueiosDoCarro from '../equipe/BloqueiosDoCarro'
import Confirmar from '../equipe/Confirmar'
import FotosDoCarro from '../equipe/FotosDoCarro'
import ManutencaoDoCarro from '../equipe/ManutencaoDoCarro'
import MultasDoCarro from '../equipe/MultasDoCarro'
import { ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Campo, { CaixaMarcar } from '../ui/Campo'
import Icone from '../ui/Icone'
import useAvisoAoSair from '../ui/useAvisoAoSair'
import { formatarPreco } from '../utils/dinheiro'
import { temMudanca } from '../utils/edicao'
import { corpoDoCarro, MAXIMO_ITENS, mostrarAprovacaoPropria } from '../utils/frota'
import SeletorFipe from './SeletorFipe'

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
  caucao: '',
  itensIncluidos: [],
  arCondicionado: false,
  aprovacaoPropria: false,
}

// Código de ano que a tabela FIPE usa para carro zero km
const ANO_ZERO_KM_FIPE = 32000

function carroInicial(valoresIniciais) {
  return {
    ...CARRO_VAZIO,
    ...valoresIniciais,
    caucao: valoresIniciais?.caucao ?? '',
    itensIncluidos: valoresIniciais?.itensIncluidos ?? [],
  }
}

/**
 * Formulário de carro da frota.
 * A FIPE preenche marca, modelo, ano, combustível e código; tudo pode ser corrigido à mão.
 * O valor da diária só pode ser mudado pelo dono (para o atendente o campo fica travado).
 * Documentos: só dizemos quais a locadora pede. Nunca há envio de arquivo (LGPD).
 * As fotos e o bloqueio por datas ficam logo abaixo e só existem num carro já salvo.
 */
function FormAutomovel({ valoresIniciais, ehDono, modoAprovacao, textoBotao, onSalvar, onCancelar }) {
  const [carro, setCarro] = useState(() => carroInicial(valoresIniciais))
  const [inicial] = useState(carro) // para saber se há alterações não salvas ao voltar para a lista
  const [saindo, setSaindo] = useState(false) // confirmação "Sair sem salvar as alterações?" aberta
  const [valorFipe, setValorFipe] = useState(null)
  const [salvando, setSalvando] = useState(false)
  const [erro, setErro] = useState('')

  // Atendente só pode cadastrar carro novo quando a diária for informada pelo dono; na edição ela fica travada
  const diariaTravada = !ehDono && !!valoresIniciais?.id
  const mudou = temMudanca(inicial, carro)
  // Fechar a aba ou recarregar com mudança não salva pergunta antes; o "Voltar para a lista" pergunta aqui mesmo
  useAvisoAoSair(mudou && !salvando)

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

  function mudarItem(indice, texto) {
    alterarCampo(
      'itensIncluidos',
      carro.itensIncluidos.map((item, i) => (i === indice ? texto : item)),
    )
  }

  function removerItem(indice) {
    alterarCampo(
      'itensIncluidos',
      carro.itensIncluidos.filter((_, i) => i !== indice),
    )
  }

  async function handleSubmit(evento) {
    evento.preventDefault()
    setSalvando(true)
    setErro('')
    try {
      await onSalvar(corpoDoCarro(carro))
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErro(e.message)
    } finally {
      setSalvando(false)
    }
  }

  const nomeDoCarro = [carro.marca, carro.modelo].filter(Boolean).join(' ') || 'carro'

  return (
    <>
      <form onSubmit={handleSubmit} className="ac-form-carro">
        <section>
          <h3 className="ac-form-secao">Buscar na tabela FIPE</h3>
          <p className="ac-suave ac-texto-sm">Opcional: preenche marca, modelo e ano para você.</p>
          <SeletorFipe onSelecionar={aplicarFipe} />
          {valorFipe !== null && (
            <p className="ac-suave ac-texto-sm">Valor FIPE: {formatarPreco(valorFipe)} (só uma referência)</p>
          )}
        </section>

        <section>
          <h3 className="ac-form-secao">Dados do carro</h3>
          <div className="ac-form-grade">
            <Campo rotulo="Marca" value={carro.marca} onChange={(e) => alterarCampo('marca', e.target.value)} required />
            <Campo rotulo="Modelo" value={carro.modelo} onChange={(e) => alterarCampo('modelo', e.target.value)} required />
            <Campo
              rotulo="Ano"
              type="number"
              value={carro.ano}
              onChange={(e) => alterarCampo('ano', e.target.value)}
              min="1990"
              required
            />
            <Campo rotulo="Cor do carro" value={carro.cor} onChange={(e) => alterarCampo('cor', e.target.value)} required />
            <Campo
              rotulo="Placa"
              value={carro.placa}
              onChange={(e) => alterarCampo('placa', e.target.value)}
              maxLength={10}
              required
            />
            <Campo
              rotulo="Número da frota"
              type="number"
              value={carro.numeroFrota}
              onChange={(e) => alterarCampo('numeroFrota', e.target.value)}
              min="1"
              required
            />
            <Campo
              rotulo="Categoria"
              como="select"
              value={carro.categoria}
              onChange={(e) => alterarCampo('categoria', e.target.value)}
            >
              {Object.entries(CATEGORIAS).map(([valor, texto]) => (
                <option key={valor} value={valor}>
                  {texto}
                </option>
              ))}
            </Campo>
            <Campo rotulo="Câmbio" como="select" value={carro.cambio} onChange={(e) => alterarCampo('cambio', e.target.value)}>
              {Object.entries(CAMBIOS).map(([valor, texto]) => (
                <option key={valor} value={valor}>
                  {texto}
                </option>
              ))}
            </Campo>
            <Campo
              rotulo="Lugares"
              type="number"
              value={carro.lugares}
              onChange={(e) => alterarCampo('lugares', e.target.value)}
              min="1"
              max="9"
              required
            />
            <Campo
              rotulo="Malas"
              type="number"
              value={carro.malas}
              onChange={(e) => alterarCampo('malas', e.target.value)}
              min="0"
              max="10"
              required
            />
            <Campo
              rotulo="Combustível"
              value={carro.combustivel ?? ''}
              onChange={(e) => alterarCampo('combustivel', e.target.value)}
            />
            <Campo
              rotulo="Valor da diária (R$)"
              type="number"
              step="0.01"
              min="0.01"
              value={carro.valorDiaria}
              onChange={(e) => alterarCampo('valorDiaria', e.target.value)}
              disabled={diariaTravada}
              dica={diariaTravada ? 'Só o dono da locadora pode mudar a diária.' : undefined}
              required
            />
            <Campo
              rotulo="Caução (R$, opcional)"
              type="number"
              step="0.01"
              min="0"
              value={carro.caucao}
              onChange={(e) => alterarCampo('caucao', e.target.value)}
              dica="Valor que o cliente deixa de garantia. Não entra no total do aluguel."
            />
          </div>
          <CaixaMarcar checked={carro.arCondicionado} onChange={(e) => alterarCampo('arCondicionado', e.target.checked)}>
            Tem ar-condicionado
          </CaixaMarcar>
          {mostrarAprovacaoPropria(modoAprovacao) && (
            <div>
              <CaixaMarcar
                checked={carro.aprovacaoPropria}
                onChange={(e) => alterarCampo('aprovacaoPropria', e.target.checked)}
              >
                Precisa de aprovação própria
              </CaixaMarcar>
              <p className="ac-campo-dica ac-dica-marcar">Mesmo clientes aprovados passam por análise neste carro</p>
            </div>
          )}
        </section>

        <section>
          <h3 className="ac-form-secao">Itens incluídos</h3>
          <p className="ac-suave ac-texto-sm">O que vem com o aluguel, como tanque cheio ou cadeirinha. No máximo {MAXIMO_ITENS}.</p>
          {carro.itensIncluidos.length > 0 && (
            <ul className="ac-itens-form">
              {carro.itensIncluidos.map((item, indice) => (
                <li key={indice}>
                  <Campo
                    rotulo={'Item ' + (indice + 1)}
                    value={item}
                    maxLength={60}
                    onChange={(e) => mudarItem(indice, e.target.value)}
                  />
                  <Botao
                    variante="secundario"
                    className="ac-botao-compacto"
                    aria-label={'Remover item ' + (indice + 1)}
                    onClick={() => removerItem(indice)}
                  >
                    Remover
                  </Botao>
                </li>
              ))}
            </ul>
          )}
          <Botao
            variante="secundario"
            className="ac-botao-compacto"
            disabled={carro.itensIncluidos.length >= MAXIMO_ITENS}
            onClick={() => alterarCampo('itensIncluidos', [...carro.itensIncluidos, ''])}
          >
            <Icone nome="mais" tamanho={18} />
            Adicionar item
          </Botao>
        </section>

        <section>
          <h3 className="ac-form-secao">Documentos que a locadora vai pedir</h3>
          <p className="ac-suave ac-texto-sm">O cliente envia pelo WhatsApp antes da retirada; o site não guarda arquivos.</p>
          <div className="ac-form-marcas">
            {Object.entries(DOCUMENTOS).map(([valor, texto]) => (
              <CaixaMarcar
                key={valor}
                checked={carro.documentosExigidos.includes(valor)}
                onChange={() => alternarDocumento(valor)}
              >
                {texto}
              </CaixaMarcar>
            ))}
          </div>
          <Campo
            como="textarea"
            rotulo="Observação sobre os documentos (opcional)"
            value={carro.observacaoDocumentos || ''}
            onChange={(e) => alterarCampo('observacaoDocumentos', e.target.value)}
            maxLength={300}
            rows={2}
          />
        </section>

        {erro && (
          <Aviso tom="atencao" icone="alerta" titulo="Não deu para salvar o carro." role="alert">
            {erro}
          </Aviso>
        )}

        <div className="ac-equipe-acoes">
          <Botao type="submit" disabled={salvando}>
            {salvando ? 'Salvando…' : textoBotao}
          </Botao>
          <Botao variante="secundario" onClick={() => (mudou ? setSaindo(true) : onCancelar())}>
            Voltar para a lista
          </Botao>
        </div>
      </form>

      <FotosDoCarro
        key={valoresIniciais?.id || 'novo'}
        automovelId={valoresIniciais?.id}
        fotosIniciais={valoresIniciais?.fotos}
        categoria={carro.categoria}
        nome={nomeDoCarro}
      />

      <BloqueiosDoCarro key={'bloqueios-' + (valoresIniciais?.id || 'novo')} automovelId={valoresIniciais?.id} />

      <ManutencaoDoCarro key={'manutencao-' + (valoresIniciais?.id || 'novo')} automovelId={valoresIniciais?.id} />

      <MultasDoCarro key={'multas-' + (valoresIniciais?.id || 'novo')} automovelId={valoresIniciais?.id} />

      {saindo && (
        <Confirmar
          titulo="Sair sem salvar as alterações?"
          texto="O que você mudou neste carro e não salvou vai ser perdido."
          rotulo="Sair sem salvar"
          rotuloOcupado="Saindo…"
          aoConfirmar={onCancelar}
          aoFechar={() => setSaindo(false)}
        />
      )}
    </>
  )
}

export default FormAutomovel
