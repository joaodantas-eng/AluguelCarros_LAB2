// Regras do carregamento de listas (useCarga), sem React, para testar.

// A resposta guardada é da busca atual? Compara a chave (as dependências da busca) item a item.
export function mesmaChave(guardada, atual) {
  return (
    Array.isArray(guardada) &&
    guardada.length === atual.length &&
    guardada.every((valor, i) => Object.is(valor, atual[i]))
  )
}
