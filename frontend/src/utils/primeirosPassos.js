// Primeiros passos da locadora nova: textos e links de cada passo (a chave vem do servidor).
const PASSOS = {
  LOGO: { texto: 'Envie o logo', link: '/equipe/locadora' },
  WHATSAPP: { texto: 'Cadastre o WhatsApp', link: '/equipe/locadora' },
  PRIMEIRO_CARRO: { texto: 'Cadastre o primeiro carro', link: '/equipe/frota' },
  FOTOS: { texto: 'Coloque fotos em um carro', link: '/equipe/frota' },
  CONFIGURACOES: { texto: 'Revise o contrato e as regras do aluguel', link: '/equipe/locadora' },
}

// [{ chave, feito, texto, link }] na ordem do servidor, sem chaves que a tela não conhece
export function passosDoCartao(dados) {
  if (!dados || !Array.isArray(dados.passos)) return []
  return dados.passos
    .filter((p) => PASSOS[p.chave])
    .map((p) => ({ chave: p.chave, feito: Boolean(p.feito), texto: PASSOS[p.chave].texto, link: PASSOS[p.chave].link }))
}

// "3 de 5 feitos" (com 1 feito: "1 de 5 feito")
export function textoDoProgresso(feitos, total) {
  return feitos + ' de ' + total + (feitos === 1 ? ' feito' : ' feitos')
}

// O cartão some sozinho quando os passos acabam, e some quando o dono escondeu
export function deveMostrar(dados) {
  if (!dados || dados.oculto) return false
  return dados.feitos < dados.total
}
