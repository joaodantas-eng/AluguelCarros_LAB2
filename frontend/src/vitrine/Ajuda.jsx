import { Link, useParams } from 'react-router-dom'
import BotaoInstalar from '../ui/BotaoInstalar'
import Icone from '../ui/Icone'
import { BarraInterna } from '../ui/TopoLocadora'
import { formatarCelular } from '../utils/formatar'
import { enderecoNoMapa } from '../utils/galeria'
import { linkTelefone } from '../utils/telefone'
import { linkWhatsApp } from '../utils/whatsapp'
import { useLocadora } from './contexto'

// Respostas fiéis ao sistema: o pedido sai aprovado na hora só para cliente já aprovado
// nos modos "por cliente" e "misto"; pagamento e caução são combinados na retirada;
// documentos só pelo WhatsApp (LGPD); o cliente cancela sozinho só pedidos em análise.
function perguntas(locadora) {
  const aprovaNaHora = locadora.modoAprovacao === 'POR_CLIENTE' || locadora.modoAprovacao === 'MISTO'
  return [
    {
      pergunta: 'Como funciona o pedido?',
      resposta:
        'Escolha as datas e o carro, confira o total e toque em "Quero este carro". Na primeira vez você cria sua conta ali mesmo. ' +
        (aprovaNaHora
          ? 'Depois de enviar, a locadora confere seus documentos e responde pelo WhatsApp. Quando você já é cliente aprovado, o pedido pode sair aprovado na hora.'
          : 'Depois de enviar, a locadora confere seus documentos e responde pelo WhatsApp se aprova.'),
    },
    {
      pergunta: 'Quando eu pago?',
      resposta:
        'Você não paga nada pelo site. O pagamento, e a caução quando o carro tiver, são combinados com a locadora na retirada.',
    },
    {
      pergunta: 'Que documentos preciso?',
      resposta:
        'CNH válida (frente e verso) e comprovante de residência. Depois de enviar o pedido, você manda os documentos para a ' +
        locadora.nome +
        ' pelo WhatsApp. Eles não ficam salvos no site.',
    },
    {
      pergunta: 'Posso cancelar?',
      resposta:
        'Sim. Enquanto o pedido está em análise, você mesmo cancela em "Meus aluguéis". Se o pedido já foi aprovado, fale com a locadora pelo WhatsApp.',
    },
  ]
}

// Ajuda: os contatos da locadora e perguntas curtas sobre como o aluguel funciona.
function Ajuda() {
  const { slug } = useParams()
  const { locadora } = useLocadora()
  const telefone = (locadora.telefone || '').replace(/\D/g, '')
  // Com DDD (ou com o 55 já na frente) o link leva o +55, para discar de qualquer lugar
  const discar = linkTelefone(telefone)

  return (
    <main className="ac-com-abas">
      <div className="ac-coluna">
        <BarraInterna titulo="Ajuda" subtitulo={locadora.nome} />

        <h2 className="ac-secao">Fale com a locadora</h2>
        <div className="ac-calha">
          <ul className="ac-lista">
            {telefone && (
              <li>
                <a className="ac-lista-item" href={discar}>
                  <span className="ac-lista-icone">
                    <Icone nome="telefone" />
                  </span>
                  <span className="ac-lista-texto">
                    <b>{formatarCelular(telefone)}</b>
                    <span>Telefone</span>
                  </span>
                  <Icone nome="avancar" />
                </a>
              </li>
            )}
            {locadora.whatsapp && (
              <li>
                <a
                  className="ac-lista-item"
                  href={linkWhatsApp(locadora.whatsapp, 'Olá! Tenho uma dúvida sobre aluguel.')}
                  target="_blank"
                  rel="noreferrer"
                >
                  <span className="ac-lista-icone">
                    <Icone nome="whatsapp" />
                  </span>
                  <span className="ac-lista-texto">
                    <b>{formatarCelular(locadora.whatsapp)}</b>
                    <span>WhatsApp</span>
                  </span>
                  <Icone nome="avancar" />
                </a>
              </li>
            )}
            {locadora.endereco && (
              <li>
                <a className="ac-lista-item" href={enderecoNoMapa(locadora.endereco)} target="_blank" rel="noopener noreferrer">
                  <span className="ac-lista-icone">
                    <Icone nome="local" />
                  </span>
                  <span className="ac-lista-texto">
                    <b>{locadora.endereco}</b>
                    <span>Endereço · Ver no mapa</span>
                  </span>
                  <Icone nome="avancar" />
                </a>
              </li>
            )}
          </ul>
          <BotaoInstalar className="ac-instalar" />
        </div>

        <h2 className="ac-secao">Perguntas frequentes</h2>
        <div className="ac-calha">
          <div className="ac-lista">
            {perguntas(locadora).map((item) => (
              <details key={item.pergunta} className="ac-pergunta">
                <summary>
                  <span>{item.pergunta}</span>
                  <Icone nome="avancar" />
                </summary>
                <p>{item.resposta}</p>
              </details>
            ))}
          </div>
          <p className="ac-politica-atalho">
            <Link className="ac-link" to={'/l/' + slug + '/privacidade'}>
              Como cuidamos dos seus dados
            </Link>
          </p>
        </div>
      </div>
    </main>
  )
}

export default Ajuda
