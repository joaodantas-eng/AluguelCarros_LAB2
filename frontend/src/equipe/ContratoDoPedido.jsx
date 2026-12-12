import { useState } from 'react'
import { baixarContratoEquipe, enviarContratoLocadora, marcarContratoBalcao, ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Icone from '../ui/Icone'
import { avisoConferenciaEquipe, baixarArquivo, conferirArquivoContrato, mostrarContratoNoPedido, rotuloContratoEquipe, URL_VALIDADOR } from '../utils/contrato'
import Confirmar from './Confirmar'

// Contrato dentro do cartão do pedido da equipe: situação, baixar, assinar pela locadora e marcar o balcão.
// aoConcluir(titulo) avisa o cartão pai, que mostra o aviso e busca a lista de novo.
function ContratoDoPedido({ pedido, aoConcluir }) {
  const [ocupado, setOcupado] = useState(false)
  const [erro, setErro] = useState('')
  const [confirmandoBalcao, setConfirmandoBalcao] = useState(false)

  if (!mostrarContratoNoPedido(pedido)) return null

  const situacao = pedido.situacaoContrato
  const etiqueta = rotuloContratoEquipe(situacao)
  const aprovado = pedido.status === 'APROVADO' // enviar e marcar balcão só valem antes da retirada
  const avisoConferencia = avisoConferenciaEquipe(pedido)

  async function baixar(versao) {
    setErro('')
    setOcupado(true)
    try {
      baixarArquivo(await baixarContratoEquipe(pedido.id, versao), 'contrato-pedido-' + pedido.id + '-' + versao + '.pdf')
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErro(e.message)
    } finally {
      setOcupado(false)
    }
  }

  async function enviar(evento) {
    const arquivo = evento.target.files[0]
    evento.target.value = ''
    if (!arquivo) return
    const problema = conferirArquivoContrato(arquivo)
    if (problema) {
      setErro(problema)
      return
    }
    setErro('')
    setOcupado(true)
    try {
      await enviarContratoLocadora(pedido.id, arquivo)
      aoConcluir('Contrato do pedido nº ' + pedido.id + ' assinado pelas duas partes.')
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErro(e.message)
    } finally {
      setOcupado(false)
    }
  }

  async function marcarBalcao() {
    setErro('')
    setOcupado(true)
    try {
      await marcarContratoBalcao(pedido.id)
      setConfirmandoBalcao(false)
      aoConcluir('Contrato do pedido nº ' + pedido.id + ' marcado como assinado no balcão.')
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setConfirmandoBalcao(false)
      setErro(e.message)
    } finally {
      setOcupado(false)
    }
  }

  return (
    <div className="ac-aluguel-contrato">
      <p>
        <Icone nome={etiqueta.tom === 'ok' ? 'check' : etiqueta.tom === 'atencao' ? 'alerta' : 'relogio'} tamanho={16} />
        {etiqueta.texto}
      </p>

      {avisoConferencia && (
        <Aviso tom="atencao" icone="alerta">
          {avisoConferencia}
        </Aviso>
      )}

      <div className="ac-equipe-acoes">
        {situacao === 'ASSINADO_CLIENTE' && (
          <Botao variante="secundario" className="ac-botao-compacto" disabled={ocupado} onClick={() => baixar('cliente')}>
            Baixar o assinado pelo cliente
          </Botao>
        )}
        {situacao === 'ASSINADO_CLIENTE' && aprovado && (
          <label className={'ac-botao ac-botao-primario ac-envio-arquivo ac-botao-compacto' + (ocupado ? ' ac-envio-desligado' : '')}>
            {ocupado ? 'Enviando…' : 'Enviar contrato com nossa assinatura'}
            <input
              type="file"
              className="ac-so-leitor"
              accept="application/pdf,.pdf"
              disabled={ocupado}
              onChange={enviar}
            />
          </label>
        )}
        {(situacao === 'AGUARDANDO_CLIENTE' || situacao === 'ASSINADO_CLIENTE') && aprovado && (
          <Botao variante="secundario" className="ac-botao-compacto" disabled={ocupado} onClick={() => setConfirmandoBalcao(true)}>
            Marcar como assinado no balcão
          </Botao>
        )}
        {situacao === 'COMPLETO' && (
          <Botao variante="secundario" className="ac-botao-compacto" disabled={ocupado} onClick={() => baixar('final')}>
            Baixar contrato
          </Botao>
        )}
      </div>

      {situacao === 'ASSINADO_CLIENTE' && aprovado && (
        <p className="ac-campo-dica">Baixe o PDF do cliente, assine e envie de volta em PDF (até 10 MB).</p>
      )}

      {situacao === 'COMPLETO' && (
        <div className="ac-contrato-prova">
          {pedido.codigoContrato && <p>Código {pedido.codigoContrato}</p>}
          {pedido.hashContrato && <code className="ac-contrato-hash">{pedido.hashContrato}</code>}
          <a className="ac-link" href={URL_VALIDADOR} target="_blank" rel="noopener noreferrer">
            Conferir no validador do governo
          </a>
        </div>
      )}

      {erro && (
        <Aviso tom="atencao" icone="alerta" titulo="Não deu para concluir o contrato." role="alert" className="ac-equipe-erro">
          {erro}
        </Aviso>
      )}

      {confirmandoBalcao && (
        <Confirmar
          titulo="Marcar como assinado no balcão?"
          texto="Use só quando o cliente assinou o contrato em papel aqui na locadora."
          rotulo="Sim, marcar"
          rotuloOcupado="Marcando…"
          perigo={false}
          ocupado={ocupado}
          aoConfirmar={marcarBalcao}
          aoFechar={() => setConfirmandoBalcao(false)}
        />
      )}
    </div>
  )
}

export default ContratoDoPedido
