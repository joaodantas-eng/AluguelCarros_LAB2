import { useEffect, useState } from 'react'
import Aviso from '../ui/Aviso'
import BarraAbas from '../ui/BarraAbas'
import Botao from '../ui/Botao'
import Campo, { BotaoData, Busca, CaixaMarcar } from '../ui/Campo'
import CartaoCarro from '../ui/CartaoCarro'
import Chip, { Chips } from '../ui/Chip'
import Etiqueta, { Chaveiro } from '../ui/Etiqueta'
import FotoCarro from '../ui/FotoCarro'
import Icone from '../ui/Icone'
import LogoLocadora from '../ui/LogoLocadora'
import NumeroFrota from '../ui/NumeroFrota'
import TopoLocadora, { BarraInterna } from '../ui/TopoLocadora'
import { CATEGORIAS } from '../utils/categorias'
import { aplicarTema, temaPadrao } from '../utils/tema'
import './PaginaComponentes.css'

// Página de revisão visual (só em desenvolvimento). A rota de cores da API exige login de equipe,
// então os temas de exemplo ficam aqui, com os valores do DESIGN.md (iguais aos da enum CorLocadora).
const TEMAS = [
  { codigo: 'AZUL', nome: 'Azul', tema: temaPadrao },
  {
    codigo: 'VERMELHO',
    nome: 'Vermelho',
    tema: { brand: '#C8102E', brandDeep: '#9E0C24', brandSoft: '#FADDE2', onBrand2: '#FFE6EA' },
  },
  {
    codigo: 'PETROLEO',
    nome: 'Petróleo',
    tema: { brand: '#0F5E66', brandDeep: '#0A474D', brandSoft: '#D6ECEE', onBrand2: '#DDF0F2' },
  },
]

// Variáveis do tema num elemento só (para mostrar os 3 temas lado a lado)
function estiloDoTema(tema) {
  return {
    '--brand': tema.brand,
    '--brand-deep': tema.brandDeep,
    '--brand-soft': tema.brandSoft,
    '--on-brand-2': tema.onBrand2,
  }
}

function imagemDeExemplo(cor) {
  const svg =
    `<svg xmlns="http://www.w3.org/2000/svg" width="640" height="360" viewBox="0 0 640 360">` +
    `<defs><linearGradient id="c" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#9fb8cf"/>` +
    `<stop offset="1" stop-color="#e6edf3"/></linearGradient></defs>` +
    `<rect width="640" height="360" fill="url(#c)"/><rect y="250" width="640" height="110" fill="#5b636e"/>` +
    `<rect y="296" width="640" height="6" fill="#d9dfe7" opacity=".6"/>` +
    `<g transform="translate(130 120) scale(3.4)"><path d="M6 34V20q0-3 3-4l13-2 8-9h52q4 0 6 3l8 7q10 1 10 5v14z" fill="${cor}"/>` +
    `<path d="M34 8h20v8H27zM58 8h22l7 8H58z" fill="#cfe0ee"/><circle cx="28" cy="35" r="8" fill="#15191F"/>` +
    `<circle cx="84" cy="35" r="8" fill="#15191F"/></g></svg>`
  return 'data:image/svg+xml,' + encodeURIComponent(svg)
}

const LOGO_DE_EXEMPLO =
  'data:image/svg+xml,' +
  encodeURIComponent(
    '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20"><path d="M10 2l2.4 5 5.4.6-4 3.7 1.1 5.4L10 14l-4.9 2.7 1.1-5.4-4-3.7 5.4-.6z" fill="#E0A100"/></svg>',
  )

const LOCADORA = { nome: 'Locadora Estrela', logoUrl: null }

