// Corpos do PUT /cliente/perfil (o servidor exige nome e celular nos dois casos)
import { soDigitos } from './mascaras'

// "Salvar dados": o que a pessoa editou (o celular só com os dígitos); a senha continua a mesma
export function corpoDosDados({ nome, celular }) {
  return { nome, celular: soDigitos(celular), senhaNova: '' }
}

// "Trocar senha": só a senha muda; nome e celular vão como estão salvos, sem o que foi editado e não salvo
// A troca pede a senha atual (o servidor recusa sem ela)
export function corpoDaTrocaDeSenha(salvo, senhaAtual, senhaNova) {
  return { nome: salvo.nome, celular: salvo.celular, senhaAtual, senhaNova }
}

// O campo "Senha atual" só aparece quando a pessoa começa a digitar a senha nova
export function pedeSenhaAtual(senhaNova) {
  return senhaNova.length > 0
}

// Excluir a conta também confirma a senha atual
export function corpoDaExclusao(senhaAtual) {
  return { senhaAtual }
}
