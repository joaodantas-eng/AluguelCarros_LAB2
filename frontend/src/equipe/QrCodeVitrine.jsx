import { useEffect, useState } from 'react'
import Aviso from '../ui/Aviso'
import { gerarQrVitrine, urlDaVitrine } from '../utils/qrVitrine'

// QR code do endereço da vitrine, para imprimir e colar no balcão ou nos carros
function QrCodeVitrine({ slug, nome }) {
  const url = urlDaVitrine(window.location.origin, slug)
  const [imagem, setImagem] = useState('')
  const [erro, setErro] = useState('')

  useEffect(() => {
    const controle = new AbortController()
    gerarQrVitrine(url)
      .then((png) => !controle.signal.aborted && setImagem(png))
      .catch(() => !controle.signal.aborted && setErro('Não deu para gerar o QR code.'))
    return () => controle.abort()
  }, [url])

  return (
    <section className="ac-logo-secao" aria-labelledby="titulo-qr">
      <h2 className="ac-form-secao" id="titulo-qr">QR code da vitrine</h2>
      <p className="ac-campo-dica">Imprima e cole no balcão ou nos carros. O cliente aponta a câmera e abre a sua vitrine.</p>
      {erro && (
        <Aviso tom="atencao" icone="alerta" titulo={erro} role="alert" />
      )}
      {imagem && (
        <div className="ac-qr">
          <img className="ac-qr-imagem" src={imagem} width="200" height="200" alt={'QR code da vitrine de ' + (nome || 'sua locadora')} />
          <p className="ac-texto-sm ac-qr-url">{url}</p>
          <a className="ac-botao ac-botao-secundario ac-botao-compacto" href={imagem} download={'qr-vitrine-' + slug + '.png'}>
            Baixar QR code (PNG)
          </a>
        </div>
      )}
    </section>
  )
}

export default QrCodeVitrine
