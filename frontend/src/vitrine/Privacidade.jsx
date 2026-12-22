import { Link, useLocation, useParams } from 'react-router-dom'
import { BarraInterna } from '../ui/TopoLocadora'
import { formatarCelular } from '../utils/formatar'
import { linkWhatsApp } from '../utils/whatsapp'
import { useLocadora } from './contexto'
import { useVoltar } from './navegacao'

// Política de privacidade da vitrine (/l/:slug/privacidade), com o nome e o contato da locadora.
// O texto descreve o que o sistema faz de verdade: mudou o que ele guarda, apaga ou envia, mude aqui também
// (e a data). Não é parecer jurídico: a locadora deve pedir a revisão de um advogado.
const ATUALIZADA_EM = '22 de dezembro de 2026'

function Privacidade() {
  const { slug } = useParams()
  const { locadora } = useLocadora()
  const { state } = useLocation()
  const voltar = useVoltar()
  const origem = '/l/' + slug + (state && state.de === 'perfil' ? '/perfil' : '/ajuda')

  return (
    <main className="ac-com-abas">
      <div className="ac-coluna">
        <BarraInterna titulo="Privacidade" subtitulo={locadora.nome} aoVoltar={() => voltar(origem)} />

        <article className="ac-calha ac-politica">
          <h1 className="ac-titulo">Como cuidamos dos seus dados</h1>
          <p>
            A {locadora.nome} é a responsável pelos dados que você informa neste site e os usa para alugar o carro para
            você. O AlugaCar fornece o site e guarda os dados em nome dela.
          </p>

          <h2>O que fica guardado</h2>
          <ul>
            <li>
              <b>Sua conta:</b> nome, CPF, celular e senha. A senha fica embaralhada: nem a locadora nem o AlugaCar
              conseguem ler.
            </li>
            <li>
              <b>Seus aluguéis:</b> carro, datas, valores, a observação que você escrever, a resposta da locadora, quilometragem, combustível e, se
              houver, multas de trânsito do período.
            </li>
            <li>
              <b>Fotos da vistoria:</b> o estado do carro na retirada e na devolução.
            </li>
            <li>
              <b>O contrato:</b> quando a locadora usa contrato pelo site, o arquivo assinado tem seu nome, CPF, endereço,
              CNH e RG.
            </li>
          </ul>

          <h2>O que não fica guardado</h2>
          <ul>
            <li>
              <b>Fotos dos seus documentos:</b> a CNH e o comprovante de residência vão pelo WhatsApp, direto para a
              locadora. Pergunte a ela por quanto tempo guarda as mensagens.
            </li>
            <li>
              <b>Cartão ou conta bancária:</b> você não paga nada pelo site.
            </li>
          </ul>

          <h2>Para que usamos</h2>
          <ul>
            <li>Analisar seu pedido, preparar o aluguel e falar com você sobre ele.</li>
            <li>Fazer e guardar o contrato, que prova o que foi combinado.</li>
            <li>Resolver cobranças, danos e multas do período em que o carro esteve com você.</li>
            <li>Proteger as contas: o site conta as tentativas de entrar por alguns minutos, usando o endereço de internet do aparelho.</li>
          </ul>
          <p>O site não mostra anúncios e não vende seus dados.</p>

          <h2>Quem vê seus dados</h2>
          <ul>
            <li>A equipe da {locadora.nome}. Outras locadoras que usam o AlugaCar não veem.</li>
            <li>O AlugaCar e a empresa que hospeda o site, só para mantê-lo funcionando.</li>
            <li>Autoridades, quando a lei obriga, como na indicação do motorista de uma multa.</li>
          </ul>
          <p>
            O WhatsApp, o assinador do gov.br e o Google Maps abrem fora deste site e seguem as próprias políticas de
            privacidade.
          </p>

          <h2>No seu aparelho</h2>
          <p>
            O navegador guarda seu acesso, para você não entrar toda hora, e os dados que você digitou para o contrato, para
            não digitar de novo. Tudo isso some quando você sai da conta. O site não usa cookies de propaganda.
          </p>

          <h2>Por quanto tempo</h2>
          <ul>
            <li>Sua conta e seus aluguéis ficam até você excluir a conta.</li>
            <li>
              Você mesmo exclui, em <Link className="ac-link" to={'/l/' + slug + '/perfil'}>Meu perfil</Link>, quando não
              tiver aluguel em andamento.
            </li>
            <li>
              Aluguel com contrato assinado é a exceção: o contrato, o pedido e as fotos da vistoria ficam guardados por 5
              anos depois da devolução, mesmo sem a conta, para defesa em caso de disputa. Depois disso o contrato é apagado e,
              se você já excluiu a conta, o pedido e as fotos também.
            </li>
          </ul>

          <h2>Seus direitos</h2>
          <p>
            Pela Lei Geral de Proteção de Dados (LGPD), você pode pedir para confirmar, ver, corrigir, receber uma cópia ou
            apagar seus dados, e perguntar com quem foram compartilhados. Nome e celular você muda em Meu perfil. Para o
            resto, fale com a {locadora.nome}
            {locadora.whatsapp ? (
              <>
                {' '}
                pelo WhatsApp{' '}
                <a
                  className="ac-link ac-sem-quebra"
                  href={linkWhatsApp(locadora.whatsapp, 'Olá! Quero falar sobre os meus dados pessoais.')}
                  target="_blank"
                  rel="noopener noreferrer"
                >
                  {formatarCelular(locadora.whatsapp)}
                </a>
              </>
            ) : null}
            {locadora.endereco ? ' ou no endereço ' + locadora.endereco.replace(/\.$/, '') : ''}. Se não resolver, você pode
            reclamar à Autoridade Nacional de Proteção de Dados (ANPD).
          </p>

          <p className="ac-politica-data">Atualizada em {ATUALIZADA_EM}.</p>
        </article>
      </div>
    </main>
  )
}

export default Privacidade
