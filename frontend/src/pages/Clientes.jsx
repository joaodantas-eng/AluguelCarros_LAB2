import { useEffect, useState } from 'react'
import { clientesDaLocadora } from '../services/api'
import { formatarCelular, formatarCpf } from '../utils/formatar'
import Mensagem from '../components/Mensagem'
import CabecalhoPagina from '../components/CabecalhoPagina'

// A equipe consulta os clientes cadastrados na locadora
function Clientes() {
  const [clientes, setClientes] = useState([])
  const [pagina, setPagina] = useState({ number: 0, totalPages: 0 })
  const [numeroPagina, setNumeroPagina] = useState(0)
  const [erro, setErro] = useState('')

  useEffect(() => {
    clientesDaLocadora(numeroPagina)
      .then((resposta) => {
        setClientes(resposta.content)
        setPagina(resposta.page)
      })
      .catch((e) => setErro(e.message))
  }, [numeroPagina])

  return (
    <main className="pagina container">
      <CabecalhoPagina titulo="Clientes" subtitulo="Quem já se cadastrou na sua locadora." />
      <Mensagem tipo="erro">{erro}</Mensagem>

      <div className="cartao tabela-container">
        <table>
          <thead>
            <tr>
              <th>Nome</th>
              <th>CPF</th>
              <th>Celular</th>
              <th>Pedidos</th>
            </tr>
          </thead>
          <tbody>
            {clientes.map((cliente) => (
              <tr key={cliente.id}>
                <td>{cliente.nome}</td>
                <td className="sem-quebra">{formatarCpf(cliente.cpf)}</td>
                <td className="sem-quebra">{formatarCelular(cliente.celular)}</td>
                <td>{cliente.quantidadePedidos}</td>
              </tr>
            ))}
            {clientes.length === 0 && (
              <tr>
                <td colSpan="4" className="texto-suave">
                  Nenhum cliente cadastrado.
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
    </main>
  )
}

export default Clientes
