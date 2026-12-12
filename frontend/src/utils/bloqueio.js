import { somarDias } from './datas'
import { formatarData } from './formatar'

// A equipe escolhe dias inteiros: do começo do primeiro dia até a meia-noite depois do último.
// Assim o carro volta a ficar livre no dia seguinte ao último dia bloqueado.
export function corpoDoBloqueio({ primeiroDia, ultimoDia, motivo }) {
  return {
    inicio: primeiroDia + 'T00:00',
    fim: somarDias(ultimoDia, 1) + 'T00:00',
    motivo: motivo.trim(),
  }
}

// "10/12/2026 a 12/12/2026"; um dia só aparece uma vez. Fim à meia-noite não conta aquele dia.
export function periodoDoBloqueio({ inicio, fim }) {
  const primeiro = inicio.slice(0, 10)
  const [diaDoFim, horaDoFim] = fim.split('T')
  const ultimo = (horaDoFim || '').startsWith('00:00') ? somarDias(diaDoFim, -1) : diaDoFim
  return ultimo <= primeiro ? formatarData(primeiro) : formatarData(primeiro) + ' a ' + formatarData(ultimo)
}

// Os bloqueios que ainda não terminaram. fim é "2026-12-13T00:00" (hora local, sem fuso)
export function bloqueiosVigentes(bloqueios, agora) {
  return bloqueios.filter((b) => new Date(b.fim) > agora)
}

// O próximo instante em que um bloqueio da lista termina (para a lista se atualizar sozinha), ou null
export function proximoFimDeBloqueio(bloqueios, agora) {
  const fins = bloqueios.map((b) => new Date(b.fim)).filter((fim) => fim > agora)
  return fins.length === 0 ? null : new Date(Math.min(...fins.map((fim) => fim.getTime())))
}
