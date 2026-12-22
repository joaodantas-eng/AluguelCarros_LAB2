import { useState } from 'react'
import Confirmar from '../equipe/Confirmar'
import { gerarSenhaDoDono, locadorasDaPlataforma, mudarAtivoDaLocadora } from '../services/plataforma'
import Aviso from '../ui/Aviso'
import AvisoFalhaCarga from '../ui/AvisoFalhaCarga'
import Botao from '../ui/Botao'
import Icone from '../ui/Icone'
import { BarraInterna } from '../ui/TopoLocadora'
import useCarga from '../ui/useCarga'
import { formatarCnpj } from '../utils/plataforma'
import AcessoDoDono from './AcessoDoDono'
import NovaLocadora from './NovaLocadora'

// As locadoras cadastradas (desativar, reativar, senha nova para o dono) e o cadastro de uma nova.
function PainelPlataforma({ aoSair, aoVencer }) {
  const carga = useCarga(locadorasDaPlataforma, [], { aoFalhar: sessaoVenceu })
  const [aviso, setAviso] = useState(null) // { tom, titulo, texto }
  const [confirmando, setConfirmando] = useState(null) // { locadora, tipo: 'ativo' | 'senha' }
  const [ocupado, setOcupado] = useState(false)
  // Senhas provisórias geradas nesta visita ({ [id]: senha }): só na memória, somem ao sair da tela
  const [senhas, setSenhas] = useState({})
  const locadoras = carga.dados || []

  // Token vencido ou servidor reiniciado: volta à entrada. Devolve true quando já tratou o erro.
  function sessaoVenceu(erro) {
    if (erro.status !== 401 && erro.status !== 403) return false
    aoVencer()
    return true
  }

  function trocar(locadora) {
    carga.mudarDados((lista) => (lista || []).map((l) => (l.id === locadora.id ? locadora : l)))
  }

  function aoCadastrar({ locadora, senha }) {
    carga.mudarDados((lista) => [locadora, ...(lista || [])])
    setSenhas((atual) => ({ ...atual, [locadora.id]: senha }))
    setAviso({ tom: 'ok', titulo: locadora.nome + ' foi cadastrada e já está no ar.', texto: 'Mande o acesso para o dono agora: a senha não aparece de novo.' })
    window.scrollTo(0, 0)
  }

  async function confirmar() {
    const { locadora, tipo } = confirmando
    setAviso(null)
    setOcupado(true)
    try {
      if (tipo === 'senha') {
        const { senha } = await gerarSenhaDoDono(locadora.id)
        setSenhas((atual) => ({ ...atual, [locadora.id]: senha }))
      } else {
        const atualizada = await mudarAtivoDaLocadora(locadora.id, !locadora.ativa)
        trocar(atualizada)
        setAviso({ tom: 'ok', titulo: locadora.nome + (atualizada.ativa ? ' foi reativada.' : ' foi desativada.') })
      }
    } catch (e) {
      if (!sessaoVenceu(e)) setAviso({ tom: 'atencao', titulo: 'Não deu certo.', texto: e.message })
    } finally {
      setOcupado(false)
      setConfirmando(null)
    }
  }

  return (
    <>
      <BarraInterna
        titulo="Plataforma AlugaCar"
        subtitulo="Locadoras cadastradas"
        acao={
          <Botao variante="fantasma" onClick={aoSair}>
            Sair
          </Botao>
        }
      />
      <main className="ac-equipe-pagina ac-plataforma">
        <header className="ac-equipe-cabecalho">
          <h1 className="ac-titulo">Locadoras</h1>
          <p className="ac-suave ac-texto-sm">Cada locadora tem o próprio site, a própria equipe e os próprios clientes.</p>
        </header>

        {aviso && (
          <Aviso
            tom={aviso.tom}
            icone={aviso.tom === 'ok' ? 'check' : 'alerta'}
            titulo={aviso.titulo}
            role={aviso.tom === 'ok' ? 'status' : 'alert'}
          >
            {aviso.texto}
          </Aviso>
        )}
        {carga.erro && <AvisoFalhaCarga oque="as locadoras" aoTentarDeNovo={carga.recarregar} />}
        {!carga.carregando && !carga.erro && locadoras.length === 0 && <p className="ac-suave">Nenhuma locadora ainda. Cadastre a primeira aqui embaixo.</p>}

        <ul className="ac-clientes" aria-busy={carga.carregando}>
          {locadoras.map((locadora) => (
            <li className="ac-cliente" key={locadora.id}>
              <div className="ac-cliente-nome">
                <b>{locadora.nome}</b>
                <span className="ac-sem-quebra">CNPJ {formatarCnpj(locadora.cnpj)}</span>
              </div>
              <p className="ac-cliente-dados">
                <a className="ac-link" href={'/l/' + locadora.slug} target="_blank" rel="noopener noreferrer">
                  /l/{locadora.slug}
                </a>
                <span className="ac-plataforma-dono">
                  {locadora.donoNome ? locadora.donoNome + ' · ' + locadora.donoEmail : 'Sem dono cadastrado'}
                </span>
              </p>
              <span className={'ac-cliente-situacao ac-aluguel-status ac-aluguel-status-' + (locadora.ativa ? 'ok' : 'espera')}>
                <Icone nome={locadora.ativa ? 'check' : 'alerta'} tamanho={16} />
                {locadora.ativa ? 'No ar' : 'Desativada'}
              </span>
              <div className="ac-cliente-acoes">
                <Botao
                  variante={locadora.ativa ? 'perigo' : 'secundario'}
                  className="ac-botao-compacto"
                  aria-label={(locadora.ativa ? 'Desativar ' : 'Reativar ') + locadora.nome}
                  disabled={ocupado}
                  onClick={() => setConfirmando({ locadora, tipo: 'ativo' })}
                >
                  {locadora.ativa ? 'Desativar' : 'Reativar'}
                </Botao>
                {locadora.donoNome && (
                  <Botao
                    variante="secundario"
                    className="ac-botao-compacto"
                    aria-label={'Nova senha do dono de ' + locadora.nome}
                    disabled={ocupado}
                    onClick={() => setConfirmando({ locadora, tipo: 'senha' })}
                  >
                    Nova senha do dono
                  </Botao>
                )}
              </div>
              {senhas[locadora.id] && (
                <AcessoDoDono locadora={locadora} senha={senhas[locadora.id]} />
              )}
            </li>
          ))}
        </ul>

        <NovaLocadora aoCadastrar={aoCadastrar} aoFalhar={sessaoVenceu} />
      </main>

      {confirmando && confirmando.tipo === 'ativo' && (
        <Confirmar
          titulo={(confirmando.locadora.ativa ? 'Desativar ' : 'Reativar ') + confirmando.locadora.nome + '?'}
          texto={
            confirmando.locadora.ativa
              ? 'O site dela sai do ar e a equipe e os clientes não conseguem mais entrar, mesmo com aluguel em andamento. Nada é apagado, e você pode reativar depois.'
              : 'O site volta ao ar com tudo como estava.'
          }
          rotulo={confirmando.locadora.ativa ? 'Desativar' : 'Reativar'}
          rotuloOcupado={confirmando.locadora.ativa ? 'Desativando…' : 'Reativando…'}
          perigo={confirmando.locadora.ativa}
          ocupado={ocupado}
          aoConfirmar={confirmar}
          aoFechar={() => setConfirmando(null)}
        />
      )}
      {confirmando && confirmando.tipo === 'senha' && (
        <Confirmar
          titulo={'Gerar senha nova para ' + confirmando.locadora.donoNome + '?'}
          texto="A senha atual do dono deixa de valer e ele sai dos aparelhos em que estava logado."
          rotulo="Gerar senha"
          rotuloOcupado="Gerando…"
          perigo={false}
          ocupado={ocupado}
          aoConfirmar={confirmar}
          aoFechar={() => setConfirmando(null)}
        />
      )}
    </>
  )
}

export default PainelPlataforma
