// Botão do design novo.
// variante: 'primario' (um por tela) | 'secundario' | 'fantasma' (sobre a marca)
//           | 'icone' (40px sobre a marca) | 'flutuante' (40px sobre imagem)
// como: elemento ou componente a renderizar ('button' por padrão; 'a' ou Link para navegar).
// Nos botões só de ícone, passe aria-label.
function Botao({ variante = 'primario', bloco = false, como: Elemento = 'button', className = '', ...props }) {
  const classes = ['ac-botao', 'ac-botao-' + variante, bloco ? 'ac-botao-bloco' : '', className]
    .filter(Boolean)
    .join(' ')
  const extra = Elemento === 'button' && !props.type ? { type: 'button' } : {}
  return <Elemento className={classes} {...extra} {...props} />
}

export default Botao
