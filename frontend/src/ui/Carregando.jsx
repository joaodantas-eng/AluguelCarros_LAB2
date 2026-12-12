// Aviso discreto enquanto a tela pedida é baixada (usado no <Suspense> dos layouts)
export default function Carregando() {
  return (
    <div className="ac-carregando ac-suave" role="status" aria-busy="true">
      Carregando…
    </div>
  )
}
