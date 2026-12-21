import { useRef, useState } from 'react'
import Botao from '../ui/Botao'
import FotoCarro from '../ui/FotoCarro'
import Icone from '../ui/Icone'
import NumeroFrota from '../ui/NumeroFrota'
import { categoriaPorCodigo } from '../utils/categorias'
import { fotoVizinha } from '../utils/galeria'

// Acima disso os pontos não cabem ao lado do contador no celular: fica só o contador
const MAXIMO_DE_PONTOS = 7

function semMovimento() {
  return window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
}

// Galeria da página do carro: as fotos correm na horizontal (passar o dedo, com scroll-snap)
// ou pelas setas, com o contador "1 de N fotos". Sem foto, o desenho da categoria com o aviso.
// Por cima: o voltar (aoVoltar) e o número da frota com a categoria.
function GaleriaFotos({ carro, aoVoltar }) {
  const trilho = useRef(null)
  const [atual, setAtual] = useState(0)
  const fotos = carro.fotos || []
  const nome = carro.marca + ' ' + carro.modelo
  const classeCategoria = 'ac-cat-' + (categoriaPorCodigo(carro.categoria)?.classe || 'todos')

  // A foto da vez é a que está mais perto da esquerda do trilho
  function aoRolar() {
    const elemento = trilho.current
    if (elemento && elemento.clientWidth) setAtual(Math.round(elemento.scrollLeft / elemento.clientWidth))
  }

  function irPara(indice) {
    const elemento = trilho.current
    if (!elemento) return
    elemento.scrollTo({ left: indice * elemento.clientWidth, behavior: semMovimento() ? 'auto' : 'smooth' })
  }

  // ← e → trocam a foto quando o foco está dentro da galeria
  function aoTeclar(evento) {
    if (fotos.length < 2) return
    const passo = evento.key === 'ArrowLeft' ? -1 : evento.key === 'ArrowRight' ? 1 : 0
    if (!passo) return
    evento.preventDefault()
    irPara(fotoVizinha(atual, fotos.length, passo))
  }

  return (
    <div className={'ac-galeria ' + classeCategoria} role="group" aria-label="Fotos do carro" onKeyDown={aoTeclar}>
      {fotos.length === 0 ? (
        <FotoCarro categoria={carro.categoria} nome={nome} />
      ) : (
        <ul className="ac-galeria-trilho" ref={trilho} onScroll={aoRolar} aria-label={'Fotos do ' + nome}>
          {fotos.map((url, i) => (
            <li key={url}>
              <img
                src={url}
                alt={nome + ', foto ' + (i + 1) + ' de ' + fotos.length}
                loading={i === 0 ? 'eager' : 'lazy'}
              />
            </li>
          ))}
        </ul>
      )}

      <Botao variante="flutuante" className="ac-galeria-voltar" aria-label="Voltar" onClick={aoVoltar}>
        <Icone nome="voltar" espessura={2.2} />
      </Botao>
      <NumeroFrota numero={carro.numeroFrota} categoria={carro.categoria} comCategoria />

      {fotos.length > 1 && (
        <>
          <Botao
            variante="flutuante"
            className="ac-galeria-seta ac-galeria-anterior"
            aria-label="Foto anterior"
            aria-disabled={atual === 0}
            onClick={() => atual > 0 && irPara(atual - 1)}
          >
            <Icone nome="voltar" espessura={2.2} />
          </Botao>
          <Botao
            variante="flutuante"
            className="ac-galeria-seta ac-galeria-proxima"
            aria-label="Próxima foto"
            aria-disabled={atual === fotos.length - 1}
            onClick={() => atual < fotos.length - 1 && irPara(atual + 1)}
          >
            <Icone nome="avancar" espessura={2.2} />
          </Botao>
        </>
      )}
      {fotos.length > 1 && fotos.length <= MAXIMO_DE_PONTOS && (
        <div className="ac-galeria-pontos">
          {fotos.map((url, i) => (
            <button
              type="button"
              key={url}
              className="ac-galeria-ponto"
              aria-label={'Foto ' + (i + 1) + ' de ' + fotos.length}
              aria-current={i === atual}
              onClick={() => irPara(i)}
            />
          ))}
        </div>
      )}
      {fotos.length > 0 && (
        // Com os pontos na tela o contador só é lido pelo leitor de tela: visível, ele cobriria os últimos pontos
        <span
          className={fotos.length > 1 && fotos.length <= MAXIMO_DE_PONTOS ? 'ac-so-leitor' : 'ac-galeria-contador'}
          aria-live="polite"
        >
          {atual + 1} de {fotos.length} {fotos.length === 1 ? 'foto' : 'fotos'}
        </span>
      )}
    </div>
  )
}

export default GaleriaFotos
