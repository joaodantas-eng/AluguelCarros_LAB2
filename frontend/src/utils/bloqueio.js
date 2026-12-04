import { formatarData } from './formatar'

// "2026-12-31" -> "2027-01-01" (conta em UTC para o horário de verão não atrapalhar)
function diaSeguinte(dia) {
  const data = new Date(dia + 'T00:00:00Z')
  data.setUTCDate(data.getUTCDate() + 1)
  return data.toISOString().slice(0, 10)
}

function diaAnterior(dia) {
  const data = new Date(dia + 'T00:00:00Z')
  data.setUTCDate(data.getUTCDate() - 1)
  return data.toISOString().slice(0, 10)
}

// A equipe escolhe dias inteiros: do começo do primeiro dia até a meia-noite depois do último.
// Assim o carro volta a ficar livre no dia seguinte ao último dia bloqueado.
export function corpoDoBloqueio({ primeiroDia, ultimoDia, motivo }) {
  return {
    inicio: primeiroDia + 'T00:00',
    fim: diaSeguinte(ultimoDia) + 'T00:00',
    motivo: motivo.trim(),
  }
}

// "10/12/2026 a 12/12/2026"; um dia só aparece uma vez. Fim à meia-noite não conta aquele dia.
export function periodoDoBloqueio({ inicio, fim }) {
  const primeiro = inicio.slice(0, 10)
  const [diaDoFim, horaDoFim] = fim.split('T')
  const ultimo = (horaDoFim || '').startsWith('00:00') ? diaAnterior(diaDoFim) : diaDoFim
  return ultimo <= primeiro ? formatarData(primeiro) : formatarData(primeiro) + ' a ' + formatarData(ultimo)
}
