import { categoriaPorCodigo } from '../utils/categorias'
import { rotuloDia } from '../utils/datas'
import { formatarPreco } from '../utils/dinheiro'
import { detalhesDoCarro } from '../utils/formatar'
import FotoCarro from './FotoCarro'
import Icone from './Icone'
import NumeroFrota from './NumeroFrota'

// Cartão de um carro na lista da vitrine (recebe um AutomovelVitrineResponse).
// Livre: faixa com a foto (ou o desenho), "Livre nas suas datas" e o total.
// Ocupado: sem faixa, nome riscado, "Alugado nessas datas" e "Livre a partir de".
// como: elemento ou componente (Link) para o cartão inteiro ser clicável; o resto vai para ele.
// acao: botão no pé do cartão (ex.: "Mudar datas" no ocupado); só para cartão que não é link.
function CartaoCarro({ carro, como: Elemento = 'div', acao, className = '', ...props }) {
  const ocupado = carro.livre === false
  const nome = carro.marca + ' ' + carro.modelo
  const classeCategoria = 'ac-cat-' + (categoriaPorCodigo(carro.categoria)?.classe || 'todos')
  const classes = ['ac-cartao-carro', classeCategoria, ocupado ? 'ac-cartao-ocupado' : '', className]
    .filter(Boolean)
    .join(' ')

  return (
    <Elemento className={classes} {...props}>
      {!ocupado && (
        <div className={'ac-cartao-imagem' + (carro.capaUrl ? ' ac-com-foto' : '')}>
          <NumeroFrota numero={carro.numeroFrota} categoria={carro.categoria} />
          <FotoCarro url={carro.capaUrl} categoria={carro.categoria} nome={nome} aviso={false} />
        </div>
      )}
      <div className="ac-cartao-corpo">
        <div className="ac-cartao-linha1">
          <div className="ac-cartao-nome">
            <b>
              {nome} {carro.ano}
            </b>
            <span className="ac-cartao-detalhes">
              {/* Cada detalhe inteiro numa linha ("Ar-condicionado" não quebra no hífen) */}
              {detalhesDoCarro(carro)
                .split(' · ')
                .map((parte, i) => (
                  <span key={parte}>
                    {i > 0 && ' · '}
                    <span className="ac-sem-quebra">{parte}</span>
                  </span>
                ))}
            </span>
          </div>
          <div className="ac-preco">
            <b>{formatarPreco(carro.valorDiaria)}</b>
            <span>por dia</span>
          </div>
        </div>
        {carro.livre === true && (
          <div className="ac-cartao-linha2">
            <span className="ac-status ac-status-livre">
              <Icone nome="check" tamanho={16} espessura={2.2} />
              Livre nas suas datas
            </span>
            <span>
              Total: <b>{formatarPreco(carro.valorTotal)}</b>
            </span>
          </div>
        )}
        {ocupado && (
          <div className="ac-cartao-linha2">
            <span className="ac-status ac-status-ocupado">
              <Icone nome="relogio" tamanho={16} />
              Alugado nessas datas
            </span>
            {carro.livreAPartirDe && (
              <span>
                Livre a partir de <b>{rotuloDia(carro.livreAPartirDe)}</b>
              </span>
            )}
          </div>
        )}
        {acao && <div className="ac-cartao-acao">{acao}</div>}
      </div>
    </Elemento>
  )
}

export default CartaoCarro
