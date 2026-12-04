import { useEffect, useState } from 'react'
import { Navigate, useOutletContext } from 'react-router-dom'
import { apagarLogo, coresDisponiveis, enviarLogo, salvarConfiguracoes } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Campo from '../ui/Campo'
import Icone from '../ui/Icone'
import LogoLocadora from '../ui/LogoLocadora'
import { reduzirImagem } from '../utils/reduzirImagem'
import {
  CODIGOS_DE_MODO,
  contadorDeRegras,
  erroDoArquivo,
  MAXIMO_REGRAS,
  textoModoAprovacao,
  TIPOS_DE_IMAGEM,
} from '../utils/frota'
import ContratoDaLocadora from './ContratoDaLocadora'
import Confirmar from './Confirmar'
import EscolhaDeCor from './EscolhaDeCor'
import QrCodeVitrine from './QrCodeVitrine'

// Prévia do topo da vitrine na cor escolhida (as variáveis valem só dentro da prévia, até salvar)
function PreviaDoTopo({ nome, logoUrl, tema }) {
  const estilo = tema
    ? { '--brand': tema.brand, '--brand-deep': tema.brandDeep, '--brand-soft': tema.brandSoft, '--on-brand-2': tema.onBrand2 }
    : undefined
  return (
    <div className="ac-previa" style={estilo} role="group" aria-label="Prévia do topo da vitrine">
      <div className="ac-topo ac-sobre-marca">
        <div className="ac-topo-barra">
          <LogoLocadora logoUrl={logoUrl} nome={nome} />
          <span className="ac-topo-nome">{nome || 'Sua locadora'}</span>
        </div>
        <p className="ac-display ac-topo-titulo">Escolha o seu carro</p>
      </div>
    </div>
  )
}

