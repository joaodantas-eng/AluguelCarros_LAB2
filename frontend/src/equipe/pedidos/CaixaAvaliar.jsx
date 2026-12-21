import { useId, useState } from 'react'
import Botao from '../../ui/Botao'
import Campo, { CaixaMarcar } from '../../ui/Campo'
import Icone from '../../ui/Icone'
import { documentosDaAprovacao, podeAprovar } from '../../utils/aprovacao'
import { corpoDaAvaliacao, mostrarAprovarCliente } from '../../utils/equipe'
import { linkWhatsApp, mensagemPedirDocumentos } from '../../utils/whatsapp'
import useFocoAoAbrir from './useFocoAoAbrir'

// Caixa aberta no cartão para avaliar o pedido: os documentos que o carro pede (uma caixa de marcar por documento
// recebido pelo WhatsApp), recado, "aprovar também o cliente" e as decisões. "Aprovar" só libera com todos os
// documentos marcados; reprovar não exige marcar. O site não guarda os documentos (LGPD): as marcas são só desta caixa.
// locadora: as configurações, para o nome na mensagem pronta (pode ser null).
function CaixaAvaliar({ pedido, locadora, modoAprovacao, configuracoesFalharam, aoTentarDeNovo, ocupado, aoDecidir, aoVoltar }) {
  const [parecer, setParecer] = useState('')
  const [erro, setErro] = useState('')
  const caixaVisivel = mostrarAprovarCliente(modoAprovacao, pedido.situacaoCliente)
  const [aprovarCliente, setAprovarCliente] = useState(true)
  const caixa = useFocoAoAbrir()
  const documentos = documentosDaAprovacao(pedido.documentosExigidos)
  const [marcados, setMarcados] = useState([])
  const liberado = podeAprovar(pedido.documentosExigidos, marcados)
  const idFalta = useId()

  function marcar(codigo, marcado) {
    setMarcados((atuais) => (marcado ? [...atuais, codigo] : atuais.filter((c) => c !== codigo)))
  }

  function decidir(aprovado) {
    if (aprovado && !liberado) return
    if (!aprovado && !parecer.trim()) {
      setErro('Escreva o motivo para reprovar o pedido.')
      return
    }
    setErro('')
    aoDecidir(corpoDaAvaliacao(aprovado, parecer, caixaVisivel, aprovarCliente, marcados))
  }

  return (
    <div className="ac-equipe-caixa" ref={caixa}>
      {documentos.length > 0 && (
        <fieldset className="ac-documentos-aprovar">
          <legend className="ac-documentos-titulo">Documentos que o carro pede</legend>
          <p className="ac-campo-dica">Marque o que já chegou pelo WhatsApp. O site não guarda os documentos.</p>
          {documentos.map((documento) => (
            <CaixaMarcar
              key={documento.codigo}
              checked={marcados.includes(documento.codigo)}
              onChange={(e) => marcar(documento.codigo, e.target.checked)}
            >
              {documento.rotulo}
            </CaixaMarcar>
          ))}
          {pedido.clienteCelular && (
            <Botao
              como="a"
              variante="secundario"
              className="ac-botao-compacto ac-documentos-pedir"
              href={linkWhatsApp(pedido.clienteCelular, mensagemPedirDocumentos(pedido, locadora))}
              target="_blank"
              rel="noopener noreferrer"
            >
              <Icone nome="whatsapp" tamanho={18} />
              Pedir documentos pelo WhatsApp
            </Botao>
          )}
        </fieldset>
      )}
      <Campo
        como="textarea"
        rotulo="Recado para o cliente"
        dica="Obrigatório para reprovar. O cliente vê este texto em Meus aluguéis."
        erro={erro}
        rows={3}
        maxLength={500}
        value={parecer}
        onChange={(e) => setParecer(e.target.value)}
      />
      {caixaVisivel && (
        <CaixaMarcar checked={aprovarCliente} onChange={(e) => setAprovarCliente(e.target.checked)}>
          Aprovar também o cliente para os próximos pedidos
        </CaixaMarcar>
      )}
      {configuracoesFalharam && (
        <p className="ac-campo-dica" role="alert">
          Não foi possível carregar as configurações. Só o pedido será aprovado.{' '}
          <Botao variante="secundario" className="ac-botao-compacto" onClick={aoTentarDeNovo}>
            Tentar de novo
          </Botao>
        </p>
      )}
      {!liberado && (
        <p className="ac-campo-dica" id={idFalta}>
          Marque os documentos recebidos para aprovar.
        </p>
      )}
      <div className="ac-equipe-acoes">
        <Botao
          className="ac-botao-compacto"
          disabled={ocupado || !liberado}
          aria-describedby={liberado ? undefined : idFalta}
          onClick={() => decidir(true)}
        >
          Aprovar
        </Botao>
        <Botao variante="perigo" className="ac-botao-compacto" disabled={ocupado} onClick={() => decidir(false)}>
          Reprovar
        </Botao>
        <Botao variante="secundario" className="ac-botao-compacto" disabled={ocupado} onClick={aoVoltar}>
          Voltar
        </Botao>
      </div>
    </div>
  )
}

export default CaixaAvaliar
