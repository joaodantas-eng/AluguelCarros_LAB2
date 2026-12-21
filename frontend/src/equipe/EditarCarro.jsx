import { useState } from 'react'
import { Link, useLocation, useNavigate, useOutletContext, useParams } from 'react-router-dom'
import { atualizarAutomovel, automovelDaLocadora, criarAutomovel, ehSessaoVencida, excluirAutomovel } from '../services/api'
import FormAutomovel from '../components/FormAutomovel'
import Confirmar from './Confirmar'
import Aviso from '../ui/Aviso'
import AvisoFalhaCarga from '../ui/AvisoFalhaCarga'
import Carregando from '../ui/Carregando'
import useCarga from '../ui/useCarga'
import { carroDaRota } from '../utils/edicao'
import { rotuloDaFrota } from '../utils/frota'

function nomeDoCarro(carro) {
  return carro.marca + ' ' + carro.modelo + ' ' + carro.ano
}

// /equipe/frota/novo e /equipe/frota/:id: o carro tem endereço próprio, e o voltar do navegador volta à lista.
// O endereço de volta (a lista na página em que estava) vem no state de quem abriu; sem ele, a lista do começo.
function Edicao() {
  const { sessao, configuracoes } = useOutletContext()
  const { id: parametro } = useParams()
  const rota = carroDaRota(parametro)
  const navigate = useNavigate()
  const { state } = useLocation()
  const volta = (state && state.volta) || '/equipe/frota'
  const [aviso, setAviso] = useState((state && state.aviso) || null) // { tom, titulo, texto }
  const [naoEncontrado, setNaoEncontrado] = useState(false)
  const [excluindo, setExcluindo] = useState(false)
  const [ocupado, setOcupado] = useState(false)

  const ehDono = sessao.perfil === 'DONO'
  const { dados, erro, recarregar } = useCarga(() => (rota.id ? automovelDaLocadora(rota.id) : null), [rota.id], {
    aoFalhar: (e) => setNaoEncontrado(e.status === 404),
  })
  // Logo depois de cadastrar, o carro criado vem junto no state e aparece sem esperar a busca
  const carro = dados || (state && state.carro && state.carro.id === rota.id ? state.carro : null)

  function voltar(avisoDaLista) {
    navigate(volta, { replace: true, state: avisoDaLista ? { aviso: avisoDaLista } : null })
  }

  async function salvar(corpo) {
    if (rota.novo) {
      // O carro novo continua aberto, agora salvo e no endereço dele, para já receber as fotos
      const criado = await criarAutomovel(corpo)
      navigate('/equipe/frota/' + criado.id, {
        replace: true,
        state: {
          volta,
          carro: criado,
          aviso: { tom: 'ok', titulo: 'Carro cadastrado.', texto: 'Agora você pode enviar as fotos dele.' },
        },
      })
    } else {
      await atualizarAutomovel(rota.id, corpo)
      voltar({ tom: 'ok', titulo: 'Carro atualizado.' })
    }
  }

  async function excluir() {
    setOcupado(true)
    setAviso(null)
    try {
      const desativado = await excluirAutomovel(carro.id)
      voltar(
        desativado
          ? {
              tom: 'ok',
              titulo: 'Este carro já teve pedidos ou multas, então foi desativado e não aparece mais na vitrine.',
              texto: 'Os pedidos dele que estavam em análise ou aprovados foram cancelados.',
            }
          : { tom: 'ok', titulo: 'Carro excluído.' },
      )
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setAviso({ tom: 'atencao', titulo: 'Não deu para excluir o carro.', texto: e.message })
      setOcupado(false)
      setExcluindo(false)
    }
  }

  const semCarro = !rota.valido || naoEncontrado
  const titulo = semCarro ? 'Frota' : rota.novo ? 'Cadastrar carro' : 'Editar carro'

  return (
    <main className="ac-equipe-pagina">
      <header className="ac-equipe-cabecalho">
        <h1 className="ac-titulo">{titulo}</h1>
        {!semCarro && <p className="ac-suave ac-texto-sm">Os dados e as fotos do carro.</p>}
      </header>

      {semCarro && (
        <Aviso tom="atencao" icone="alerta" titulo="Carro não encontrado." role="alert">
          <Link className="ac-link" to="/equipe/frota">
            Ver a frota
          </Link>
        </Aviso>
      )}

      {!semCarro && aviso && (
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

      {!semCarro && erro && !carro && <AvisoFalhaCarga oque="o carro" aoTentarDeNovo={recarregar} />}

      {!semCarro && !rota.novo && !erro && !carro && <Carregando />}

      {!semCarro && (rota.novo || carro) && (
        <FormAutomovel
          key={rota.novo ? 'novo' : carro.id}
          valoresIniciais={rota.novo ? null : carro}
          ehDono={ehDono}
          modoAprovacao={configuracoes && configuracoes.modoAprovacao}
          textoBotao={rota.novo ? 'Cadastrar carro' : 'Salvar alterações'}
          onSalvar={salvar}
          onCancelar={() => voltar(null)}
          semAviso={ocupado}
        />
      )}

      {/* Excluir fica no fim da edição, discreto, longe do "Editar" da lista */}
      {!semCarro && carro && carro.ativo && (
        <p className="ac-frota-excluir">
          <button type="button" className="ac-link ac-link-perigo" onClick={() => setExcluindo(true)}>
            Excluir este carro
          </button>
        </p>
      )}

      {excluindo && carro && (
        <Confirmar
          titulo={'Excluir ' + nomeDoCarro(carro) + ' (' + rotuloDaFrota(carro.numeroFrota) + ')?'}
          texto="Sem pedidos nem multas, o carro é excluído de vez. Se já teve pedidos ou multas, ele é só desativado e sai da vitrine, e os pedidos dele em análise ou aprovados são cancelados."
          rotulo="Excluir"
          rotuloOcupado="Excluindo…"
          ocupado={ocupado}
          aoConfirmar={excluir}
          aoFechar={() => setExcluindo(false)}
        />
      )}
    </main>
  )
}

// Cada ida a um endereço começa do zero (o aviso do cadastro, a busca do carro e o formulário)
function EditarCarro() {
  const { key } = useLocation()
  return <Edicao key={key} />
}

export default EditarCarro
