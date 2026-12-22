import { useRef, useState } from 'react'
import { cadastrarLocadora, empresaDoCnpj } from '../services/plataforma'
import Aviso from '../ui/Aviso'
import Botao from '../ui/Botao'
import Campo, { CampoMascarado } from '../ui/Campo'
import { criarTrava } from '../utils/envioUnico'
import { mascararCelular } from '../utils/mascaras'
import { arrumarSlug, corpoDaLocadora, formatarCnpj, limparCnpj, LOCADORA_VAZIA, preencherComEmpresa, sugerirSlug } from '../utils/plataforma'

// Formulário "Cadastrar locadora": a empresa, o endereço dela no site e o dono. O CNPJ preenche nome e endereço.
function NovaLocadora({ aoCadastrar, aoFalhar }) {
  const [dados, setDados] = useState(LOCADORA_VAZIA)
  const [ocupado, setOcupado] = useState(null) // 'cnpj' | 'cadastro'
  const [erro, setErro] = useState('')
  const [avisoCnpj, setAvisoCnpj] = useState('')
  const trava = useRef(criarTrava()).current

  function alterar(campo, valor) {
    setDados((atual) => ({ ...atual, [campo]: valor }))
  }

  // Enquanto o endereço do site ainda é o sugerido, ele acompanha o nome
  function alterarNome(nome) {
    setDados((atual) => ({ ...atual, nome, slug: atual.slug === sugerirSlug(atual.nome) ? sugerirSlug(nome) : atual.slug }))
  }

  async function buscarCnpj() {
    setAvisoCnpj('')
    setOcupado('cnpj')
    try {
      const empresa = await empresaDoCnpj(limparCnpj(dados.cnpj))
      setDados((atual) => preencherComEmpresa(atual, empresa))
    } catch (e) {
      if (!aoFalhar(e)) setAvisoCnpj('Não achamos os dados deste CNPJ. Confira o número ou preencha à mão.')
    } finally {
      setOcupado(null)
    }
  }

  async function enviar() {
    setErro('')
    setOcupado('cadastro')
    try {
      const criada = await cadastrarLocadora(corpoDaLocadora(dados))
      setDados(LOCADORA_VAZIA)
      aoCadastrar(criada)
    } catch (e) {
      if (!aoFalhar(e)) setErro(e.message)
    } finally {
      setOcupado(null)
    }
  }

  return (
    <form
      className="ac-form-carro"
      aria-labelledby="titulo-nova-locadora"
      onSubmit={(evento) => {
        evento.preventDefault()
        trava(enviar)
      }}
    >
      <section>
        <h2 className="ac-form-secao" id="titulo-nova-locadora">
          Cadastrar locadora
        </h2>
        <div className="ac-plataforma-cnpj">
          <Campo
            rotulo="CNPJ"
            value={dados.cnpj}
            onChange={(e) => alterar('cnpj', e.target.value)}
            onBlur={() => alterar('cnpj', formatarCnpj(dados.cnpj))}
            maxLength={24}
            autoCapitalize="characters"
            spellCheck={false}
            dica={avisoCnpj ? undefined : 'Busque para preencher o nome e o endereço.'}
            erro={avisoCnpj}
            required
          />
          <Botao variante="secundario" disabled={ocupado !== null || limparCnpj(dados.cnpj).length !== 14} onClick={buscarCnpj}>
            {ocupado === 'cnpj' ? 'Buscando…' : 'Buscar dados'}
          </Botao>
        </div>
        <Campo rotulo="Nome da locadora" value={dados.nome} onChange={(e) => alterarNome(e.target.value)} maxLength={255} required />
        <Campo
          rotulo="Endereço no site"
          value={dados.slug}
          onChange={(e) => alterar('slug', arrumarSlug(e.target.value))}
          dica={'Os clientes vão abrir ' + window.location.origin + '/l/' + (dados.slug || 'nome-da-locadora') + '. Não muda depois.'}
          autoCapitalize="none"
          spellCheck={false}
          minLength={3}
          maxLength={60}
          required
        />
        <Campo rotulo="Endereço da loja" value={dados.endereco} onChange={(e) => alterar('endereco', e.target.value)} maxLength={500} required />
        <div className="ac-form-grade">
          <CampoMascarado
            rotulo="Telefone"
            type="tel"
            inputMode="numeric"
            mascarar={mascararCelular}
            value={dados.telefone}
            aoMudar={(v) => alterar('telefone', v)}
            required
          />
          <CampoMascarado
            rotulo="WhatsApp"
            type="tel"
            inputMode="numeric"
            mascarar={mascararCelular}
            value={dados.whatsapp}
            aoMudar={(v) => alterar('whatsapp', v)}
            dica="Recebe os clientes e os documentos."
            required
          />
        </div>
      </section>

      <section>
        <h2 className="ac-form-secao">Dono</h2>
        <div className="ac-form-grade">
          <Campo rotulo="Nome do dono" autoComplete="off" value={dados.donoNome} onChange={(e) => alterar('donoNome', e.target.value)} maxLength={255} required />
          <Campo
            rotulo="E-mail do dono"
            type="email"
            autoComplete="off"
            value={dados.donoEmail}
            onChange={(e) => alterar('donoEmail', e.target.value)}
            dica="É com ele que o dono entra."
            maxLength={255}
            required
          />
        </div>
      </section>

      {erro && (
        <Aviso tom="atencao" icone="alerta" titulo="Não deu para cadastrar." role="alert">
          {erro}
        </Aviso>
      )}
      <div className="ac-equipe-acoes">
        <Botao type="submit" disabled={ocupado !== null}>
          {ocupado === 'cadastro' ? 'Cadastrando…' : 'Cadastrar locadora'}
        </Botao>
      </div>
    </form>
  )
}

export default NovaLocadora