const CARROS = [
  {
    id: 1,
    numeroFrota: 1,
    marca: 'Chevrolet',
    modelo: 'Onix',
    ano: 2024,
    categoria: 'HATCH',
    cambio: 'AUTOMATICO',
    lugares: 5,
    arCondicionado: true,
    valorDiaria: 129,
    valorTotal: 258,
    livre: true,
    capaUrl: imagemDeExemplo('#B33A2E'),
  },
  {
    id: 2,
    numeroFrota: 3,
    marca: 'Toyota',
    modelo: 'Corolla',
    ano: 2023,
    categoria: 'SEDA',
    cambio: 'AUTOMATICO',
    lugares: 5,
    arCondicionado: true,
    valorDiaria: 199,
    valorTotal: 398,
    livre: true,
    capaUrl: null,
  },
  {
    id: 3,
    numeroFrota: 7,
    marca: 'Hyundai',
    modelo: 'Creta',
    ano: 2024,
    categoria: 'SUV',
    cambio: 'MANUAL',
    lugares: 5,
    arCondicionado: false,
    valorDiaria: 219.5,
    valorTotal: 439,
    livre: true,
    capaUrl: imagemDeExemplo('#8E97A3'),
  },
  {
    id: 4,
    numeroFrota: 12,
    marca: 'Toyota',
    modelo: 'SW4',
    ano: 2022,
    categoria: 'SUV',
    cambio: 'AUTOMATICO',
    lugares: 7,
    arCondicionado: true,
    valorDiaria: 389,
    livre: false,
    livreAPartirDe: '2026-12-17',
  },
]

const ABAS = [
  { rotulo: 'Início', icone: 'inicio', para: '/dev/componentes', ativa: true },
  { rotulo: 'Meus aluguéis', icone: 'chave', para: '/dev/componentes#alugueis' },
  { rotulo: 'Ajuda', icone: 'ajuda', para: '/dev/componentes#ajuda' },
]

const NOMES_ICONES = [
  'inicio', 'chave', 'ajuda', 'voltar', 'avancar', 'fechar', 'lupa', 'check', 'relogio', 'info', 'alerta',
  'lugares', 'cambio', 'mala', 'ar', 'combustivel', 'local', 'cnh', 'documento', 'dinheiro', 'whatsapp',
  'cadeado', 'telefone', 'calendario', 'usuario', 'sair', 'mais',
]

function Prancha({ titulo, children, estilo }) {
  return (
    <section className="dev-prancha" style={estilo}>
      <h2 className="dev-prancha-titulo">{titulo}</h2>
      {children}
    </section>
  )
}

function TopoDeExemplo({ locadora }) {
  return (
    <TopoLocadora
      locadora={locadora}
      acao={<Botao variante="fantasma">Entrar</Botao>}
      titulo="Escolha seu carro e pegue a chave"
      lead="Veja o preço por dia e o total antes de pedir."
    >
      <div className="ac-datas">
        <BotaoData rotulo="Retirada" valor="Sex, 11 dez · 9h" />
        <BotaoData rotulo="Devolução" valor="Dom, 13 dez · 9h" />
      </div>
    </TopoLocadora>
  )
}

