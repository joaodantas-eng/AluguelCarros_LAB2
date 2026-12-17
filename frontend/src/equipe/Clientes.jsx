import { useState } from 'react'
import { useOutletContext } from 'react-router-dom'
import { clientesDaLocadora, gerarSenhaProvisoria, mudarSituacaoCliente, ehSessaoVencida } from '../services/api'
import Confirmar from './Confirmar'
import Paginacao from './Paginacao'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import { Busca } from '../ui/Campo'
import Chip, { Chips } from '../ui/Chip'
import Icone from '../ui/Icone'
import useCarga from '../ui/useCarga'
import useValorAtrasado from '../ui/useValorAtrasado'
import { botaoDeSituacao, situacaoDoCliente, textoBloqueio } from '../utils/equipe'
import { formatarCelular } from '../utils/formatar'
import { ocultarCpf } from '../utils/pedido'
import { primeiroNome } from '../utils/vitrine'
import { linkWhatsApp, mensagemSenhaProvisoria } from '../utils/whatsapp'

// valor da situação, texto do chip (o filtro é feito no servidor)
const FILTROS = [
  ['', 'Todos'],
  ['AGUARDANDO', 'Aguardando'],
  ['APROVADO', 'Aprovados'],
  ['BLOQUEADO', 'Bloqueados'],
]

