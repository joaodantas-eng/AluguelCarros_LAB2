// Silhueta do carro de cada categoria, como no mockup da vitrine.
// A cor vem da categoria (--hatch, --seda, --suv); categoria desconhecida usa o hatch em tinta.
const DESENHOS = {
  HATCH: {
    corpo: 'M12 34V26q0-4 4-5l14-4 12-10h34q4 0 6 4l6 11v12z',
    vidros: 'M44 10h13v8H34zM61 10h13l4 8H61z',
    rodas: [
      [28, 36, 7],
      [76, 36, 7],
    ],
  },
  SEDA: {
    corpo: 'M4 34v-7q0-4 4-5l20-4 14-10h28l14 10 18 3q6 1 6 6v7z',
    vidros: 'M44 11h12v7H33zM60 11h10l9 7H60z',
    rodas: [
      [26, 36, 7],
      [88, 36, 7],
    ],
  },
  SUV: {
    corpo: 'M6 34V20q0-3 3-4l13-2 8-9h52q4 0 6 3l8 7q10 1 10 5v14z',
    vidros: 'M34 8h20v8H27zM58 8h22l7 8H58z',
    rack: 'M32 3h48',
    rodas: [
      [28, 35, 8],
      [84, 35, 8],
    ],
  },
}

const CORES = { HATCH: 'var(--hatch)', SEDA: 'var(--seda)', SUV: 'var(--suv)' }

function DesenhoCategoria({ categoria, largura = 112, className }) {
  const desenho = DESENHOS[categoria] || DESENHOS.HATCH
  const cor = CORES[categoria] || 'var(--ink)'
  return (
    <svg
      className={className}
      width={largura}
      height={(largura * 46) / 112}
      viewBox="0 0 112 46"
      aria-hidden="true"
      focusable="false"
    >
      <path d={desenho.corpo} fill={cor} />
      <path d={desenho.vidros} fill="#fff" opacity=".55" />
      {desenho.rack && <path d={desenho.rack} stroke={cor} strokeWidth="2.5" strokeLinecap="round" />}
      {desenho.rodas.map(([x, y, r]) => (
        <g key={x}>
          <circle cx={x} cy={y} r={r} fill="#15191F" />
          <circle cx={x} cy={y} r={r * 0.4} fill="#8E97A3" />
        </g>
      ))}
    </svg>
  )
}

export default DesenhoCategoria
