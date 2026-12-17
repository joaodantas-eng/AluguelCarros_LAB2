import { useState } from 'react'
import { Link, useLocation, useOutletContext, useSearchParams } from 'react-router-dom'
import { automoveisDaLocadora, reativarAutomovel, ehSessaoVencida } from '../services/api'
import Paginacao from './Paginacao'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import FotoCarroEquipe from '../ui/FotoCarroEquipe'
import Icone from '../ui/Icone'
import NumeroFrota from '../ui/NumeroFrota'
import useCarga from '../ui/useCarga'
import { formatarPreco } from '../utils/dinheiro'
import { etiquetasDoCarro } from '../utils/manutencao'

function nomeDoCarro(carro) {
  return carro.marca + ' ' + carro.modelo + ' ' + carro.ano
}

// A equipe vê os carros da locadora. Cadastrar e editar abrem /equipe/frota/novo e /equipe/frota/:id;
// a página da lista fica no endereço (?pagina=), para o voltar trazer a mesma página.
function Frota() {
  const { sessao } = useOutletContext()
  const location = useLocation()
  const [parametros, setParametros] = useSearchParams()
  const numeroPagina = Math.max(0, Number(parametros.get('pagina')) || 0)
  // O aviso de quem voltou da edição (carro atualizado, excluído...) chega no state do endereço
  const [aviso, setAviso] = useState((location.state && location.state.aviso) || null) // { tom, titulo, texto }
  const [ocupado, setOcupado] = useState(false)

  const ehDono = sessao.perfil === 'DONO'
  const { dados, carregando, recarregar } = useCarga(() => automoveisDaLocadora(numeroPagina), [numeroPagina], {
    aoFalhar: (e) => setAviso({ tom: 'atencao', titulo: 'Não deu para carregar a frota.', texto: e.message }),
  })
  // A edição recebe o endereço desta lista (com a página) para voltar a ele
  const daLista = { volta: location.pathname + location.search }

  function mudarPagina(pagina) {
    setParametros(pagina > 0 ? { pagina: String(pagina) } : {})
  }

  async function reativar(carro) {
    setOcupado(true)
    setAviso(null)
    try {
      await reativarAutomovel(carro.id)
      setAviso({ tom: 'ok', titulo: nomeDoCarro(carro) + ' voltou para a vitrine.' })
      recarregar()
    } catch (e) {
      if (ehSessaoVencida(e)) return
      setAviso({ tom: 'atencao', titulo: 'Não deu para reativar o carro.', texto: e.message })
    } finally {
      setOcupado(false)
    }
  }

  const carros = dados ? dados.content : []
  const pagina = dados ? dados.page : null

  return (
    <main className="ac-equipe-pagina">
      <header className="ac-equipe-cabecalho">
        <h1 className="ac-titulo">Frota</h1>
        <p className="ac-suave ac-texto-sm">Os carros da sua locadora.</p>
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

      <div className="ac-equipe-acoes">
        <Botao como={Link} to="/equipe/frota/novo" state={daLista}>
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
                <NumeroFrota numero={carro.numeroFrota} categoria={carro.categoria} comCategoria />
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
              <Botao
                como={Link}
                variante="secundario"
                className="ac-botao-compacto"
                to={'/equipe/frota/' + carro.id}
                state={daLista}
                aria-label={'Editar ' + nomeDoCarro(carro)}
              >
                Editar
              </Botao>
              {ehDono && !carro.ativo && (
                <Botao className="ac-botao-compacto" disabled={ocupado} onClick={() => reativar(carro)}>
                  Reativar
                </Botao>
              )}
            </div>
          </li>
        ))}
      </ul>

      <Paginacao pagina={pagina} aoMudar={mudarPagina} />
    </main>
  )
}

export default Frota
