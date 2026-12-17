import { useState } from 'react'
import { Link } from 'react-router-dom'
import { agendaDaFrota } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Icone from '../ui/Icone'
import useCarga from '../ui/useCarga'
import useHoje from '../ui/useHoje'
import {
  colunasDosDias,
  distribuirEmLinhas,
  etiquetaDeAtraso,
  linkDoPedido,
  posicaoDaFaixa,
  rotuloDaFaixa,
  periodoComoTexto,
  rotuloDoPeriodo,
  somarDias,
  textoDaFaixa,
} from '../utils/agenda'
import { diaLocal } from '../utils/datas'
import { rotuloDaFrota } from '../utils/frota'

const DIAS = 14

// Classe da faixa: pedido na cor da marca (esperando resposta tracejado, devolvido mais claro), bloqueio cinza.
// O atrasado ganha também borda e texto na cor de erro (o atraso nunca fica só na etiqueta).
function classeDaFaixa(faixa, compacta = false) {
  const classes = ['ac-agenda-faixa']
  if (faixa.tipo === 'BLOQUEIO') classes.push('ac-agenda-faixa-bloqueio')
  else classes.push('ac-agenda-faixa-' + faixa.status.toLowerCase().replace('_', '-'))
  if (faixa.atrasado) classes.push('ac-agenda-faixa-atrasada')
  if (compacta) classes.push('ac-agenda-faixa-estreita')
  return classes.join(' ')
}

// Uma faixa na grade (900px ou mais). A de pedido é um link para o pedido; a de bloqueio, só texto.
function FaixaNaGrade({ faixa, posicao, linha }) {
  const { titulo, detalhe } = rotuloDaFaixa(faixa)
  const atraso = etiquetaDeAtraso(faixa, posicao.dias)
  const estilo = { gridColumn: posicao.coluna + ' / ' + posicao.ate, gridRow: linha }
  // A etiqueta fica no fluxo (antes do nome), nunca por cima do texto; a marca curta "!" leva "Atrasado" no title
  const conteudo = (
    <>
      {atraso && (
        <span
          className={'ac-agenda-etiqueta-atraso' + (atraso.compacta ? ' ac-agenda-etiqueta-curta' : '')}
          title={atraso.rotulo}
          aria-hidden="true"
        >
          {atraso.texto}
        </span>
      )}
      <b className="ac-agenda-faixa-titulo">{titulo}</b>
      <span className="ac-agenda-faixa-detalhe">{detalhe}</span>
    </>
  )
  if (faixa.tipo === 'PEDIDO') {
    return (
      <Link
        className={classeDaFaixa(faixa, atraso && atraso.compacta)}
        style={estilo}
        to={linkDoPedido(faixa.pedidoId)}
        aria-label={'Pedido nº ' + faixa.pedidoId + ': ' + textoDaFaixa(faixa)}
        title={textoDaFaixa(faixa)}
      >
        {conteudo}
      </Link>
    )
  }
  return (
    <div className={classeDaFaixa(faixa)} style={estilo} title={textoDaFaixa(faixa)}>
      <span className="ac-so-leitor">{textoDaFaixa(faixa)}</span>
      <span aria-hidden="true" className="ac-agenda-faixa-conteudo">
        {conteudo}
      </span>
    </div>
  )
}

function NomeDoCarro({ carro }) {
  return (
    <>
      <b>{carro.carro}</b>
      {/* A agenda não traz a categoria: o número vai em texto, no mesmo formato da etiqueta ("Nº 01") */}
      <span className="ac-suave ac-texto-sm">
        {rotuloDaFrota(carro.numeroFrota)} · {carro.placa}
      </span>
    </>
  )
}

// A grade: uma linha por carro e uma coluna por dia
function Grade({ agenda, colunas }) {
  return (
    <div className="ac-agenda-grade" style={{ '--agenda-dias': agenda.dias }}>
      <div className="ac-agenda-cabeca" aria-hidden="true">
        <span className="ac-agenda-canto">Carro</span>
        <div className="ac-agenda-dias">
          {colunas.map((coluna) => (
            <span
              key={coluna.data}
              className={
                'ac-agenda-dia' +
                (coluna.hoje ? ' ac-agenda-dia-hoje' : '') +
                (coluna.fimDeSemana ? ' ac-agenda-dia-fds' : '')
              }
            >
              <span className="ac-agenda-dia-semana">{coluna.semana}</span>
              <b>{coluna.dia}</b>
            </span>
          ))}
        </div>
      </div>
      <ul className="ac-agenda-carros">
        {agenda.carros.map((carro) => {
          const { linhas, itens } = distribuirEmLinhas(carro.faixas)
          return (
            <li key={carro.automovelId} className="ac-agenda-linha">
              <div className="ac-agenda-carro">
                <NomeDoCarro carro={carro} />
              </div>
              <div className="ac-agenda-trilho" style={{ '--agenda-linhas': linhas }}>
                {colunas.map((coluna, i) => (
                  <span
                    key={coluna.data}
                    aria-hidden="true"
                    style={{ gridColumn: i + 1 }}
                    className={
                      'ac-agenda-celula' +
                      (coluna.hoje ? ' ac-agenda-dia-hoje' : '') +
                      (coluna.fimDeSemana ? ' ac-agenda-dia-fds' : '')
                    }
                  />
                ))}
                {carro.faixas.length === 0 && <span className="ac-so-leitor">Livre nos {agenda.dias} dias</span>}
                {itens.map(({ faixa, linha }) => {
                  const posicao = posicaoDaFaixa(faixa, agenda.inicio, agenda.dias)
                  if (!posicao) return null
                  return (
                    <FaixaNaGrade
                      key={faixa.tipo + (faixa.pedidoId || '') + faixa.inicio + linha}
                      faixa={faixa}
                      posicao={posicao}
                      linha={linha}
                    />
                  )
                })}
              </div>
            </li>
          )
        })}
      </ul>
    </div>
  )
}

