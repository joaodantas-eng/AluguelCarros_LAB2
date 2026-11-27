// Escolha da cor da locadora: uma lista de botões de rádio, cada um com a amostra e o nome da cor.
// cores: [{ codigo, nome, tema }]; valor: o código escolhido.
function EscolhaDeCor({ cores, valor, aoMudar }) {
  return (
    <fieldset className="ac-cores">
      <legend className="ac-campo-rotulo">Cor da locadora</legend>
      <div className="ac-cores-lista">
        {cores.map((cor) => (
          <label className={'ac-cor' + (valor === cor.codigo ? ' ac-cor-escolhida' : '')} key={cor.codigo}>
            <input
              type="radio"
              name="cor"
              value={cor.codigo}
              checked={valor === cor.codigo}
              onChange={() => aoMudar(cor.codigo)}
            />
            <span className="ac-cor-amostra" style={{ background: cor.tema.brand }} aria-hidden="true" />
            {cor.nome}
          </label>
        ))}
      </div>
    </fieldset>
  )
}

export default EscolhaDeCor
