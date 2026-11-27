import Botao from '../ui/Botao'

// "Anterior · Página 1 de 3 · Próxima" das listas da equipe. pagina: o "page" do Spring.
function Paginacao({ pagina, aoMudar }) {
  if (!pagina || pagina.totalPages <= 1) return null
  return (
    <nav className="ac-paginacao" aria-label="Páginas">
      <Botao variante="secundario" className="ac-botao-compacto" disabled={pagina.number === 0} onClick={() => aoMudar(pagina.number - 1)}>
        Anterior
      </Botao>
      <span>
        Página {pagina.number + 1} de {pagina.totalPages}
      </span>
      <Botao
        variante="secundario"
        className="ac-botao-compacto"
        disabled={pagina.number + 1 >= pagina.totalPages}
        onClick={() => aoMudar(pagina.number + 1)}
      >
        Próxima
      </Botao>
    </nav>
  )
}

export default Paginacao
