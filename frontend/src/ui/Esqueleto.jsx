// Esqueletos da vitrine: a forma do que está carregando, para a tela nunca ficar em branco.
// São só desenho (aria-hidden); quem usa marca o aria-busy e o texto de "carregando" para o leitor de tela.

// Cartões de carro da lista (Categoria): faixa da imagem, nome, preço e a linha do total
export function EsqueletoCartoes({ quantidade = 3 }) {
  return (
    <ul className="ac-pilha" aria-hidden="true">
      {Array.from({ length: quantidade }, (_, i) => (
        <li key={i} className="ac-esqueleto-cartao">
          <div className="ac-esqueleto ac-esqueleto-imagem" />
          <div className="ac-esqueleto-corpo">
            <div className="ac-esqueleto-linha1">
              <span className="ac-esqueleto ac-esqueleto-texto" style={{ width: '58%' }} />
              <span className="ac-esqueleto ac-esqueleto-texto" style={{ width: '22%' }} />
            </div>
            <span className="ac-esqueleto ac-esqueleto-texto ac-esqueleto-fino" style={{ width: '70%' }} />
            <span className="ac-esqueleto ac-esqueleto-texto ac-esqueleto-fino" style={{ width: '45%' }} />
          </div>
        </li>
      ))}
    </ul>
  )
}

// Chaveiro de revisão (RevisarPedido): a etiqueta larga com as linhas do resumo e o total
export function EsqueletoChaveiro() {
  return (
    <div className="ac-esqueleto ac-esqueleto-chaveiro" aria-hidden="true">
      <span className="ac-esqueleto-claro" style={{ width: '62%', height: 20 }} />
      <span className="ac-esqueleto-claro" style={{ width: '80%' }} />
      <span className="ac-esqueleto-claro" style={{ width: '70%' }} />
      <span className="ac-esqueleto-claro" style={{ width: '40%', height: 24, marginTop: 16 }} />
    </div>
  )
}

// Página do carro: a galeria e o título com o preço
export function EsqueletoCarro() {
  return (
    <div aria-hidden="true">
      <div className="ac-esqueleto ac-esqueleto-galeria" />
      <div className="ac-carro-sec">
        <div className="ac-esqueleto-linha1">
          <span className="ac-esqueleto ac-esqueleto-texto" style={{ width: '55%', height: 26 }} />
          <span className="ac-esqueleto ac-esqueleto-texto" style={{ width: '24%', height: 26 }} />
        </div>
        <span className="ac-esqueleto ac-esqueleto-texto ac-esqueleto-fino" style={{ width: '40%' }} />
        <div className="ac-esqueleto-specs">
          {[0, 1, 2].map((i) => (
            <span key={i} className="ac-esqueleto" />
          ))}
        </div>
      </div>
    </div>
  )
}
