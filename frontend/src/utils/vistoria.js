// Regras e textos da vistoria com fotos (retirada e devolução), sem React, para testar.
// As mesmas regras do servidor (VistoriaService): quem decide de verdade é ele.
import { lerData, rotuloData } from './datas'

export const MAXIMO_FOTOS_VISTORIA = 12

export const MOMENTOS = [
  { codigo: 'RETIRADA', titulo: 'Na retirada' },
  { codigo: 'DEVOLUCAO', titulo: 'Na devolução' },
]

// O pedido só tem vistoria depois que o carro sai
export function temVistoria(status) {
  return status === 'RETIRADO' || status === 'DEVOLVIDO'
}

// Retirada: com o carro retirado ou devolvido. Devolução: só depois de registrada a devolução.
export function podeEnviarNoMomento(momento, status) {
  if (momento === 'DEVOLUCAO') return status === 'DEVOLVIDO'
  return temVistoria(status)
}

// A da retirada pode ser apagada enquanto o carro está retirado; depois da devolução, ela e a da devolução
// podem até 48 horas depois de registrada a devolução (apagarDevolucaoAte, que vem do servidor; o próprio
// instante do limite ainda vale). Sem esse limite, a vistoria já está fixa.
export function podeApagarFoto(foto, vistoria, agora) {
  if (foto.momento === 'RETIRADA' && vistoria.status === 'RETIRADO') return true
  const limite = lerData(vistoria.apagarDevolucaoAte)
  return vistoria.status === 'DEVOLVIDO' && Boolean(limite) && agora <= limite
}

// Fechada: devolvida e passado o prazo de 48 horas (ou sem o prazo). Daí em diante a vistoria fica fixa:
// nada se apaga e a tela não oferece mais enviar fotos.
export function vistoriaFechada(vistoria, agora) {
  if (vistoria.status !== 'DEVOLVIDO') return false
  const limite = lerData(vistoria.apagarDevolucaoAte)
  return !limite || agora > limite
}

// O botão "Tirar ou escolher fotos" do momento: com o momento aceito e a vistoria ainda aberta
export function aceitaFotos(momento, vistoria, agora) {
  return podeEnviarNoMomento(momento, vistoria.status) && !vistoriaFechada(vistoria, agora)
}

// O que aparece num momento sem nenhuma foto
export function textoSemFotos(momento, vistoria, agora) {
  if (aceitaFotos(momento, vistoria, agora)) return 'Nenhuma foto ainda.'
  if (vistoriaFechada(vistoria, agora)) return 'Nenhuma foto foi registrada.'
  return 'As fotos da devolução entram depois de registrar a devolução do carro.'
}

// Explica até quando as fotos podem ser apagadas
export function textoDoPrazo(vistoria, agora) {
  if (vistoria.status === 'RETIRADO') {
    return 'As fotos da retirada podem ser apagadas até 48 horas depois de registrada a devolução.'
  }
  const limite = lerData(vistoria.apagarDevolucaoAte)
  if (vistoria.status === 'DEVOLVIDO' && limite && agora <= limite) {
    return 'As fotos da retirada e da devolução podem ser apagadas até ' + rotuloData(limite) + '. Depois disso a vistoria fica fixa.'
  }
  return 'A vistoria está fechada: as fotos não podem mais ser apagadas.'
}

export function fotosDoMomento(fotos, momento) {
  return (fotos || []).filter((f) => f.momento === momento).sort((a, b) => a.ordem - b.ordem || a.id - b.id)
}

// Só erro de rede (sem status) ou do servidor (5xx) merece "Tentar de novo"; 4xx (pedido inexistente ou de
// outra locadora) repetido dá a mesma resposta
export function podeTentarDeNovo(erro) {
  return !erro.status || erro.status >= 500
}
