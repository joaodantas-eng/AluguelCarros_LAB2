// Regra do aviso "Sair sem salvar as alterações?" ao trocar de tela dentro do site, sem React, para poder testar.

function semBarraNoFim(caminho) {
  const texto = String(caminho || '')
  return texto.length > 1 ? texto.replace(/\/+$/, '') : texto
}

// As telas de entrada (equipe e cliente) são para onde o site leva quando a sessão acaba: ao sair, quando outra
// aba sai ou quando a sessão vence. Perguntar ali deixaria a pessoa numa tela sem sessão.
function ehEntrada(caminho) {
  return caminho === '/equipe/entrar' || /^\/l\/[^/]+\/entrar$/.test(caminho)
}

// Pergunta antes de trocar de tela só quando há mudança não salva e o caminho muda. Trocar só os parâmetros
// (?...) ou o state no mesmo endereço continua na mesma tela, então não pergunta.
export function deveBloquear({ temMudanca, atual, proximo }) {
  if (!temMudanca || !proximo) return false
  const caminhoAtual = semBarraNoFim(atual && atual.pathname)
  const caminhoProximo = semBarraNoFim(proximo.pathname)
  if (caminhoAtual === caminhoProximo) return false
  return !ehEntrada(caminhoProximo)
}
