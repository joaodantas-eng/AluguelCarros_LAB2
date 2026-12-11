// Regras e textos da Agenda da frota, sem React, para testar.
// As datas da agenda andam como texto "AAAA-MM-DD" (LocalDate da API); as contas usam UTC para não sofrer com fuso.
import { rotuloDia } from './datas'

const DIA_EM_MS = 24 * 60 * 60 * 1000
const SEMANA = ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb']
const MESES = ['jan', 'fev', 'mar', 'abr', 'mai', 'jun', 'jul', 'ago', 'set', 'out', 'nov', 'dez']

const NOMES_DOS_MESES = [
  'janeiro',
  'fevereiro',
  'março',
  'abril',
  'maio',
  'junho',
  'julho',
  'agosto',
  'setembro',
  'outubro',
  'novembro',
  'dezembro',
]

const STATUS = {
  EM_ANALISE: 'Em análise',
  APROVADO: 'Aprovado',
  RETIRADO: 'Retirado',
  DEVOLVIDO: 'Devolvido',
}

function doisDigitos(n) {
  return String(n).padStart(2, '0')
}

// "2026-12-08" -> milissegundos UTC da meia-noite desse dia
function emMs(texto) {
  const [ano, mes, dia] = texto.split('-').map(Number)
  return Date.UTC(ano, mes - 1, dia)
}

function deMs(ms) {
  const data = new Date(ms)
  return data.getUTCFullYear() + '-' + doisDigitos(data.getUTCMonth() + 1) + '-' + doisDigitos(data.getUTCDate())
}

function diasEntre(de, ate) {
  return Math.round((emMs(ate) - emMs(de)) / DIA_EM_MS)
}

// "2026-12-12" -> "12/12"
function diaEMes(texto) {
  const [, mes, dia] = texto.split('-')
  return dia + '/' + mes
}

// O dia de hoje na hora local, como a API espera: "2026-12-08"
export function hojeComoTexto(agora) {
  return agora.getFullYear() + '-' + doisDigitos(agora.getMonth() + 1) + '-' + doisDigitos(agora.getDate())
}

export function somarDias(texto, dias) {
  return deMs(emMs(texto) + dias * DIA_EM_MS)
}

// "8 dez a 21 dez"
export function rotuloDoPeriodo(inicio, dias) {
  return rotuloDia(inicio) + ' a ' + rotuloDia(somarDias(inicio, dias - 1))
}

// "10 a 23 de dezembro"; atravessando o mês, "25 de dezembro a 7 de janeiro". O ano não aparece.
export function periodoComoTexto(inicio, dias) {
  const fim = somarDias(inicio, dias - 1)
  const [, mesInicio, diaInicio] = inicio.split('-').map(Number)
  const [, mesFim, diaFim] = fim.split('-').map(Number)
  if (inicio === fim) return diaInicio + ' de ' + NOMES_DOS_MESES[mesInicio - 1]
  if (mesInicio === mesFim) return diaInicio + ' a ' + diaFim + ' de ' + NOMES_DOS_MESES[mesFim - 1]
  return diaInicio + ' de ' + NOMES_DOS_MESES[mesInicio - 1] + ' a ' + diaFim + ' de ' + NOMES_DOS_MESES[mesFim - 1]
}

// Uma coluna por dia: { data, semana: 'Ter', dia: 8, mes: 'dez', hoje, fimDeSemana }
export function colunasDosDias(inicio, dias, hoje) {
  return Array.from({ length: dias }, (_, i) => {
    const data = somarDias(inicio, i)
    const d = new Date(emMs(data))
    const diaDaSemana = d.getUTCDay()
    return {
      data,
      semana: SEMANA[diaDaSemana],
      dia: d.getUTCDate(),
      mes: MESES[d.getUTCMonth()],
      hoje: data === hoje,
      fimDeSemana: diaDaSemana === 0 || diaDaSemana === 6,
    }
  })
}

// Lugar da faixa na grade: coluna de início (a 1ª é o primeiro dia), coluna de fim exclusiva (para grid-column)
// e quantos dias ocupa. Corta nas bordas; fora do período, null.
export function posicaoDaFaixa(faixa, inicio, dias) {
  const de = Math.max(0, diasEntre(inicio, faixa.inicio))
  const ate = Math.min(dias - 1, diasEntre(inicio, faixa.fim))
  if (ate < de) return null
  return { coluna: de + 1, ate: ate + 2, dias: ate - de + 1 }
}

// Faixas do mesmo carro que dividem um dia (devolve de manhã, retira à tarde) não podem se sobrepor na grade:
// cada uma vai para a primeira linha livre. Devolve { linhas, itens: [{ faixa, linha }] } (linha começa em 1).
export function distribuirEmLinhas(faixas) {
  const fimDaLinha = []
  const ordenadas = [...faixas].sort((a, b) => a.inicio.localeCompare(b.inicio) || a.fim.localeCompare(b.fim))
  const itens = ordenadas.map((faixa) => {
    let linha = fimDaLinha.findIndex((fim) => fim < faixa.inicio)
    if (linha === -1) {
      linha = fimDaLinha.length
      fimDaLinha.push(faixa.fim)
    } else {
      fimDaLinha[linha] = faixa.fim
    }
    return { faixa, linha: linha + 1 }
  })
  return { linhas: Math.max(1, fimDaLinha.length), itens }
}

function nomeDoCliente(faixa) {
  return faixa.cliente || 'Conta excluída'
}

// Lista do celular: "12/12 a 15/12 · Maria Souza · Aprovado" (e " · Atrasado" na devolução atrasada)
export function textoDaFaixa(faixa) {
  const datas = faixa.inicio === faixa.fim ? diaEMes(faixa.inicio) : diaEMes(faixa.inicio) + ' a ' + diaEMes(faixa.fim)
  if (faixa.tipo === 'BLOQUEIO') return datas + ' · Bloqueado · ' + faixa.motivo
  const partes = [datas, nomeDoCliente(faixa), STATUS[faixa.status] || faixa.status]
  if (faixa.atrasado) partes.push('Atrasado')
  return partes.join(' · ')
}

// Texto dentro da faixa na grade: { titulo, detalhe }
export function rotuloDaFaixa(faixa) {
  if (faixa.tipo === 'BLOQUEIO') return { titulo: 'Bloqueado', detalhe: faixa.motivo }
  return { titulo: nomeDoCliente(faixa), detalhe: (STATUS[faixa.status] || faixa.status).toLowerCase() }
}

// Tocar numa faixa de pedido abre os pedidos com a busca pelo número
export function linkDoPedido(pedidoId) {
  return '/equipe/pedidos?busca=' + pedidoId
}

// Até 2 colunas a faixa é estreita demais para a palavra (cerca de 40px por dia a 900px): vira a marca curta "!".
// O atrasado sempre termina hoje, então na agenda que abre em hoje ele ocupa 1 coluna só.
const COLUNAS_DA_ETIQUETA_INTEIRA = 3

// Etiqueta de atraso da faixa na grade: null sem atraso; senão { compacta, texto visível, rotulo para leitor de tela }
export function etiquetaDeAtraso(faixa, colunas) {
  if (!faixa.atrasado) return null
  const compacta = colunas < COLUNAS_DA_ETIQUETA_INTEIRA
  return { compacta, texto: compacta ? '!' : 'Atrasado', rotulo: 'Atrasado' }
}
