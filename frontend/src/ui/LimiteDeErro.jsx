import { Component } from 'react'
import { useLocation } from 'react-router-dom'
import Aviso from './Aviso'
import Botao from './Botao'

// Pega um erro de desenho (render) da tela e mostra uma saída no lugar da tela branca.
// Ao trocar de tela (chaveDaTela muda) o erro some e a tela nova é desenhada de novo.
class LimiteDeErroBase extends Component {
  constructor(props) {
    super(props)
    this.state = { erro: null, chave: props.chaveDaTela }
  }

  static getDerivedStateFromError(erro) {
    return { erro }
  }

  // Tela nova: esquece o erro da anterior
  static getDerivedStateFromProps(props, estado) {
    return props.chaveDaTela !== estado.chave ? { erro: null, chave: props.chaveDaTela } : null
  }

  render() {
    if (!this.state.erro) return this.props.children
    return (
      <section className="ac ac-coluna ac-calha ac-limite-erro">
        <Aviso tom="atencao" icone="alerta" titulo="Algo deu errado nesta tela." role="alert">
          Recarregue a página para tentar de novo. Se continuar, volte ao início.
        </Aviso>
        <div className="ac-limite-erro-acoes">
          <Botao onClick={() => window.location.reload()}>Recarregar a página</Botao>
          {/* Link comum (recarrega tudo): depois de um erro, melhor começar do zero */}
          <Botao como="a" variante="secundario" href={this.props.inicio}>
            Voltar ao início
          </Botao>
        </div>
      </section>
    )
  }
}

// inicio: para onde leva "Voltar ao início" (a raiz, a vitrine da locadora ou os pedidos da equipe)
function LimiteDeErro({ inicio = '/', children }) {
  const { pathname } = useLocation()
  return (
    <LimiteDeErroBase chaveDaTela={pathname} inicio={inicio}>
      {children}
    </LimiteDeErroBase>
  )
}

export default LimiteDeErro