function Formulario({ configuracoes, atualizarConfiguracoes }) {
  const [dados, setDados] = useState({
    nome: configuracoes.nome || '',
    whatsapp: configuracoes.whatsapp || '',
    telefone: configuracoes.telefone || '',
    endereco: configuracoes.endereco || '',
    intervaloEntreAlugueisDias: configuracoes.intervaloEntreAlugueisDias ?? 0,
    cor: configuracoes.cor,
    modoAprovacao: configuracoes.modoAprovacao,
    regrasAluguel: configuracoes.regrasAluguel || '',
    exigirContrato: configuracoes.exigirContrato,
    modeloContrato: configuracoes.modeloContrato || '',
  })
  const [cores, setCores] = useState([])
  const [erroCores, setErroCores] = useState('')
  const [salvando, setSalvando] = useState(false)
  const [salvo, setSalvo] = useState(false)
  const [erro, setErro] = useState('')
  const [logoOcupado, setLogoOcupado] = useState(false)
  const [erroLogo, setErroLogo] = useState('')
  const [removendoLogo, setRemovendoLogo] = useState(false)

  useEffect(() => {
    let ativo = true
    coresDisponiveis()
      .then((lista) => ativo && setCores(lista))
      .catch((e) => ativo && setErroCores(e.message))
    return () => {
      ativo = false
    }
  }, [])

  function alterar(campo, valor) {
    setDados((atual) => ({ ...atual, [campo]: valor }))
    setSalvo(false)
  }

  const corEscolhida = cores.find((c) => c.codigo === dados.cor)

  async function salvar(evento) {
    evento.preventDefault()
    setSalvando(true)
    setErro('')
    try {
      const salvas = await salvarConfiguracoes({
        ...dados,
        intervaloEntreAlugueisDias: Number(dados.intervaloEntreAlugueisDias),
      })
      atualizarConfiguracoes(salvas)
      setSalvo(true)
    } catch (e) {
      setErro(e.message)
    } finally {
      setSalvando(false)
    }
  }

  // O logo é enviado na hora, sem esperar o "Salvar": só a imagem muda, o resto do formulário fica como está
  async function trocarLogo(evento) {
    const original = evento.target.files[0]
    evento.target.value = ''
    if (!original) return
    setErroLogo('')
    setLogoOcupado(true)
    try {
      // O limite de 1 MB vale para o logo já reduzido
      const arquivo = await reduzirImagem(original, 'logo')
      const erroLocal = erroDoArquivo(arquivo, 'logo')
      if (erroLocal) {
        setErroLogo(erroLocal)
        return
      }
      const resposta = await enviarLogo(arquivo)
      atualizarConfiguracoes({ ...configuracoes, logoUrl: resposta.logoUrl })
    } catch (e) {
      setErroLogo(e.message)
    } finally {
      setLogoOcupado(false)
    }
  }

  async function tirarLogo() {
    setLogoOcupado(true)
    setErroLogo('')
    try {
      await apagarLogo()
      atualizarConfiguracoes({ ...configuracoes, logoUrl: null })
    } catch (e) {
      setErroLogo(e.message)
    } finally {
      setLogoOcupado(false)
      setRemovendoLogo(false)
    }
  }

  return (
    <main className="ac-equipe-pagina">
      <header className="ac-equipe-cabecalho">
        <h1 className="ac-titulo">Locadora</h1>
        <p className="ac-suave ac-texto-sm">Os dados, a cor, o logo e as regras que o cliente vê na vitrine.</p>
        <a className="ac-link ac-link-vitrine" href={'/l/' + configuracoes.slug} target="_blank" rel="noopener noreferrer">
          Ver minha vitrine
        </a>
      </header>

      <PreviaDoTopo nome={dados.nome} logoUrl={configuracoes.logoUrl} tema={corEscolhida && corEscolhida.tema} />

      <section className="ac-logo-secao" aria-labelledby="titulo-logo">
        <h2 className="ac-form-secao" id="titulo-logo">Logo</h2>
        <div className="ac-logo-linha">
          <LogoLocadora logoUrl={configuracoes.logoUrl} nome={dados.nome} tamanho={56} />
          <div className="ac-equipe-acoes">
            <label className={'ac-botao ac-botao-secundario ac-envio-arquivo ac-botao-compacto' + (logoOcupado ? ' ac-envio-desligado' : '')}>
              {logoOcupado ? 'Enviando…' : configuracoes.logoUrl ? 'Trocar logo' : 'Enviar logo'}
              <input type="file" className="ac-so-leitor" accept={TIPOS_DE_IMAGEM} disabled={logoOcupado} onChange={trocarLogo} />
            </label>
            {configuracoes.logoUrl && (
              <Botao variante="secundario" className="ac-botao-compacto" disabled={logoOcupado} onClick={() => setRemovendoLogo(true)}>
                Remover logo
              </Botao>
            )}
          </div>
        </div>
        <p className="ac-campo-dica">JPEG, PNG ou WebP, até 1 MB. O logo é enviado na hora, sem precisar salvar.</p>
        {erroLogo && (
          <Aviso tom="atencao" icone="alerta" titulo="Não deu para mudar o logo." role="alert">
            {erroLogo}
          </Aviso>
        )}
      </section>

      <QrCodeVitrine slug={configuracoes.slug} nome={dados.nome} />

      <form className="ac-form-carro" onSubmit={salvar}>
        <section>
          <h2 className="ac-form-secao">Dados da locadora</h2>
          <div className="ac-form-grade">
            <Campo rotulo="Nome da locadora" value={dados.nome} onChange={(e) => alterar('nome', e.target.value)} required />
            <Campo
              rotulo="WhatsApp"
              type="tel"
              value={dados.whatsapp}
              onChange={(e) => alterar('whatsapp', e.target.value)}
              required
            />
            <Campo
              rotulo="Telefone"
              type="tel"
              value={dados.telefone}
              onChange={(e) => alterar('telefone', e.target.value)}
              required
            />
            <Campo
              rotulo="Intervalo entre aluguéis (dias)"
              type="number"
              min="0"
              max="30"
              value={dados.intervaloEntreAlugueisDias}
              onChange={(e) => alterar('intervaloEntreAlugueisDias', e.target.value)}
              dica="Dias de folga entre a devolução de um cliente e a retirada do próximo."
              required
            />
          </div>
          <Campo rotulo="Endereço" value={dados.endereco} onChange={(e) => alterar('endereco', e.target.value)} required />
        </section>

        <section>
          <h2 className="ac-form-secao">Cor</h2>
          {erroCores ? (
            <Aviso tom="atencao" icone="alerta" titulo="Não deu para carregar as cores." role="alert">
              {erroCores}
            </Aviso>
          ) : (
            <EscolhaDeCor cores={cores} valor={dados.cor} aoMudar={(codigo) => alterar('cor', codigo)} />
          )}
        </section>

        <section>
          <h2 className="ac-form-secao">Aprovação dos pedidos</h2>
          <fieldset className="ac-modos">
            <legend className="ac-so-leitor">Como os pedidos são aprovados</legend>
            {CODIGOS_DE_MODO.map((codigo) => {
              const texto = textoModoAprovacao(codigo)
              return (
                <label className={'ac-modo' + (dados.modoAprovacao === codigo ? ' ac-modo-escolhido' : '')} key={codigo}>
                  <input
                    type="radio"
                    name="modoAprovacao"
                    value={codigo}
                    checked={dados.modoAprovacao === codigo}
                    onChange={() => alterar('modoAprovacao', codigo)}
                  />
                  <span>
                    <b>{texto.nome}:</b> {texto.frase}
                  </span>
                </label>
              )
            })}
          </fieldset>
        </section>

        <section>
          <h2 className="ac-form-secao">Regras de aluguel</h2>
          <Campo
            como="textarea"
            rotulo="Regras que o cliente vê antes de pedir"
            value={dados.regrasAluguel}
            onChange={(e) => alterar('regrasAluguel', e.target.value)}
            maxLength={MAXIMO_REGRAS}
            rows={6}
            dica={contadorDeRegras(dados.regrasAluguel)}
          />
        </section>

        <ContratoDaLocadora exigir={dados.exigirContrato} modelo={dados.modeloContrato} aoMudar={alterar} />

        {erro && (
          <Aviso tom="atencao" icone="alerta" titulo="Não deu para salvar." role="alert">
            {erro}
          </Aviso>
        )}

        <div className="ac-equipe-acoes">
          <Botao type="submit" disabled={salvando}>
            {salvando ? (
              'Salvando…'
            ) : salvo ? (
              <>
                <Icone nome="check" tamanho={18} />
                Alterações salvas
              </>
            ) : (
              'Salvar'
            )}
          </Botao>
        </div>
        <p className="ac-so-leitor" role="status">
          {salvo ? 'Alterações salvas' : ''}
        </p>
      </form>

      {removendoLogo && (
        <Confirmar
          titulo="Remover o logo?"
          texto="A vitrine volta a mostrar a inicial do nome da locadora."
          rotulo="Remover"
          rotuloOcupado="Removendo…"
          ocupado={logoOcupado}
          aoConfirmar={tirarLogo}
          aoFechar={() => setRemovendoLogo(false)}
        />
      )}
    </main>
  )
}

// Só o dono mexe na locadora: o atendente que abrir esta rota vai para os pedidos
function ConfiguracaoLocadora() {
  const { sessao, configuracoes, atualizarConfiguracoes } = useOutletContext()
  if (sessao.perfil !== 'DONO') return <Navigate to="/equipe/pedidos" replace />
  if (!configuracoes) return null
  return <Formulario configuracoes={configuracoes} atualizarConfiguracoes={atualizarConfiguracoes} />
}

export default ConfiguracaoLocadora
