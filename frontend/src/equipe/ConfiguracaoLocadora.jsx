import { useEffect, useRef, useState } from 'react'
import { Link, Navigate, useOutletContext } from 'react-router-dom'
import { apagarLogo, coresDisponiveis, enviarLogo, salvarConfiguracoes, ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import BotaoInstalar from '../ui/BotaoInstalar'
import Campo from '../ui/Campo'
import Icone from '../ui/Icone'
import LogoLocadora from '../ui/LogoLocadora'
import useAvisoAoSair from '../ui/useAvisoAoSair'
import { abrirSecao, erroDasRegrasComCampo, idDoCampoDaRegra, marcarSecao, SECOES_DA_LOCADORA, temMudanca } from '../utils/edicao'
import { chavePixDaConfiguracao, pagamentoDoFormulario } from '../utils/pagamento'
import { reduzirImagem } from '../utils/reduzirImagem'
import {
  descontosDoFormulario,
  descontosParaFormulario,
  OPCOES_COMBUSTIVEL,
  regrasDoFormulario,
  regrasParaFormulario,
} from '../utils/regras'
import {
  CODIGOS_DE_MODO,
  contadorDeRegras,
  erroDoArquivo,
  MAXIMO_REGRAS,
  textoModoAprovacao,
  TIPOS_DE_IMAGEM,
} from '../utils/frota'
import AdicionaisDaLocadora from './AdicionaisDaLocadora'
import ContratoDaLocadora from './ContratoDaLocadora'
import Confirmar from './Confirmar'
import ConfirmarSaida from './ConfirmarSaida'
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

// Seção recolhível nativa (<details>): o topo inteiro (56px) abre e fecha, com teclado e leitor de tela.
// O título fica no topo com id "titulo-<chave>", que as seções de dentro usam no aria-labelledby.
function Secao({ chave, titulo, resumo, aberta, aoAlternar, children }) {
  return (
    <details className="ac-recolhivel" open={aberta} onToggle={(e) => aoAlternar(chave, e.currentTarget.open)}>
      <summary className="ac-recolhivel-topo">
        <span className="ac-recolhivel-texto">
          <h2 className="ac-form-secao" id={'titulo-' + chave}>
            {titulo}
          </h2>
          {resumo && <span className="ac-recolhivel-resumo">{resumo}</span>}
        </span>
        <span className="ac-recolhivel-seta">
          <Icone nome="avancar" tamanho={20} />
        </span>
      </summary>
      <div className="ac-recolhivel-corpo">{children}</div>
    </details>
  )
}

// O que o "Salvar alterações" envia, num objeto só, para comparar com o que está salvo
function fotoDoFormulario(dados, regras, descontos, chavePix) {
  return { dados, regras, descontos, chavePix }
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
  const [regras, setRegras] = useState(() => regrasParaFormulario(configuracoes.regras))
  const [descontos, setDescontos] = useState(() => descontosParaFormulario(configuracoes))
  const [chavePix, setChavePix] = useState(() => chavePixDaConfiguracao(configuracoes))
  const [cores, setCores] = useState([])
  const [erroCores, setErroCores] = useState('')
  const [salvando, setSalvando] = useState(false)
  const [salvo, setSalvo] = useState(false)
  const [erro, setErro] = useState('')
  const [logoOcupado, setLogoOcupado] = useState(false)
  const [erroLogo, setErroLogo] = useState('')
  const [removendoLogo, setRemovendoLogo] = useState(false)
  const [adicionais, setAdicionais] = useState([])
  const [conflito, setConflito] = useState(false) // 409: outra pessoa salvou antes
  const [erroDoCampo, setErroDoCampo] = useState(null) // { campo, id, mensagem } da regra ou desconto com erro
  const focarCampo = useRef(null) // id do campo que recebe o foco depois do redesenho
  const [recarregando, setRecarregando] = useState(false)
  const [abertas, setAbertas] = useState([SECOES_DA_LOCADORA[0]])
  // O que está salvo: começa com o que veio do servidor e muda a cada "Salvar alterações" que dá certo
  const [original, setOriginal] = useState(() => fotoDoFormulario(dados, regras, descontos, chavePix))
  const mudou = temMudanca(original, fotoDoFormulario(dados, regras, descontos, chavePix))
  const saida = useAvisoAoSair(mudou && !salvando && !recarregando)

  // Com a seção do erro já aberta (depois do redesenho), o foco vai ao campo marcado
  useEffect(() => {
    if (!focarCampo.current) return
    const campo = document.getElementById(focarCampo.current)
    focarCampo.current = null
    if (campo) campo.focus()
  })

  // "Recarregar a página" do 409: o aviso de saída já foi desligado neste redesenho, então o navegador não pergunta
  useEffect(() => {
    if (recarregando) window.location.reload()
  }, [recarregando])

  // "Alterações salvas" fica na barra por alguns segundos e some
  useEffect(() => {
    if (!salvo) return undefined
    const relogio = setTimeout(() => setSalvo(false), 4000)
    return () => clearTimeout(relogio)
  }, [salvo])

  function alternarSecao(secao, aberta) {
    setAbertas((atuais) => marcarSecao(atuais, secao, aberta))
  }

  // Campo obrigatório vazio numa seção fechada: abre a seção antes de o navegador levar o foco até ele
  function abrirSecaoDoCampo(evento) {
    const secao = evento.target.closest('details')
    if (secao && !secao.open) secao.open = true
  }

  useEffect(() => {
    let ativo = true
    coresDisponiveis()
      .then((lista) => ativo && setCores(lista))
      .catch((e) => ativo && !ehSessaoVencida(e) && setErroCores(e.message))
    return () => {
      ativo = false
    }
  }, [])

  function alterar(campo, valor) {
    setDados((atual) => ({ ...atual, [campo]: valor }))
    setSalvo(false)
  }

  function alterarRegra(campo, valor) {
    setRegras((atual) => ({ ...atual, [campo]: valor }))
    setSalvo(false)
    setErroDoCampo((atual) => (atual && atual.campo === campo ? null : atual))
  }

  function alterarDesconto(campo, valor) {
    setDescontos((atual) => ({ ...atual, [campo]: valor }))
    setSalvo(false)
    setErroDoCampo((atual) => (atual && atual.campo === campo ? null : atual))
  }

  // Liga o campo de regra ou desconto ao erro dele (id fixo, aria-invalid e aria-describedby pelo Campo)
  function marcaDoCampo(campo) {
    return { id: idDoCampoDaRegra(campo), erro: erroDoCampo && erroDoCampo.campo === campo ? erroDoCampo.mensagem : undefined }
  }

  const corEscolhida = cores.find((c) => c.codigo === dados.cor)
  // O modelo é o padrão do site só enquanto o texto é o mesmo que veio do servidor como padrão
  const modeloPadrao = configuracoes.modeloContratoPadrao && dados.modeloContrato === configuracoes.modeloContrato

  async function salvar(evento) {
    evento.preventDefault()
    const erroRegras = erroDasRegrasComCampo(regras, descontos)
    if (erroRegras) {
      setErro(erroRegras.mensagem)
      setErroDoCampo(erroRegras)
      setConflito(false)
      setSalvo(false)
      setAbertas((atuais) => abrirSecao(atuais, erroRegras.secao))
      focarCampo.current = erroRegras.id
      return
    }
    setSalvando(true)
    setErro('')
    setErroDoCampo(null)
    setConflito(false)
    try {
      const salvas = await salvarConfiguracoes({
        ...dados,
        intervaloEntreAlugueisDias: Number(dados.intervaloEntreAlugueisDias),
        regras: regrasDoFormulario(regras),
        descontos: descontosDoFormulario(descontos),
        pagamento: pagamentoDoFormulario(chavePix),
      })
      atualizarConfiguracoes(salvas)
      const regrasSalvas = regrasParaFormulario(salvas.regras)
      const descontosSalvos = descontosParaFormulario(salvas)
      const chaveSalva = chavePixDaConfiguracao(salvas)
      setRegras(regrasSalvas)
      setDescontos(descontosSalvos)
      setChavePix(chaveSalva)
      setOriginal(fotoDoFormulario(dados, regrasSalvas, descontosSalvos, chaveSalva))
      setSalvo(true)
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setErro(e.message)
      setConflito(e.status === 409)
    } finally {
      setSalvando(false)
    }
  }

  // O logo é enviado na hora, sem esperar o "Salvar": só a imagem muda, o resto do formulário fica como está
  async function trocarLogo(evento) {
    const arquivoEscolhido = evento.target.files[0]
    evento.target.value = ''
    if (!arquivoEscolhido) return
    setErroLogo('')
    setLogoOcupado(true)
    try {
      // O limite de 1 MB vale para o logo já reduzido
      const arquivo = await reduzirImagem(arquivoEscolhido, 'logo')
      const erroLocal = erroDoArquivo(arquivo, 'logo')
      if (erroLocal) {
        setErroLogo(erroLocal)
        return
      }
      const resposta = await enviarLogo(arquivo)
      atualizarConfiguracoes({ ...configuracoes, logoUrl: resposta.logoUrl })
    } catch (e) {
      if (ehSessaoVencida(e)) return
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
      if (ehSessaoVencida(e)) return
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
        <p className="ac-suave ac-texto-sm">Os dados, a cor, o logo, as regras e os adicionais que o cliente vê na vitrine.</p>
        <a className="ac-link ac-link-vitrine" href={'/l/' + configuracoes.slug} target="_blank" rel="noopener noreferrer">
          Ver minha vitrine
        </a>
        <Link className="ac-link ac-link-vitrine" to="/equipe/relatorio">
          Ver o relatório do mês
        </Link>
        <BotaoInstalar className="ac-instalar" />
      </header>

      <form id="form-locadora" className="ac-locadora-form" onSubmit={salvar} onInvalidCapture={abrirSecaoDoCampo}>
        <Secao
          chave="dados"
          titulo="Dados e marca"
          resumo="Nome, contatos, cor e logo. O logo é salvo na hora."
          aberta={abertas.includes('dados')}
          aoAlternar={alternarSecao}
        >
          <PreviaDoTopo nome={dados.nome} logoUrl={configuracoes.logoUrl} tema={corEscolhida && corEscolhida.tema} />

          <section>
            <h3 className="ac-form-secao">Dados da locadora</h3>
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
            <h3 className="ac-form-secao">Cor</h3>
            {erroCores ? (
              <Aviso tom="atencao" icone="alerta" titulo="Não deu para carregar as cores." role="alert">
                {erroCores}
              </Aviso>
            ) : (
              <EscolhaDeCor cores={cores} valor={dados.cor} aoMudar={(codigo) => alterar('cor', codigo)} />
            )}
          </section>

          <section className="ac-logo-secao" aria-labelledby="titulo-logo">
            <h3 className="ac-form-secao" id="titulo-logo">Logo</h3>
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
        </Secao>

        <Secao
          chave="regras"
          titulo="Regras e preços"
          resumo="Aprovação dos pedidos, regras do aluguel, descontos e chave Pix."
          aberta={abertas.includes('regras')}
          aoAlternar={alternarSecao}
        >
          <section>
            <h3 className="ac-form-secao">Aprovação dos pedidos</h3>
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
            <h3 className="ac-form-secao">Regras do aluguel</h3>
            <p className="ac-campo-dica">
              O cliente vê estas regras na página do carro e antes de enviar o pedido. Cada pedido guarda as regras do
              dia em que foi feito: mudar aqui não muda os pedidos que já existem.
            </p>

            <fieldset className="ac-modos">
              <legend className="ac-campo-rotulo">Combustível na devolução</legend>
              {OPCOES_COMBUSTIVEL.map((opcao) => (
                <label className={'ac-modo' + (regras.combustivel === opcao.codigo ? ' ac-modo-escolhido' : '')} key={opcao.codigo}>
                  <input
                    type="radio"
                    name="regraCombustivel"
                    value={opcao.codigo}
                    checked={regras.combustivel === opcao.codigo}
                    onChange={() => alterarRegra('combustivel', opcao.codigo)}
                  />
                  <span>{opcao.nome}</span>
                </label>
              ))}
            </fieldset>

            <fieldset className="ac-modos">
              <legend className="ac-campo-rotulo">Quilometragem</legend>
              <label className={'ac-modo' + (regras.kmLivre ? ' ac-modo-escolhido' : '')}>
                <input type="radio" name="kmLivre" value="livre" checked={regras.kmLivre} onChange={() => alterarRegra('kmLivre', true)} />
                <span>Livre</span>
              </label>
              <label className={'ac-modo' + (!regras.kmLivre ? ' ac-modo-escolhido' : '')}>
                <input type="radio" name="kmLivre" value="limite" checked={!regras.kmLivre} onChange={() => alterarRegra('kmLivre', false)} />
                <span>Com limite por dia</span>
              </label>
            </fieldset>
            {!regras.kmLivre && (
              <div className="ac-form-grade">
                <Campo
                  rotulo="Limite por dia (km)"
                  type="number"
                  inputMode="numeric"
                  min="50"
                  max="2000"
                  step="1"
                  value={regras.kmLimiteDia}
                  {...marcaDoCampo('kmLimiteDia')}
                  onChange={(e) => alterarRegra('kmLimiteDia', e.target.value)}
                  dica="De 50 a 2000 km."
                  required
                />
                <Campo
                  rotulo="Valor por km excedente (R$)"
                  type="number"
                  inputMode="decimal"
                  min="0"
                  step="0.01"
                  value={regras.valorKmExcedente}
                  {...marcaDoCampo('valorKmExcedente')}
                  onChange={(e) => alterarRegra('valorKmExcedente', e.target.value)}
                  required
                />
              </div>
            )}

            <div className="ac-form-grade">
              <Campo
                rotulo="Franquia do seguro (R$)"
                type="number"
                inputMode="decimal"
                min="0"
                step="0.01"
                value={regras.franquiaSeguro}
                {...marcaDoCampo('franquiaSeguro')}
                onChange={(e) => alterarRegra('franquiaSeguro', e.target.value)}
                dica="Deixe em branco se não houver."
              />
              <Campo
                rotulo="Taxa por hora de atraso (R$)"
                type="number"
                inputMode="decimal"
                min="0"
                step="0.01"
                value={regras.taxaAtrasoHora}
                {...marcaDoCampo('taxaAtrasoHora')}
                onChange={(e) => alterarRegra('taxaAtrasoHora', e.target.value)}
                dica="Deixe em branco se não houver."
              />
            </div>

            <Campo
              como="textarea"
              rotulo="Outras regras que o cliente vê antes de pedir"
              value={dados.regrasAluguel}
              onChange={(e) => alterar('regrasAluguel', e.target.value)}
              maxLength={MAXIMO_REGRAS}
              rows={6}
              dica={contadorDeRegras(dados.regrasAluguel)}
            />
          </section>

          <section>
            <h3 className="ac-form-secao">Desconto para aluguel longo</h3>
            <p className="ac-campo-dica">
              Opcional, de 0 a 50%. Vale o maior desconto que se aplica ao pedido. Deixe em branco para não dar desconto.
              Os pedidos já feitos não mudam.
            </p>
            <div className="ac-form-grade">
              <Campo
                rotulo="A partir de 7 diárias (%)"
                type="number"
                inputMode="numeric"
                min="0"
                max="50"
                step="1"
                value={descontos.semana}
                {...marcaDoCampo('semana')}
                onChange={(e) => alterarDesconto('semana', e.target.value)}
                dica="Deixe em branco se não houver."
              />
              <Campo
                rotulo="A partir de 30 diárias (%)"
                type="number"
                inputMode="numeric"
                min="0"
                max="50"
                step="1"
                value={descontos.mes}
                {...marcaDoCampo('mes')}
                onChange={(e) => alterarDesconto('mes', e.target.value)}
                dica="Deixe em branco se não houver."
              />
            </div>
          </section>

          <section>
            <h3 className="ac-form-secao">Chave Pix</h3>
            <p className="ac-campo-dica">
              Opcional. O cliente vê a chave, com o botão de copiar, quando o pedido está aprovado e ainda não foi pago.
              O site não processa pagamento: você marca o pedido como pago na tela Pedidos. Deixe em branco para não mostrar chave.
            </p>
            <Campo
              rotulo="Chave Pix"
              value={chavePix}
              onChange={(e) => {
                setChavePix(e.target.value)
                setSalvo(false)
              }}
              maxLength={120}
              autoComplete="off"
              dica="CPF, CNPJ, e-mail, celular ou chave aleatória. Até 120 caracteres."
            />
          </section>
        </Secao>

        <Secao
          chave="contrato"
          titulo="Contrato"
          resumo="O contrato que o cliente assina pelo site."
          aberta={abertas.includes('contrato')}
          aoAlternar={alternarSecao}
        >
          <ContratoDaLocadora
            exigir={dados.exigirContrato}
            modelo={dados.modeloContrato}
            padrao={modeloPadrao}
            adicionais={adicionais}
            aoMudar={alterar}
            semTitulo
          />
        </Secao>
      </form>

      <Secao
        chave="adicionais"
        titulo="Adicionais"
        resumo="Cadeirinha, motorista extra, entrega… Cada adicional é salvo na hora."
        aberta={abertas.includes('adicionais')}
        aoAlternar={alternarSecao}
      >
        <AdicionaisDaLocadora aoMudarLista={setAdicionais} semTitulo />
      </Secao>

      <p className="ac-so-leitor" role="status">
        {salvo ? 'Alterações salvas' : ''}
      </p>

      {/* Só aparece com mudança não salva (ou logo depois de salvar); fica no fim da página, acima das abas */}
      {(mudou || salvando || salvo) && (
        <div className="ac-barra-salvar">
          {erro && (
            <Aviso tom="atencao" icone="alerta" titulo="Não deu para salvar." role="alert" className="ac-barra-salvar-aviso">
              {erro}
              {conflito && (
                <Botao variante="secundario" className="ac-botao-compacto" onClick={() => setRecarregando(true)}>
                  Recarregar a página
                </Botao>
              )}
            </Aviso>
          )}
          <p className="ac-barra-salvar-texto">
            {mudou ? (
              'Há alterações não salvas.'
            ) : (
              <>
                <Icone nome="check" tamanho={18} />
                Alterações salvas
              </>
            )}
          </p>
          {mudou && (
            <Botao type="submit" form="form-locadora" disabled={salvando}>
              {salvando ? 'Salvando…' : 'Salvar alterações'}
            </Botao>
          )}
        </div>
      )}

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

      <ConfirmarSaida saida={saida} texto="O que você mudou na configuração da locadora e não salvou vai ser perdido." />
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