function PaginaComponentes() {
  const [codigoTema, setCodigoTema] = useState('AZUL')
  const [etiqueta, setEtiqueta] = useState('SUV')
  const [chips, setChips] = useState({ SUV: true })
  const [aceitou, setAceitou] = useState(false)

  const temaAtual = TEMAS.find((t) => t.codigo === codigoTema).tema

  // Aplica o tema na página inteira, como o LayoutVitrine fará com o tema da locadora
  useEffect(() => {
    aplicarTema(temaAtual)
    return () => aplicarTema(temaPadrao)
  }, [temaAtual])

  return (
    <div className="ac dev-pagina">
      <header className="dev-cabecalho">
        <div>
          <h1 className="ac-headline">Componentes do design novo</h1>
          <p className="ac-texto-sm ac-suave">
            Página só de desenvolvimento, para conferir o visual. A cor da locadora troca abaixo.
          </p>
        </div>
        <div className="dev-temas" role="group" aria-label="Cor da locadora">
          {TEMAS.map((t) => (
            <button
              key={t.codigo}
              type="button"
              className="dev-tema"
              aria-pressed={t.codigo === codigoTema}
              onClick={() => setCodigoTema(t.codigo)}
            >
              <i style={{ background: t.tema.brand }} />
              {t.nome}
            </button>
          ))}
        </div>
      </header>

      <h2 className="ac-secao dev-secao">Topo, botão principal e abas nos 3 temas</h2>
      <div className="dev-grade">
        {TEMAS.map((t) => (
          <Prancha key={t.codigo} titulo={t.nome} estilo={estiloDoTema(t.tema)}>
            <TopoDeExemplo locadora={t.codigo === 'PETROLEO' ? { ...LOCADORA, logoUrl: LOGO_DE_EXEMPLO } : LOCADORA} />
            <div className="ac-calha dev-espaco">
              <Aviso titulo="Você ainda não paga nada">
                A locadora confere seus documentos, responde pelo WhatsApp se aprova, e combina o pagamento na
                retirada.
              </Aviso>
              <Botao bloco>Ver SUVs</Botao>
            </div>
            <BarraInterna
              titulo="SUVs"
              subtitulo="11 a 13 dez · 2 diárias"
              aoVoltar={() => {}}
              acao={<Botao variante="fantasma">Mudar datas</Botao>}
            />
            <BarraAbas abas={ABAS} fixa={false} />
          </Prancha>
        ))}
      </div>

      <h2 className="ac-secao dev-secao">Peças (no tema escolhido)</h2>
      <div className="dev-grade">
        <Prancha titulo="Etiquetas de chaveiro">
          <div className="ac-etiquetas ac-calha dev-espaco-topo">
            {CATEGORIAS.map((c, i) => (
              <Etiqueta
                key={c.codigo}
                categoria={c.codigo}
                nome={c.nome}
                frase={c.frase}
                canto={[12, 7, 5][i] + ' livres'}
                desde={[129, 159, 179][i]}
                selecionada={etiqueta === c.codigo}
                onClick={() => setEtiqueta(c.codigo)}
              />
            ))}
            <Etiqueta
              nome="Ver todos"
              frase="Toda a frota"
              canto="24 livres"
              desde={129}
              selecionada={etiqueta === 'TODOS'}
              onClick={() => setEtiqueta('TODOS')}
            />
          </div>
          <div className="ac-etiquetas ac-calha dev-espaco-topo">
            <Etiqueta categoria="SEDA" nome="Sedã" frase="Nenhum livre nessas datas" canto="0 livres" />
          </div>
        </Prancha>

        <Prancha titulo="Chips e números de frota">
          <Chips rotulo="Filtros" className="ac-calha dev-espaco-topo">
            {CATEGORIAS.map((c) => (
              <Chip
                key={c.codigo}
                categoria={c.codigo}
                selecionado={!!chips[c.codigo]}
                onClick={() => setChips({ ...chips, [c.codigo]: !chips[c.codigo] })}
              >
                {c.nome}
              </Chip>
            ))}
            <Chip selecionado={!!chips.AUTO} onClick={() => setChips({ ...chips, AUTO: !chips.AUTO })}>
              Automático
            </Chip>
          </Chips>
          <div className="ac-calha dev-linha dev-espaco-topo">
            {CATEGORIAS.map((c, i) => (
              <NumeroFrota key={c.codigo} numero={[4, 9, 7][i]} categoria={c.codigo} />
            ))}
          </div>
          <div className="ac-calha dev-linha dev-espaco-topo">
            {CATEGORIAS.map((c, i) => (
              <NumeroFrota key={c.codigo} numero={[4, 9, 7][i]} categoria={c.codigo} comCategoria />
            ))}
          </div>
          <div className="ac-calha dev-linha dev-espaco-topo">
            <LogoLocadora nome="Locadora Estrela" />
            <LogoLocadora nome="Viaja Bem" tamanho={44} />
            <LogoLocadora nome="Estrela" logoUrl={LOGO_DE_EXEMPLO} tamanho={44} />
          </div>
        </Prancha>

        <Prancha titulo="Cartões de carro (com e sem foto, ocupado)">
          <div className="ac-pilha ac-calha dev-espaco-topo">
            {CARROS.map((carro) => (
              <CartaoCarro key={carro.id} carro={carro} como="a" href="#carro" />
            ))}
          </div>
        </Prancha>

        <Prancha titulo="Foto do carro sem foto (3 categorias)">
          <div className="ac-pilha ac-calha dev-espaco-topo">
            {CATEGORIAS.map((c) => (
              <div key={c.codigo} className="dev-galeria">
                <FotoCarro categoria={c.codigo} nome={'Carro ' + c.nome} />
                <Botao variante="flutuante" aria-label="Voltar" className="dev-voltar">
                  <Icone nome="voltar" espessura={2.2} />
                </Botao>
                <NumeroFrota numero={7} categoria={c.codigo} comCategoria className="dev-numero-galeria" />
              </div>
            ))}
          </div>
        </Prancha>

        <Prancha titulo="Avisos e chaveiro de revisão">
          <div className="ac-pilha ac-calha dev-espaco-topo">
            <Aviso tom="ok" titulo="Livre nessas datas">
              2 diárias × R$ 219 = R$ 438 no total
            </Aviso>
            <Aviso tom="atencao" titulo="Alugado nessas datas">
              Livre a partir de 17 dez. Escolha outras datas para pedir este carro.
            </Aviso>
            <Aviso titulo="Você ainda não paga nada">
              A locadora confere seus documentos e combina o pagamento e a caução de R$ 500 na retirada.
            </Aviso>
            <Chaveiro
              categoria="SUV"
              numero={7}
              nome="Hyundai Creta 2024"
              acao={<button type="button">Alterar</button>}
              linhas={[
                ['Retirada', 'Sex, 11 dez · 9h'],
                ['Devolução', 'Dom, 13 dez · 9h'],
                ['2 diárias × R$ 219', 'R$ 438'],
                ['Caução (devolvida no fim)', 'R$ 500'],
              ]}
              total="R$ 438"
            />
          </div>
        </Prancha>

        <Prancha titulo="Campos e botões">
          <form className="ac-calha dev-espaco-topo" onSubmit={(e) => e.preventDefault()}>
            <Busca rotulo="Buscar carro" placeholder="Buscar modelo ou marca, ex.: Onix" />
            <div className="dev-espaco-topo">
              <Campo rotulo="Nome completo" placeholder="Como está no documento" />
              <Campo
                rotulo="Celular (WhatsApp)"
                type="tel"
                placeholder="(31) 90000-0000"
                dica="A locadora avisa por aqui quando o pedido for aprovado."
              />
              <Campo rotulo="CPF" inputMode="numeric" defaultValue="123" erro="Digite os 11 números do CPF." />
              <Campo rotulo="Jeito de aprovar" como="select" defaultValue="POR_PEDIDO">
                <option value="POR_PEDIDO">Aprovar cada pedido</option>
                <option value="POR_CLIENTE">Aprovar o cliente uma vez</option>
                <option value="MISTO">Misto</option>
              </Campo>
              <Campo rotulo="Regras de aluguel" como="textarea" placeholder="Ex.: idade mínima de 21 anos" />
            </div>
            <p className="ac-bloco">Quando você vai usar?</p>
            <div className="ac-datas">
              <BotaoData rotulo="Retirada" valor="Sex, 11 dez · 9h" />
              <BotaoData rotulo="Devolução" valor="Dom, 13 dez · 9h30" />
            </div>
            <CaixaMarcar className="dev-espaco-topo" checked={aceitou} onChange={(e) => setAceitou(e.target.checked)}>
              Li e aceito as{' '}
              <a className="ac-link" href="#regras">
                regras de aluguel
              </a>{' '}
              da locadora
            </CaixaMarcar>
            <div className="ac-pilha dev-espaco-topo">
              <Botao bloco type="submit" disabled={!aceitou}>
                Enviar pedido
              </Botao>
              <Botao variante="secundario" bloco>
                Ver outros carros
              </Botao>
              <Botao como="a" href="#whatsapp" bloco>
                <Icone nome="whatsapp" />
                Enviar documentos pelo WhatsApp
              </Botao>
            </div>
          </form>
        </Prancha>

        <Prancha titulo="Ícones">
          <ul className="ac-calha dev-icones dev-espaco-topo">
            {NOMES_ICONES.map((nome) => (
              <li key={nome}>
                <Icone nome={nome} tamanho={22} />
                <span className="ac-legenda ac-suave">{nome}</span>
              </li>
            ))}
          </ul>
        </Prancha>
      </div>
    </div>
  )
}

export default PaginaComponentes
