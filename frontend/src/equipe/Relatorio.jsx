import { useEffect, useState } from 'react'
import { Navigate, useOutletContext } from 'react-router-dom'
import { relatorioDoMes, ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import Campo from '../ui/Campo'
import { formatarPreco } from '../utils/dinheiro'
import {
  formatarPercentual,
  larguraDaBarra,
  legendaDosAlugueis,
  opcoesDeAno,
  opcoesDeMes,
  rotuloDoMes,
  textoDosDias,
} from '../utils/relatorio'

// Relatório do mês (/equipe/relatorio, só o dono): faturamento, aluguéis devolvidos e a ocupação de cada carro.
// A barra de ocupação é um progressbar com o % escrito ao lado (nunca só a barra).
function Relatorio() {
  const { sessao } = useOutletContext()
  const ehDono = sessao.perfil === 'DONO'
  const [hoje] = useState(() => new Date())
  const [mes, setMes] = useState(hoje.getMonth() + 1)
  const [ano, setAno] = useState(hoje.getFullYear())
  const [carga, setCarga] = useState({ pronta: false, relatorio: null, erro: '' })

  useEffect(() => {
    if (!ehDono) return undefined
    let ativo = true
    relatorioDoMes(ano, mes)
      .then((relatorio) => ativo && setCarga({ pronta: true, relatorio, erro: '' }))
      .catch((e) => ativo && !ehSessaoVencida(e) && setCarga({ pronta: true, relatorio: null, erro: e.message }))
    return () => {
      ativo = false
    }
  }, [ehDono, ano, mes])

  if (!ehDono) return <Navigate to="/equipe/pedidos" replace />

  function escolher(alterar, valor) {
    setCarga({ pronta: false, relatorio: null, erro: '' })
    alterar(Number(valor))
  }

  const { relatorio } = carga
  const nomeDoMes = rotuloDoMes(ano, mes)

  return (
    <main className="ac-equipe-pagina">
      <header className="ac-equipe-cabecalho">
        <h1 className="ac-titulo">Relatório</h1>
        <p className="ac-suave ac-texto-sm">O que a locadora faturou e quanto cada carro ficou alugado no mês.</p>
      </header>

      <div className="ac-relatorio-mes">
        <Campo rotulo="Mês" como="select" value={mes} onChange={(e) => escolher(setMes, e.target.value)}>
          {opcoesDeMes().map((opcao) => (
            <option key={opcao.valor} value={opcao.valor}>
              {opcao.rotulo}
            </option>
          ))}
        </Campo>
        <Campo rotulo="Ano" como="select" value={ano} onChange={(e) => escolher(setAno, e.target.value)}>
          {opcoesDeAno(hoje).map((opcao) => (
            <option key={opcao} value={opcao}>
              {opcao}
            </option>
          ))}
        </Campo>
      </div>

      {carga.erro && (
        <Aviso tom="atencao" icone="alerta" titulo="Não deu para carregar o relatório." role="alert" className="ac-equipe-aviso">
          {carga.erro}
        </Aviso>
      )}

      <div aria-busy={!carga.pronta} aria-live="polite">
        {relatorio && (
          <>
            <section className="ac-relatorio-numeros" aria-label={'Resumo de ' + nomeDoMes}>
              <div className="ac-relatorio-numero">
                <span className="ac-relatorio-valor">{formatarPreco(relatorio.faturamento)}</span>
                <span className="ac-relatorio-legenda">Faturamento de {nomeDoMes}</span>
              </div>
              <div className="ac-relatorio-numero">
                <span className="ac-relatorio-valor">{relatorio.alugueis}</span>
                <span className="ac-relatorio-legenda">{legendaDosAlugueis(relatorio.alugueis)}</span>
              </div>
            </section>
            <p className="ac-suave ac-texto-sm ac-relatorio-nota">
              Faturamento: aluguéis devolvidos no mês, com desconto e extras. Ocupação: dias em que o carro esteve com
              o cliente (aprovado, retirado ou devolvido).
            </p>

            <h2 className="ac-form-secao">Ocupação dos carros</h2>
            {relatorio.ocupacao.length === 0 ? (
              <p className="ac-suave">Nenhum carro ativo na frota.</p>
            ) : (
              <ul className="ac-relatorio-lista">
                {relatorio.ocupacao.map((carro) => (
                  <li className="ac-relatorio-carro" key={carro.automovelId}>
                    <div className="ac-relatorio-carro-topo">
                      <b>
                        {carro.carro} <span className="ac-suave">· frota {carro.numeroFrota}</span>
                      </b>
                      <span className="ac-relatorio-percentual">{formatarPercentual(carro.percentual)}</span>
                    </div>
                    <div
                      className="ac-relatorio-barra"
                      role="progressbar"
                      aria-label={'Ocupação de ' + carro.carro + ', frota ' + carro.numeroFrota}
                      aria-valuemin={0}
                      aria-valuemax={100}
                      aria-valuenow={larguraDaBarra(carro.percentual)}
                      aria-valuetext={formatarPercentual(carro.percentual) + ', ' + textoDosDias(carro.diasAlugados, ano, mes)}
                    >
                      <span style={{ width: larguraDaBarra(carro.percentual) + '%' }} />
                    </div>
                    <span className="ac-suave ac-texto-sm">{textoDosDias(carro.diasAlugados, ano, mes)}</span>
                  </li>
                ))}
              </ul>
            )}
          </>
        )}
      </div>
    </main>
  )
}

export default Relatorio
