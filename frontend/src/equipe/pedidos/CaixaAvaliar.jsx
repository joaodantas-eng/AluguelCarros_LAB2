import { useState } from 'react'
import Botao from '../../ui/Botao'
import Campo, { CaixaMarcar } from '../../ui/Campo'
import { corpoDaAvaliacao, mostrarAprovarCliente } from '../../utils/equipe'
import useFocoAoAbrir from './useFocoAoAbrir'

// Caixa aberta no cartão para avaliar o pedido: recado, "aprovar também o cliente" e as decisões
function CaixaAvaliar({ pedido, modoAprovacao, configuracoesFalharam, aoTentarDeNovo, ocupado, aoDecidir, aoVoltar }) {
  const [parecer, setParecer] = useState('')
  const [erro, setErro] = useState('')
  const caixaVisivel = mostrarAprovarCliente(modoAprovacao, pedido.situacaoCliente)
  const [aprovarCliente, setAprovarCliente] = useState(true)
  const caixa = useFocoAoAbrir()

  function decidir(aprovado) {
    if (!aprovado && !parecer.trim()) {
      setErro('Escreva o motivo para reprovar o pedido.')
      return
    }
    setErro('')
    aoDecidir(corpoDaAvaliacao(aprovado, parecer, caixaVisivel, aprovarCliente))
  }

  return (
    <div className="ac-equipe-caixa" ref={caixa}>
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
      <div className="ac-equipe-acoes">
        <Botao className="ac-botao-compacto" disabled={ocupado} onClick={() => decidir(true)}>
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
