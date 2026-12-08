// Corpos do PUT /cliente/perfil (o servidor exige nome e celular nos dois casos)

// "Salvar dados": o que a pessoa editou; a senha continua a mesma
export function corpoDosDados({ nome, celular }) {
  return { nome, celular, senhaNova: '' }
}

// "Trocar senha": só a senha muda; nome e celular vão como estão salvos, sem o que foi editado e não salvo
export function corpoDaTrocaDeSenha(salvo, senhaNova) {
  return { nome: salvo.nome, celular: salvo.celular, senhaNova }
}
