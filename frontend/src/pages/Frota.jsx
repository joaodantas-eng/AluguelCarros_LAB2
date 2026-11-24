import { useEffect, useState } from 'react'
import { automoveisDaLocadora, criarAutomovel, atualizarAutomovel, excluirAutomovel } from '../services/api'
import { formatarMoeda } from '../utils/formatar'
import Mensagem from '../components/Mensagem'
import CabecalhoPagina from '../components/CabecalhoPagina'
import FormAutomovel from '../components/FormAutomovel'

// A equipe cadastra e cuida dos carros da locadora
function Frota({ sessao }) {
  const [carros, setCarros] = useState([])
  const [pagina, setPagina] = useState({ number: 0, totalPages: 0 })
  const [numeroPagina, setNumeroPagina] = useState(0)
  const [recarregar, setRecarregar] = useState(0)
  const [editando, setEditando] = useState(null) // null = fechado, {} = novo, carro = edição
  const [erro, setErro] = useState('')
  const [sucesso, setSucesso] = useState('')

  const ehDono = sessao.perfil === 'DONO'

  useEffect(() => {
    automoveisDaLocadora(numeroPagina)
      .then((resposta) => {
        setCarros(resposta.content)
        setPagina(resposta.page)
      })
      .catch((e) => setErro(e.message))
  }, [numeroPagina, recarregar])

  async function salvar(dados) {
    const novo = !editando.id
    if (novo) {
      await criarAutomovel(dados)
    } else {
      await atualizarAutomovel(editando.id, dados)
    }
    setEditando(null)
    setErro('')
    setSucesso(novo ? 'Carro cadastrado.' : 'Carro atualizado.')
    setRecarregar((n) => n + 1)
  }

  async function excluir(carro) {
    if (!window.confirm('Excluir o carro ' + carro.marca + ' ' + carro.modelo + ' (frota ' + carro.numeroFrota + ')?')) return
    setErro('')
    setSucesso('')
    try {
      const desativado = await excluirAutomovel(carro.id)
      setSucesso(
        desativado
          ? 'Este carro já teve pedidos, então foi desativado e não aparece mais na vitrine.'
          : 'Carro excluído.',
      )
      setRecarregar((n) => n + 1)
    } catch (e) {
      setErro(e.message)
    }
  }

  function abrirForm(carro) {
    setErro('')
    setSucesso('')
    setEditando(carro)
  }

  return (
    <main className="pagina container">
      <CabecalhoPagina titulo="Frota" subtitulo="Os carros da sua locadora." />
      <Mensagem tipo="erro">{erro}</Mensagem>
      <Mensagem tipo="sucesso">{sucesso}</Mensagem>

      {editando ? (
        <div className="cartao">
          <h2>{editando.id ? 'Editar carro' : 'Cadastrar carro'}</h2>
          <FormAutomovel
            key={editando.id || 'novo'}
            valoresIniciais={editando.id ? editando : null}
            ehDono={ehDono}
            textoBotao={editando.id ? 'Salvar alterações' : 'Cadastrar carro'}
            onSalvar={salvar}
            onCancelar={() => setEditando(null)}
          />
        </div>
      ) : (
        <>
          <div className="botoes">
            <button className="botao" onClick={() => abrirForm({})}>
              Cadastrar carro
            </button>
          </div>

          <div className="cartao tabela-container">
            <table>
              <thead>
                <tr>
                  <th>Frota</th>
                  <th>Carro</th>
                  <th>Placa</th>
                  <th>Diária</th>
                  <th>Situação</th>
                  <th>Ações</th>
                </tr>
              </thead>
              <tbody>
                {carros.map((carro) => (
                  <tr key={carro.id}>
                    <td>{carro.numeroFrota}</td>
                    <td>
                      {carro.marca} {carro.modelo} {carro.ano} <span className="texto-suave">({carro.cor})</span>
                    </td>
                    <td className="sem-quebra">{carro.placa}</td>
                    <td className="sem-quebra">{formatarMoeda(carro.valorDiaria)}</td>
                    <td>
                      <span className={'status ' + (carro.ativo ? 'status-DEVOLVIDO' : 'status-CANCELADO')}>
                        {carro.ativo ? 'Ativo' : 'Inativo'}
                      </span>
                    </td>
                    <td>
                      <div className="botoes">
                        <button className="botao botao-secundario botao-pequeno" onClick={() => abrirForm(carro)}>
                          Editar
                        </button>
                        <button className="botao botao-perigo botao-pequeno" onClick={() => excluir(carro)}>
                          Excluir
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
                {carros.length === 0 && (
                  <tr>
                    <td colSpan="6" className="texto-suave">
                      Nenhum carro cadastrado.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>

          {pagina.totalPages > 1 && (
            <div className="botoes">
              <button
                className="botao botao-secundario botao-pequeno"
                disabled={pagina.number === 0}
                onClick={() => setNumeroPagina(pagina.number - 1)}
              >
                Anterior
              </button>
              <span className="texto-suave">
                Página {pagina.number + 1} de {pagina.totalPages}
              </span>
              <button
                className="botao botao-secundario botao-pequeno"
                disabled={pagina.number + 1 >= pagina.totalPages}
                onClick={() => setNumeroPagina(pagina.number + 1)}
              >
                Próxima
              </button>
            </div>
          )}
        </>
      )}
    </main>
  )
}

export default Frota
