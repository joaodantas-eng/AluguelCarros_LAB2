// Regras da rolagem e do "Voltar" da vitrine, sem React, para poder testar.

// Ao abrir outra tela (PUSH ou REPLACE com outro caminho) a página começa no topo. Trocar só os
// parâmetros (filtro, datas) mantém a posição; voltar (POP) restaura a posição guardada.
export function deveIrAoTopo(tipoDeNavegacao, caminhoAnterior, caminhoNovo) {
  return tipoDeNavegacao !== 'POP' && caminhoAnterior !== caminhoNovo
}

// Já dá para rolar até a posição guardada? (a página precisa estar alta o bastante)
export function podeRestaurar(alvo, alturaTotal, alturaDaJanela) {
  return alvo <= 0 || alturaTotal - alturaDaJanela >= alvo
}

// "/l/x/carros?categoria=SUV&retirada=..." -> { caminho, retirada, devolucao }
function partes(endereco) {
  const [caminho, busca = ''] = String(endereco || '').split('?')
  const parametros = new URLSearchParams(busca)
  return {
    caminho: caminho.replace(/\/$/, ''),
    retirada: parametros.get('retirada'),
    devolucao: parametros.get('devolucao'),
  }
}

// O "Voltar" pode usar o histórico (e reencontrar a lista onde a pessoa parou) quando a entrada
// anterior é a mesma tela com as mesmas datas; os filtros podem ser outros (são os que a pessoa usou).
export function podeVoltarNoHistorico(anterior, destino) {
  if (!anterior) return false
  const a = partes(anterior)
  const d = partes(destino)
  return a.caminho === d.caminho && a.retirada === d.retirada && a.devolucao === d.devolucao
}

// Dica de rolagem da faixa de filtros: há mais conteúdo antes ou depois da parte visível?
// (1px de folga para o arredondamento do navegador)
export function bordasDaRolagem(posicao, larguraTotal, larguraVisivel) {
  return {
    antes: posicao > 1,
    depois: posicao + larguraVisivel < larguraTotal - 1,
  }
}
