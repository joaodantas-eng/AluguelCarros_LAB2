import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { buscarPerfil, atualizarPerfil, excluirConta, sair } from '../services/api'
import FormCliente from '../components/FormCliente'
import Mensagem from '../components/Mensagem'
import CabecalhoPagina from '../components/CabecalhoPagina'

// Ver, alterar e excluir os próprios dados (o cliente logado)
function Perfil({ sessao, setSessao }) {
  const [perfil, setPerfil] = useState(null)
  const [erro, setErro] = useState('')
  const [sucesso, setSucesso] = useState('')
  const navigate = useNavigate()

  // Carrega os dados quando a página abre
  useEffect(() => {
    buscarPerfil()
      .then((dados) => setPerfil(dados))
      .catch((e) => setErro(e.message))
  }, [])

  async function salvar(dados) {
    setErro('')
    setSucesso('')
    try {
      const atualizado = await atualizarPerfil(dados)
      setPerfil(atualizado)
      setSucesso('Dados atualizados com sucesso!')
      window.scrollTo(0, 0)
    } catch (e) {
      setErro(e.message)
      window.scrollTo(0, 0)
    }
  }

  async function handleExcluir() {
    if (!confirm('Tem certeza que deseja excluir sua conta? Seus pedidos também serão apagados.')) {
      return
    }
    try {
      await excluirConta()
      sair()
      setSessao(null)
      navigate('/l/' + sessao.slug + '/entrar')
    } catch (e) {
      setErro(e.message)
      window.scrollTo(0, 0)
    }
  }

  return (
    <main className="pagina container">
      <CabecalhoPagina titulo="Meu perfil" subtitulo="Veja ou altere seus dados." />

      <Mensagem tipo="erro">{erro}</Mensagem>
      <Mensagem tipo="sucesso">{sucesso}</Mensagem>

      {!perfil && !erro && <p className="texto-suave">Carregando...</p>}

      {perfil && (
        <>
          <div className="cartao">
            {/* key força o formulário a recomeçar com os dados novos depois de salvar */}
            <FormCliente
              key={JSON.stringify(perfil)}
              valoresIniciais={perfil}
              modoEdicao={true}
              textoBotao="Salvar alterações"
              onSalvar={salvar}
            />
          </div>

          <div className="cartao">
            <h3>Excluir conta</h3>
            <p className="texto-suave">Se você tiver pedido em andamento, a conta não poderá ser excluída.</p>
            <button className="botao botao-perigo" onClick={handleExcluir}>
              Excluir minha conta
            </button>
          </div>
        </>
      )}
    </main>
  )
}

export default Perfil