// A equipe consulta os clientes da locadora, aprova os novos e bloqueia quem não pode mais pedir
function Clientes() {
  const { configuracoes } = useOutletContext()
  const [numeroPagina, setNumeroPagina] = useState(0)
  const [filtro, setFiltro] = useState('')
  const [textoBusca, setTextoBusca] = useState('')
  // Nome, CPF ou celular: vai ao servidor quando a pessoa para de digitar (300 ms) ou aperta Enter
  const [busca, definirBusca] = useValorAtrasado(textoBusca.trim())
  // Filtro ou busca nova começa da primeira página
  const [consultaVista, setConsultaVista] = useState(filtro + '|' + busca)
  if (consultaVista !== filtro + '|' + busca) {
    setConsultaVista(filtro + '|' + busca)
    setNumeroPagina(0)
  }
  const [aviso, setAviso] = useState(null) // { tom: 'ok' | 'atencao', titulo, texto }
  const [bloqueando, setBloqueando] = useState(null) // cliente com a confirmação aberta
  const [desbloqueando, setDesbloqueando] = useState(null) // cliente com a confirmação de desbloqueio aberta
  const [gerandoSenha, setGerandoSenha] = useState(null) // cliente com a confirmação da senha provisória aberta
  // Senhas provisórias geradas nesta visita ({ [clienteId]: senha }): só na memória da tela, somem ao sair dela
  const [senhas, setSenhas] = useState({})
  const [ocupado, setOcupado] = useState(false)

  const { dados, carregando, mudarDados } = useCarga(() => clientesDaLocadora(numeroPagina, filtro, busca), [numeroPagina, filtro, busca], {
    aoFalhar: (e) => setAviso({ tom: 'atencao', titulo: 'Não deu para carregar os clientes.', texto: e.message }),
  })

  async function mudarSituacao(cliente, situacao) {
    setAviso(null)
    setOcupado(true)
    try {
      const atualizado = await mudarSituacaoCliente(cliente.id, situacao)
      mudarDados((atual) => atual && { ...atual, content: atual.content.map((c) => (c.id === cliente.id ? atualizado : c)) })
      setAviso({
        tom: 'ok',
        titulo:
          situacao === 'BLOQUEADO'
            ? cliente.nome + ' foi bloqueado.'
            : cliente.situacao === 'BLOQUEADO'
              ? cliente.nome + ' foi desbloqueado.'
              : cliente.nome + ' foi aprovado.',
      })
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setAviso({ tom: 'atencao', titulo: 'Não deu para mudar a situação.', texto: e.message })
    } finally {
      setOcupado(false)
      setBloqueando(null)
      setDesbloqueando(null)
    }
  }

  async function gerarSenha(cliente) {
    setAviso(null)
    setOcupado(true)
    try {
      const { senha } = await gerarSenhaProvisoria(cliente.id)
      setSenhas((atual) => ({ ...atual, [cliente.id]: senha }))
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setAviso({ tom: 'atencao', titulo: 'Não deu para gerar a senha provisória.', texto: e.message })
    } finally {
      setOcupado(false)
      setGerandoSenha(null)
    }
  }

  const clientes = dados ? dados.content : []
  const pagina = dados ? dados.page : null
  const nomeLocadora = configuracoes ? configuracoes.nome : 'locadora'

  return (
    <main className="ac-equipe-pagina">
      <header className="ac-equipe-cabecalho">
        <h1 className="ac-titulo">Clientes</h1>
        <p className="ac-suave ac-texto-sm">Quem já se cadastrou na sua locadora. Aprove os novos e bloqueie quem não pode mais pedir.</p>
      </header>

      <form
        className="ac-pedidos-busca"
        role="search"
        onSubmit={(evento) => {
          evento.preventDefault()
          definirBusca(textoBusca.trim())
        }}
      >
        <Busca
          rotulo="Buscar cliente pelo nome, CPF ou celular"
          placeholder="Nome, CPF ou celular"
          value={textoBusca}
          onChange={(e) => setTextoBusca(e.target.value)}
          enterKeyHint="search"
        />
      </form>

      <Chips rotulo="Filtrar por situação" className="ac-equipe-filtros">
        {FILTROS.map(([valor, texto]) => (
          <Chip key={valor || 'todos'} selecionado={filtro === valor} onClick={() => setFiltro(valor)}>
            {texto}
          </Chip>
        ))}
      </Chips>

      {aviso && (
        <Aviso
          tom={aviso.tom}
          icone={aviso.tom === 'ok' ? 'check' : 'alerta'}
          titulo={aviso.titulo}
          role={aviso.tom === 'ok' ? 'status' : 'alert'}
          className="ac-equipe-aviso"
        >
          {aviso.texto}
        </Aviso>
      )}

      {!carregando && clientes.length === 0 && (
        <div className="ac-vazio">
          {busca ? 'Nenhum cliente encontrado nesta busca.' : filtro ? 'Nenhum cliente nesta situação.' : 'Nenhum cliente cadastrado.'}
        </div>
      )}

      <ul className="ac-clientes" aria-busy={carregando}>
        {clientes.map((cliente) => {
          const situacao = situacaoDoCliente(cliente.situacao)
          const botao = botaoDeSituacao(cliente)
          const recado = 'Olá, ' + primeiroNome(cliente.nome) + '! Aqui é da ' + nomeLocadora + '.'
          const senha = senhas[cliente.id]
          return (
            <li className="ac-cliente" key={cliente.id}>
              <div className="ac-cliente-nome">
                <b>{cliente.nome}</b>
                <span>
                  {cliente.quantidadePedidos} {cliente.quantidadePedidos === 1 ? 'pedido' : 'pedidos'}
                </span>
              </div>
              <p className="ac-cliente-dados">
                <span className="ac-sem-quebra">CPF {ocultarCpf(cliente.cpf)}</span>
                <a
                  className="ac-link ac-sem-quebra"
                  href={linkWhatsApp(cliente.celular, recado)}
                  target="_blank"
                  rel="noopener noreferrer"
                >
                  <Icone nome="whatsapp" tamanho={16} />
                  {formatarCelular(cliente.celular)}
                </a>
              </p>
              <span className={'ac-cliente-situacao ac-aluguel-status ac-aluguel-status-' + situacao.tom}>
                <Icone nome={situacao.icone} tamanho={16} />
                {situacao.texto}
              </span>
              <div className="ac-cliente-acoes">
                {botao && (
                  <Botao
                    className="ac-botao-compacto"
                    disabled={ocupado}
                    onClick={() =>
                      botao.confirmacao ? setDesbloqueando(cliente) : mudarSituacao(cliente, 'APROVADO')
                    }
                  >
                    {botao.rotulo}
                  </Botao>
                )}
                {cliente.situacao !== 'BLOQUEADO' && (
                  <Botao
                    variante="perigo"
                    className="ac-botao-compacto"
                    disabled={ocupado}
                    onClick={() => setBloqueando(cliente)}
                  >
                    Bloquear
                  </Botao>
                )}
                <Botao
                  variante="secundario"
                  className="ac-botao-compacto"
                  disabled={ocupado}
                  onClick={() => setGerandoSenha(cliente)}
                >
                  Gerar senha provisória
                </Botao>
              </div>
              {senha && (
                <Aviso
                  icone="cadeado"
                  className="ac-cliente-senha"
                  role="status"
                  titulo={
                    <>
                      Senha provisória: <span className="ac-senha-provisoria">{senha}</span>
                    </>
                  }
                >
                  <p>Ela aparece só agora. Mande para o cliente; ele entra com ela e troca em Meu perfil.</p>
                  {cliente.celular && (
                    <Botao
                      como="a"
                      variante="secundario"
                      className="ac-botao-compacto ac-cliente-senha-botao"
                      href={linkWhatsApp(cliente.celular, mensagemSenhaProvisoria(cliente, { nome: nomeLocadora }, senha))}
                      target="_blank"
                      rel="noopener noreferrer"
                    >
                      <Icone nome="whatsapp" tamanho={18} />
                      Mandar pelo WhatsApp
                    </Botao>
                  )}
                </Aviso>
              )}
            </li>
          )
        })}
      </ul>

      <Paginacao pagina={pagina} aoMudar={setNumeroPagina} />

      {bloqueando && (
        <Confirmar
          titulo={textoBloqueio(bloqueando.nome)}
          rotulo="Bloquear"
          rotuloOcupado="Bloqueando…"
          ocupado={ocupado}
          aoConfirmar={() => mudarSituacao(bloqueando, 'BLOQUEADO')}
          aoFechar={() => setBloqueando(null)}
        />
      )}

      {desbloqueando && (
        <Confirmar
          titulo={botaoDeSituacao(desbloqueando)?.confirmacao || 'Desbloquear ' + desbloqueando.nome + '?'}
          texto="Ele volta a ser aprovado e pode fazer pedidos de novo."
          rotulo="Desbloquear"
          rotuloOcupado="Desbloqueando…"
          perigo={false}
          ocupado={ocupado}
          aoConfirmar={() => mudarSituacao(desbloqueando, 'APROVADO')}
          aoFechar={() => setDesbloqueando(null)}
        />
      )}

      {gerandoSenha && (
        <Confirmar
          titulo={'Gerar senha provisória para ' + gerandoSenha.nome + '?'}
          texto="A senha atual deixa de valer e o cliente sai dos aparelhos em que estava logado. Depois, mande a nova pelo WhatsApp."
          rotulo="Gerar senha"
          rotuloOcupado="Gerando…"
          perigo={false}
          ocupado={ocupado}
          aoConfirmar={() => gerarSenha(gerandoSenha)}
          aoFechar={() => setGerandoSenha(null)}
        />
      )}
    </main>
  )
}

export default Clientes
