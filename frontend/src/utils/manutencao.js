import { formatarData, lerReais } from './formatar'

// Mesmos números do back-end (regras.VencimentoManutencao)
export const DIAS_DE_AVISO = 15
export const KM_DE_AVISO = 500

export const TIPOS_MANUTENCAO = [
  ['TROCA_OLEO', 'Troca de óleo'],
  ['REVISAO', 'Revisão'],
  ['LICENCIAMENTO', 'Licenciamento'],
  ['SEGURO', 'Seguro'],
  ['OUTRO', 'Outro'],
]

export const SITUACOES_MULTA = [
  ['PENDENTE', 'Pendente'],
  ['COBRADA_DO_CLIENTE', 'Cobrada do cliente'],
  ['PAGA_PELA_LOCADORA', 'Paga pela locadora'],
]

const NOME_DO_TIPO = Object.fromEntries(TIPOS_MANUTENCAO)

// Date -> "2026-12-10" (dia do computador, não UTC)
export function diaLocal(data) {
  const mes = String(data.getMonth() + 1).padStart(2, '0')
  const dia = String(data.getDate()).padStart(2, '0')
  return data.getFullYear() + '-' + mes + '-' + dia
}

// "2026-12-20" + 15 -> "2027-01-04" (conta em UTC para o horário de verão não atrapalhar)
function somarDias(dia, dias) {
  const data = new Date(dia + 'T00:00:00Z')
  data.setUTCDate(data.getUTCDate() + dias)
  return data.toISOString().slice(0, 10)
}

function formatarKm(km) {
  return Number(km).toLocaleString('pt-BR')
}

// "Troca de óleo" ou "Outro · Pneus"
export function nomeDoLembrete(lembrete) {
  const nome = NOME_DO_TIPO[lembrete.tipo] || lembrete.tipo
  return lembrete.descricao ? nome + ' · ' + lembrete.descricao : nome
}

// Aberto e com a data limite a 15 dias ou menos de hoje (ou já passada), ou o km atual a 500 km ou menos do
// km limite (ou já passado). hoje: "2026-12-10"; kmAtual nulo é desconhecido (não vence pelo km).
export function estaVencendo(lembrete, hoje, kmAtual) {
  if (lembrete.concluidoEm) return false
  const pelaData = Boolean(lembrete.dataLimite) && lembrete.dataLimite <= somarDias(hoje, DIAS_DE_AVISO)
  const peloKm = lembrete.kmLimite != null && kmAtual != null && kmAtual >= lembrete.kmLimite - KM_DE_AVISO
  return pelaData || peloKm
}

// ["Vence em 12/01/2027", "Faltam 320 km"]; o concluído mostra só quando foi concluído
export function textosDoVencimento(lembrete, hoje, kmAtual) {
  if (lembrete.concluidoEm) return ['Concluído em ' + formatarData(lembrete.concluidoEm)]
  const textos = []
  if (lembrete.dataLimite) {
    textos.push((lembrete.dataLimite < hoje ? 'Venceu em ' : 'Vence em ') + formatarData(lembrete.dataLimite))
  }
  if (lembrete.kmLimite != null) {
    if (kmAtual == null) {
      textos.push('No km ' + formatarKm(lembrete.kmLimite) + ' (km atual desconhecido)')
    } else {
      const faltam = lembrete.kmLimite - kmAtual
      if (faltam <= 0) textos.push('Venceu no km ' + formatarKm(lembrete.kmLimite))
      else textos.push((faltam === 1 ? 'Falta ' : 'Faltam ') + formatarKm(faltam) + ' km')
    }
  }
  return textos
}

// Mesma ordem do servidor (ManutencaoService): abertos antes dos concluídos; depois a data limite mais próxima
// (sem data, por último); entre os concluídos, o mais recente primeiro; por fim, o id. Não muda a lista recebida.
export function ordenarLembretes(lista) {
  return [...lista].sort((a, b) => {
    const concluidoA = a.concluidoEm ? 1 : 0
    const concluidoB = b.concluidoEm ? 1 : 0
    if (concluidoA !== concluidoB) return concluidoA - concluidoB
    if (a.dataLimite !== b.dataLimite) {
      if (!a.dataLimite) return 1
      if (!b.dataLimite) return -1
      return a.dataLimite < b.dataLimite ? -1 : 1
    }
    if (a.concluidoEm !== b.concluidoEm) {
      if (!a.concluidoEm) return -1
      if (!b.concluidoEm) return 1
      return a.concluidoEm < b.concluidoEm ? 1 : -1
    }
    return a.id - b.id
  })
}

// Campos do formulário -> corpo do POST (vazio vira nulo)
export function corpoDoLembrete({ tipo, descricao, dataLimite, kmLimite }) {
  const texto = (descricao || '').trim()
  return {
    tipo,
    descricao: texto || null,
    dataLimite: dataLimite || null,
    kmLimite: String(kmLimite ?? '').trim() === '' ? null : Number.parseInt(kmLimite, 10),
  }
}

// dataInfracao vem do campo datetime-local ("2026-12-09T14:30"); o valor aceita vírgula e ponto de milhar
// ("2.934,70"). Valor que não dá para ler vira NaN (a tela avisa antes de enviar).
export function corpoDaMulta({ dataInfracao, descricao, valor }) {
  return {
    dataInfracao,
    descricao: (descricao || '').trim(),
    valor: lerReais(valor),
  }
}

export function textoDoPedidoDaMulta(multa) {
  if (!multa.pedidoId) return 'Nenhum aluguel nessa data: o carro estava com a locadora'
  return 'Com o carro: ' + (multa.clienteNome || 'cliente que excluiu a conta') + ', pedido nº ' + multa.pedidoId
}

function contar(numero, singular, plural) {
  return numero + ' ' + (numero === 1 ? singular : plural)
}

// "2 lembretes de manutenção vencendo · 1 multa pendente"; nulo quando não há nada a avisar
export function avisoDaFrota(resumo) {
  if (!resumo) return null
  const partes = []
  if (resumo.manutencoesVencendo > 0) {
    partes.push(
      contar(resumo.manutencoesVencendo, 'lembrete de manutenção vencendo', 'lembretes de manutenção vencendo'),
    )
  }
  if (resumo.multasPendentes > 0) {
    partes.push(contar(resumo.multasPendentes, 'multa pendente', 'multas pendentes'))
  }
  return partes.length === 0 ? null : partes.join(' · ')
}

// Etiquetas de um carro na lista da Frota (lembretesVencendo e multasPendentes vêm do servidor): ícone e texto,
// nunca só cor. rotulo é o texto completo, com a quantidade, para o leitor de tela.
export function etiquetasDoCarro(carro) {
  const etiquetas = []
  if (carro.lembretesVencendo > 0) {
    etiquetas.push({
      chave: 'manutencao',
      texto: 'Manutenção vencendo',
      icone: 'relogio',
      rotulo: contar(carro.lembretesVencendo, 'lembrete de manutenção vencendo', 'lembretes de manutenção vencendo'),
    })
  }
  if (carro.multasPendentes > 0) {
    etiquetas.push({
      chave: 'multa',
      texto: 'Multa pendente',
      icone: 'alerta',
      rotulo: contar(carro.multasPendentes, 'multa pendente', 'multas pendentes'),
    })
  }
  return etiquetas
}
