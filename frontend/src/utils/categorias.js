// As três categorias do sistema. A cor de cada uma vem do CSS (--hatch, --seda, --suv),
// pela classe; ela é do sistema e nunca pinta botão (regra "Dois Donos" do DESIGN.md).
export const CATEGORIAS = [
  { codigo: 'HATCH', nome: 'Hatch', frase: 'Econômico, para a cidade', classe: 'hatch' },
  { codigo: 'SEDA', nome: 'Sedã', frase: 'Porta-malas grande', classe: 'seda' },
  { codigo: 'SUV', nome: 'SUV', frase: 'Alto, para viagem e família', classe: 'suv' },
]

export function categoriaPorCodigo(codigo) {
  return CATEGORIAS.find((c) => c.codigo === codigo) || null
}
