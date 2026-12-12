import { useEffect, useState } from 'react'
import { baixarContratoEquipe, buscarContratos, ehSessaoVencida } from '../services/api'
import Paginacao from './Paginacao'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import { Busca } from '../ui/Campo'
import useCarga from '../ui/useCarga'
import { baixarArquivo } from '../utils/contrato'
import { rotuloData } from '../utils/datas'

// Busca dos contratos assinados da locadora, inclusive de quem já excluiu a conta
function Contratos() {
  const [texto, setTexto] = useState('')
  const [busca, setBusca] = useState('') // o que vai para o servidor, depois de uma pausa na digitação
  const [numeroPagina, setNumeroPagina] = useState(0)
  const [aviso, setAviso] = useState(null)
  const [baixando, setBaixando] = useState(null)

  useEffect(() => {
    const espera = setTimeout(() => {
      setBusca(texto.trim())
      setNumeroPagina(0)
    }, 350)
    return () => clearTimeout(espera)
  }, [texto])

  const { dados, carregando } = useCarga(() => buscarContratos(busca, numeroPagina), [busca, numeroPagina], {
    aoCarregar: () => setAviso(null),
    aoFalhar: (e) => setAviso({ titulo: 'Não deu para buscar os contratos.', texto: e.message }),
  })

  async function baixar(contrato) {
    setAviso(null)
    setBaixando(contrato.pedidoId)
    try {
      baixarArquivo(await baixarContratoEquipe(contrato.pedidoId, 'final'), 'contrato-pedido-' + contrato.pedidoId + '-final.pdf')
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setAviso({ titulo: 'Não deu para baixar o contrato.', texto: e.message })
    } finally {
      setBaixando(null)
    }
  }

  const contratos = dados ? dados.content : []
  const pagina = dados ? dados.page : null

  return (
    <main className="ac-equipe-pagina">
      <header className="ac-equipe-cabecalho">
        <h1 className="ac-titulo">Contratos</h1>
        <p className="ac-suave ac-texto-sm">Os contratos assinados da locadora, guardados por 5 anos, mesmo se o cliente excluir a conta.</p>
      </header>

      <Busca
        rotulo="Buscar contrato"
        placeholder="Nº do pedido, nome, CPF ou placa"
        value={texto}
        onChange={(e) => setTexto(e.target.value)}
      />

      {aviso && (
        <Aviso tom="atencao" icone="alerta" titulo={aviso.titulo} role="alert" className="ac-equipe-aviso">
          {aviso.texto}
        </Aviso>
      )}

      {!carregando && !aviso && contratos.length === 0 && <div className="ac-vazio">Nenhum contrato encontrado.</div>}

      <ul className="ac-equipe-grade" aria-busy={carregando}>
        {contratos.map((contrato) => {
          // Assinado no balcão é em papel: não tem PDF para baixar
          const temPdf = contrato.situacao === 'COMPLETO'
          return (
            <li className="ac-aluguel" key={contrato.pedidoId}>
              <p className="ac-aluguel-numero">
                Pedido nº {contrato.pedidoId}
                {contrato.codigo && ' · ' + contrato.codigo}
              </p>
              <h2 className="ac-aluguel-nome">
                {contrato.clienteNome}
                {contrato.contaExcluida && ' (conta excluída)'}
              </h2>
              <p className="ac-suave ac-texto-sm">
                {contrato.carro} · placa {contrato.placa}
              </p>
              <p className="ac-suave ac-texto-sm">Retirada {rotuloData(contrato.retirada)}</p>
              {temPdf ? (
                <div className="ac-equipe-acoes ac-equipe-acoes-cartao">
                  <Botao
                    variante="secundario"
                    className="ac-botao-compacto"
                    disabled={baixando === contrato.pedidoId}
                    onClick={() => baixar(contrato)}
                  >
                    {baixando === contrato.pedidoId ? 'Baixando…' : 'Baixar contrato'}
                  </Botao>
                </div>
              ) : (
                <p className="ac-campo-dica">Assinado no balcão, em papel: não há PDF para baixar.</p>
              )}
            </li>
          )
        })}
      </ul>

      <Paginacao pagina={pagina} aoMudar={setNumeroPagina} />
    </main>
  )
}

export default Contratos
