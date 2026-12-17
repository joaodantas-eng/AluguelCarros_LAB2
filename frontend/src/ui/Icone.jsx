// Ícones do design novo, desenhados como no mockup da vitrine (traço, sem preenchimento).
// Uso: <Icone nome="chave" /> ou <Icone nome="check" tamanho={16} />.
// Decorativos por padrão (aria-hidden); o texto ao lado é que diz o que é.
const ICONES = {
  inicio: { caixa: 22, desenho: <path d="M3 10l8-6 8 6v8H3z" strokeLinejoin="round" /> },
  chave: {
    caixa: 24,
    desenho: (
      <>
        <circle cx="8" cy="12" r="4.5" />
        <path d="M12.5 12H21M18 12v3.5M21 12v2.5" />
      </>
    ),
  },
  ajuda: {
    caixa: 22,
    desenho: (
      <>
        <circle cx="11" cy="11" r="8" />
        <path d="M8.8 8.6a2.3 2.3 0 114.2 1.3c-.6.8-2 1.3-2 2.6M11 15.5v.3" />
      </>
    ),
  },
  voltar: { caixa: 20, desenho: <path d="M12 4l-6 6 6 6" /> },
  avancar: { caixa: 20, desenho: <path d="M8 4l6 6-6 6" /> },
  fechar: { caixa: 20, desenho: <path d="M5 5l10 10M15 5L5 15" /> },
  lupa: {
    caixa: 20,
    desenho: (
      <>
        <circle cx="9" cy="9" r="6" />
        <path d="M14 14l4 4" />
      </>
    ),
  },
  check: { caixa: 16, desenho: <path d="M3 8.5l3 3 7-7" /> },
  relogio: {
    caixa: 16,
    desenho: (
      <>
        <circle cx="8" cy="8" r="6" />
        <path d="M8 5v3.5l2 1.5" />
      </>
    ),
  },
  info: {
    caixa: 16,
    desenho: (
      <>
        <circle cx="8" cy="8" r="6" />
        <path d="M8 7v4M8 4.5v.5" />
      </>
    ),
  },
  alerta: {
    caixa: 16,
    desenho: (
      <>
        <path d="M8 2l6.5 11.5h-13z" />
        <path d="M8 6.5v3M8 11.5v.3" />
      </>
    ),
  },
  lugares: {
    caixa: 20,
    desenho: (
      <>
        <circle cx="7" cy="6" r="3" />
        <circle cx="14" cy="7" r="2.5" />
        <path d="M2 17c0-3 2-5 5-5s5 2 5 5M12 12c3 0 6 1 6 5" />
      </>
    ),
  },
  cambio: {
    caixa: 20,
    desenho: (
      <>
        <circle cx="5" cy="5" r="2" />
        <circle cx="15" cy="5" r="2" />
        <circle cx="5" cy="15" r="2" />
        <path d="M5 7v6M15 7v3H5" />
      </>
    ),
  },
  mala: {
    caixa: 20,
    desenho: (
      <>
        <rect x="3" y="6" width="14" height="11" rx="2" />
        <path d="M7 6V4h6v2" />
      </>
    ),
  },
  ar: {
    caixa: 20,
    desenho: <path d="M10 2v16M3 6l14 8M17 6L3 14M7.5 3.5L10 5l2.5-1.5M7.5 16.5L10 15l2.5 1.5" />,
  },
  combustivel: {
    caixa: 20,
    desenho: (
      <>
        <path d="M4 17V4a1 1 0 011-1h6a1 1 0 011 1v13M3 17h10M4 8h8" />
        <path d="M12 7h2l2 2v6a1.5 1.5 0 01-3 0v-2h-1" />
      </>
    ),
  },
  local: {
    caixa: 20,
    desenho: (
      <>
        <path d="M10 18s6-5.5 6-10a6 6 0 10-12 0c0 4.5 6 10 6 10z" />
        <circle cx="10" cy="8" r="2" />
      </>
    ),
  },
  cnh: {
    caixa: 20,
    desenho: (
      <>
        <rect x="3" y="5" width="14" height="10" rx="2" />
        <circle cx="7.5" cy="10" r="1.8" />
        <path d="M11 9h4M11 12h3" />
      </>
    ),
  },
  documento: {
    caixa: 20,
    desenho: (
      <>
        <path d="M5 2h7l4 4v12H5z" />
        <path d="M12 2v4h4" />
      </>
    ),
  },
  dinheiro: {
    caixa: 20,
    desenho: (
      <>
        <circle cx="10" cy="10" r="7" />
        <path d="M10 6v8M7.5 8.2c0-1 1-1.7 2.5-1.7s2.5.7 2.5 1.7-1 1.5-2.5 1.8-2.5.8-2.5 1.8 1 1.7 2.5 1.7 2.5-.7 2.5-1.7" />
      </>
    ),
  },
  whatsapp: {
    caixa: 20,
    desenho: <path d="M4 16l1-3.2A6.5 6.5 0 1110 16.5a6.6 6.6 0 01-3-.7z" strokeLinejoin="round" />,
  },
  cadeado: {
    caixa: 16,
    desenho: (
      <>
        <rect x="3" y="7" width="10" height="7" rx="1.5" />
        <path d="M5.5 7V5a2.5 2.5 0 015 0v2" />
      </>
    ),
  },
  telefone: {
    caixa: 20,
    desenho: (
      <path d="M5 3h3l1.5 4-2 1.3a9 9 0 004.2 4.2L13 10.5l4 1.5v3a2 2 0 01-2 2A13 13 0 013 5a2 2 0 012-2z" strokeLinejoin="round" />
    ),
  },
  calendario: {
    caixa: 20,
    desenho: (
      <>
        <rect x="3" y="4" width="14" height="13" rx="2" />
        <path d="M3 8h14M7 2v4M13 2v4" />
      </>
    ),
  },
  usuario: {
    caixa: 20,
    desenho: (
      <>
        <circle cx="10" cy="7" r="3.5" />
        <path d="M3.5 17c0-3.3 2.9-5.5 6.5-5.5s6.5 2.2 6.5 5.5" />
      </>
    ),
  },
  // Duas pessoas: a equipe da locadora
  equipe: {
    caixa: 20,
    desenho: (
      <>
        <circle cx="7.5" cy="7" r="3" />
        <path d="M2 17c0-3 2.4-5 5.5-5s5.5 2 5.5 5" />
        <path d="M12.5 4.2a3 3 0 010 5.6M14.5 12.3c2 .6 3.5 2.3 3.5 4.7" />
      </>
    ),
  },
  sair: {
    caixa: 20,
    desenho: (
      <>
        <path d="M8 3H4v14h4" />
        <path d="M12 6l4 4-4 4M16 10H8" />
      </>
    ),
  },
  mais: { caixa: 20, desenho: <path d="M10 4v12M4 10h12" /> },
  // Prancheta com a lista: os pedidos (o "documento" fica para Contratos)
  prancheta: {
    caixa: 20,
    desenho: (
      <>
        <rect x="4" y="3.5" width="12" height="14" rx="2" />
        <path d="M7.5 2.5h5v2.5h-5zM7 9h6M7 12.5h4" />
      </>
    ),
  },
  // Três pontos: a aba "Mais" do celular
  pontos: {
    caixa: 20,
    desenho: (
      <>
        <circle cx="4.5" cy="10" r="1.2" />
        <circle cx="10" cy="10" r="1.2" />
        <circle cx="15.5" cy="10" r="1.2" />
      </>
    ),
  },
  // Marcador neutro de lista (item opcional, sem dizer "incluído" nem "a mais")
  ponto: { caixa: 20, desenho: <circle cx="10" cy="10" r="3" /> },
  loja: {
    caixa: 20,
    desenho: (
      <>
        <path d="M3 8l1.5-5h11L17 8M3 8h14M3 8a2.3 2.3 0 004.7 0 2.3 2.3 0 004.6 0A2.3 2.3 0 0017 8" />
        <path d="M4.5 10.5V17h11v-6.5M8.5 17v-4h3v4" />
      </>
    ),
  },
}

function Icone({ nome, tamanho = 20, espessura = 2, rotulo }) {
  const icone = ICONES[nome]
  if (!icone) return null
  return (
    <svg
      width={tamanho}
      height={tamanho}
      viewBox={'0 0 ' + icone.caixa + ' ' + icone.caixa}
      fill="none"
      stroke="currentColor"
      strokeWidth={espessura}
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden={rotulo ? undefined : 'true'}
      role={rotulo ? 'img' : undefined}
      aria-label={rotulo}
      focusable="false"
    >
      {icone.desenho}
    </svg>
  )
}

export default Icone
