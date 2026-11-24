// Logo da locadora. Sem logo, um quadrado na cor da locadora com a inicial do nome
// (sobre o topo, que já é dessa cor, o quadrado fica branco com a letra na cor dela).
function LogoLocadora({ logoUrl, nome, tamanho = 32, className = '' }) {
  const estilo = { width: tamanho, height: tamanho, fontSize: Math.round(tamanho * 0.5) }
  if (logoUrl) {
    return (
      <span className={('ac-logo ac-logo-imagem ' + className).trim()} style={estilo}>
        <img src={logoUrl} alt={'Logo da ' + nome} />
      </span>
    )
  }
  const inicial = (nome || '?').trim().charAt(0).toUpperCase()
  return (
    <span className={('ac-logo ac-logo-inicial ' + className).trim()} style={estilo} aria-hidden="true">
      {inicial}
    </span>
  )
}

export default LogoLocadora
