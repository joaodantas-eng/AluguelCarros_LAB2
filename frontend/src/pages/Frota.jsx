import { useEffect, useState } from 'react'
import { Link, useOutletContext } from 'react-router-dom'
import {
  automoveisDaLocadora,
  criarAutomovel,
  atualizarAutomovel,
  excluirAutomovel,
  reativarAutomovel,
  ehSessaoVencida,
} from '../services/api'
import FormAutomovel from '../components/FormAutomovel'
import Confirmar from '../equipe/Confirmar'
import Paginacao from '../equipe/Paginacao'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import FotoCarroEquipe from '../ui/FotoCarroEquipe'
import Icone from '../ui/Icone'
import NumeroFrota from '../ui/NumeroFrota'
import { formatarPreco } from '../utils/dinheiro'
import { etiquetasDoCarro } from '../utils/manutencao'

function nomeDoCarro(carro) {
  return carro.marca + ' ' + carro.modelo + ' ' + carro.ano
}

// A equipe cadastra e cuida dos carros da locadora
function Frota() {
  const { sessao, configuracoes } = useOutletContext()
  const [carga, setCarga] = useState({ chave: null, carros: [], pagina: null })
  const [numeroPagina, setNumeroPagina] = useState(0)
  const [recarregar, setRecarregar] = useState(0)
  const [editando, setEditando] = useState(null) // null = lista, {} = novo, carro = edição
  const [aviso, setAviso] = useState(null) // { tom: 'ok' | 'atencao', titulo, texto }
  const [excluindo, setExcluindo] = useState(null) // carro com a confirmação aberta
  const [ocupado, setOcupado] = useState(false)

  const ehDono = sessao.perfil === 'DONO'
  const chave = numeroPagina + '-' + recarregar

  useEffect(() => {
    let ativo = true
    automoveisDaLocadora(numeroPagina)
      .then((resposta) => ativo && setCarga({ chave, carros: resposta.content, pagina: resposta.page }))
      .catch((e) => {
        if (!ativo || ehSessaoVencida(e)) return
        setCarga({ chave, carros: [], pagina: null })
        setAviso({ tom: 'atencao', titulo: 'Não deu para carregar a frota.', texto: e.message })
      })
    return () => {
      ativo = false
    }
  }, [numeroPagina, chave])

  async function salvar(dados) {
    const novo = !editando.id
    if (novo) {
      // O carro novo continua aberto, agora salvo, para já receber as fotos
      const criado = await criarAutomovel(dados)
      setEditando(criado)
      setAviso({ tom: 'ok', titulo: 'Carro cadastrado.', texto: 'Agora você pode enviar as fotos dele.' })
    } else {
      await atualizarAutomovel(editando.id, dados)
      setEditando(null)
      setAviso({ tom: 'ok', titulo: 'Carro atualizado.' })
    }
    setRecarregar((n) => n + 1)
  }

  async function excluir() {
    setOcupado(true)
    setAviso(null)
    try {
      const desativado = await excluirAutomovel(excluindo.id)
      setAviso(
        desativado
          ? {
              tom: 'ok',
              titulo: 'Este carro já teve pedidos ou multas, então foi desativado e não aparece mais na vitrine.',
              texto: 'Os pedidos dele que estavam em análise ou aprovados foram cancelados.',
            }
          : { tom: 'ok', titulo: 'Carro excluído.' },
      )
      setRecarregar((n) => n + 1)
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setAviso({ tom: 'atencao', titulo: 'Não deu para excluir o carro.', texto: e.message })
    } finally {
      setOcupado(false)
      setExcluindo(null)
    }
  }

  async function reativar(carro) {
    setOcupado(true)
    setAviso(null)
    try {
      await reativarAutomovel(carro.id)
      setAviso({ tom: 'ok', titulo: nomeDoCarro(carro) + ' voltou para a vitrine.' })
      setRecarregar((n) => n + 1)
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setAviso({ tom: 'atencao', titulo: 'Não deu para reativar o carro.', texto: e.message })
    } finally {
      setOcupado(false)
    }
  }

  function abrirForm(carro) {
    setAviso(null)
    setEditando(carro)
  }

  function fecharForm() {
    setEditando(null)
    setRecarregar((n) => n + 1) // as fotos podem ter mudado: a lista busca de novo
  }

  const carregando = carga.chave !== chave
  const { carros, pagina } = carga

  return (
    <main className="ac-equipe-pagina">
      <header className="ac-equipe-cabecalho">
        <h1 className="ac-titulo">{editando ? (editando.id ? 'Editar carro' : 'Cadastrar carro') : 'Frota'}</h1>
        <p className="ac-suave ac-texto-sm">
          {editando ? 'Os dados e as fotos do carro.' : 'Os carros da sua locadora.'}
        </p>
        {!editando && (
          <Link className="ac-link ac-link-vitrine" to="/equipe/agenda">
            Ver a agenda da frota
          </Link>
        )}
      </header>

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

      {editando ? (
        <FormAutomovel
          key={editando.id || 'novo'}
          valoresIniciais={editando.id ? editando : null}
          ehDono={ehDono}
          modoAprovacao={configuracoes && configuracoes.modoAprovacao}
          textoBotao={editando.id ? 'Salvar alterações' : 'Cadastrar carro'}
          onSalvar={salvar}
          onCancelar={fecharForm}
        />
      ) : (
        <>
          <div className="ac-equipe-acoes">
            <Botao onClick={() => abrirForm({})}>
              <Icone nome="mais" tamanho={18} />
              Cadastrar carro
            </Botao>
          </div>

          {!carregando && carros.length === 0 && <div className="ac-vazio">Nenhum carro cadastrado.</div>}

          <ul className="ac-frota" aria-busy={carregando}>
            {carros.map((carro) => (
              <li className={'ac-frota-item' + (carro.ativo ? '' : ' ac-frota-desativado')} key={carro.id}>
                <div className="ac-frota-capa">
                  <FotoCarroEquipe
                    automovelId={carro.id}
                    fotoId={carro.fotos && carro.fotos[0] ? carro.fotos[0].id : null}
                    categoria={carro.categoria}
                    nome={nomeDoCarro(carro)}
                    aviso={false}
                  />
                </div>
                <div className="ac-frota-texto">
                  <div className="ac-frota-linha">
                    <NumeroFrota numero={carro.numeroFrota} categoria={carro.categoria} />
                    {!carro.ativo && (
                      <span className="ac-aluguel-status ac-aluguel-status-espera">
                        <Icone nome="alerta" tamanho={16} />
                        Desativado
                      </span>
                    )}
                    {etiquetasDoCarro(carro).map((etiqueta) => (
                      <span
                        key={etiqueta.chave}
                        className={
                          'ac-aluguel-status ' +
                          (etiqueta.chave === 'multa' ? 'ac-aluguel-status-erro' : 'ac-aluguel-status-espera')
                        }
                        title={etiqueta.rotulo}
                      >
                        <Icone nome={etiqueta.icone} tamanho={16} />
                        {etiqueta.texto}
                        <span className="ac-so-leitor">{': ' + etiqueta.rotulo}</span>
                      </span>
                    ))}
                  </div>
                  <b className="ac-frota-nome">{nomeDoCarro(carro)}</b>
                  <span className="ac-frota-dados">
                    {carro.placa} · {carro.cor} · <b>{formatarPreco(carro.valorDiaria)}</b>/dia
                  </span>
                </div>
                <div className="ac-frota-acoes">
                  <Botao variante="secundario" className="ac-botao-compacto" onClick={() => abrirForm(carro)}>
                    Editar
                  </Botao>
                  {ehDono && !carro.ativo && (
                    <Botao className="ac-botao-compacto" disabled={ocupado} onClick={() => reativar(carro)}>
                      Reativar
                    </Botao>
                  )}
                  {carro.ativo && (
                    <Botao variante="perigo" className="ac-botao-compacto" onClick={() => setExcluindo(carro)}>
                      Excluir
                    </Botao>
                  )}
                </div>
              </li>
            ))}
          </ul>

          <Paginacao pagina={pagina} aoMudar={setNumeroPagina} />
        </>
      )}

      {excluindo && (
        <Confirmar
          titulo={'Excluir ' + nomeDoCarro(excluindo) + ' (frota ' + excluindo.numeroFrota + ')?'}
          texto="Sem pedidos nem multas, o carro é excluído de vez. Se já teve pedidos ou multas, ele é só desativado e sai da vitrine, e os pedidos dele em análise ou aprovados são cancelados."
          rotulo="Excluir"
          rotuloOcupado="Excluindo…"
          ocupado={ocupado}
          aoConfirmar={excluir}
          aoFechar={() => setExcluindo(null)}
        />
      )}
    </main>
  )
}

export default Frota