// A lista do celular: as faixas de cada carro em texto
function Lista({ agenda }) {
  return (
    <ul className="ac-agenda-lista">
      {agenda.carros.map((carro) => (
        <li key={carro.automovelId} className="ac-agenda-lista-carro">
          <div className="ac-agenda-lista-nome">
            <NomeDoCarro carro={carro} />
          </div>
          {carro.faixas.length === 0 ? (
            <p className="ac-suave ac-texto-sm">Livre nos {agenda.dias} dias</p>
          ) : (
            <ul className="ac-agenda-lista-faixas">
              {carro.faixas.map((faixa) => (
                <li key={faixa.tipo + (faixa.pedidoId || '') + faixa.inicio} className={classeDaFaixa(faixa)}>
                  {faixa.tipo === 'PEDIDO' ? (
                    <Link to={linkDoPedido(faixa.pedidoId)}>{textoDaFaixa(faixa)}</Link>
                  ) : (
                    <span>{textoDaFaixa(faixa)}</span>
                  )}
                </li>
              ))}
            </ul>
          )}
        </li>
      ))}
    </ul>
  )
}

// Agenda da frota (/equipe/agenda, dono e atendente): 14 dias a partir de hoje, com os pedidos e os bloqueios
// de cada carro ativo. Grade a partir de 900px; lista no celular.
function Agenda() {
  const hoje = diaLocal(useHoje())
  const [inicio, setInicio] = useState(hoje)
  // Na virada do dia, o início acompanha só se ainda era o "hoje" antigo; se a pessoa navegou, fica onde está
  const [hojeVisto, setHojeVisto] = useState(hoje)
  if (hojeVisto !== hoje) {
    setHojeVisto(hoje)
    if (inicio === hojeVisto) setInicio(hoje)
  }
  const carga = useCarga(() => agendaDaFrota(inicio, DIAS), [inicio])

  // Se a pessoa já navegou para outro período, a resposta guardada é de um período antigo: a tela fica em
  // "carregando" (sem a grade velha) até chegar a resposta do período atual
  const { carregando, erro } = carga
  const agenda = carregando ? null : carga.dados
  const colunas = agenda ? colunasDosDias(agenda.inicio, agenda.dias, hoje) : []

  return (
    <main className="ac-equipe-pagina">
      <header className="ac-equipe-cabecalho">
        <h1 className="ac-titulo">Agenda</h1>
        <p className="ac-suave ac-texto-sm">Os pedidos e os bloqueios de cada carro, de {periodoComoTexto(inicio, DIAS)}.</p>
      </header>

      <nav className="ac-agenda-navegacao" aria-label="Período da agenda">
        {/* No celular os três cabem numa linha: "Anterior" e "Próxima", com a seta; o nome completo fica no aria-label */}
        <Botao variante="secundario" aria-label="Semana anterior" onClick={() => setInicio((atual) => somarDias(atual, -7))}>
          <Icone nome="voltar" tamanho={18} />
          <span className="ac-agenda-curto">Anterior</span>
          <span className="ac-agenda-longo">Semana anterior</span>
        </Botao>
        <Botao variante="secundario" onClick={() => setInicio(hoje)} disabled={inicio === hoje}>
          Hoje
        </Botao>
        <Botao variante="secundario" aria-label="Próxima semana" onClick={() => setInicio((atual) => somarDias(atual, 7))}>
          <span className="ac-agenda-curto">Próxima</span>
          <span className="ac-agenda-longo">Próxima semana</span>
          <Icone nome="avancar" tamanho={18} />
        </Botao>
        <p className="ac-agenda-periodo" aria-live="polite">
          {rotuloDoPeriodo(inicio, DIAS)}
        </p>
      </nav>

      <ul className="ac-agenda-legenda ac-texto-sm" aria-label="Legenda">
        <li>
          <span className="ac-agenda-amostra ac-agenda-faixa-aprovado" aria-hidden="true" /> Aprovado ou retirado
        </li>
        <li>
          <span className="ac-agenda-amostra ac-agenda-faixa-em-analise" aria-hidden="true" /> Esperando resposta
        </li>
        <li>
          <span className="ac-agenda-amostra ac-agenda-faixa-devolvido" aria-hidden="true" /> Devolvido
        </li>
        <li>
          <span className="ac-agenda-amostra ac-agenda-faixa-atrasada" aria-hidden="true" /> Atrasado
        </li>
        <li>
          <span className="ac-agenda-amostra ac-agenda-faixa-bloqueio" aria-hidden="true" /> Bloqueado
        </li>
      </ul>

      {erro && (
        <Aviso tom="atencao" icone="alerta" titulo="Não deu para carregar a agenda." role="alert" className="ac-equipe-aviso">
          {erro}
        </Aviso>
      )}

      <div aria-busy={carregando}>
        {agenda &&
          (agenda.carros.length === 0 ? (
            <div className="ac-vazio">Nenhum carro ativo na frota.</div>
          ) : (
            <>
              <Grade agenda={agenda} colunas={colunas} />
              <Lista agenda={agenda} />
            </>
          ))}
      </div>
    </main>
  )
}

export default Agenda
