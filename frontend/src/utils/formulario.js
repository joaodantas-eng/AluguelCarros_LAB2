// Compara o formulário de agora com o do começo (só dados simples e listas, como o formulário do carro)
export function formularioAlterado(inicial, atual) {
  return JSON.stringify(inicial) !== JSON.stringify(atual)
}
