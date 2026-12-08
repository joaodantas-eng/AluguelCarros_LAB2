// Instalar como app: links do manifest e do ícone no <head>, e quando mostrar o botão de instalar.
// As funções puras ficam separadas das que mexem no documento, para testar.

// Vitrine (com slug): o app da locadora. Equipe (sem slug): o app "AlugaCar Equipe".
export function linksDoApp(slug) {
  if (!slug) {
    return { manifest: '/api/app/equipe.webmanifest', icone: '/api/app/icone-192.png' }
  }
  const base = '/api/l/' + encodeURIComponent(slug)
  return { manifest: base + '/manifest.webmanifest', icone: base + '/icone-192.png' }
}

// Põe <link rel="manifest"> e <link rel="apple-touch-icon"> no <head>; devolve a função que os tira
export function aplicarLinksDoApp(links) {
  const criados = [
    ['manifest', links.manifest],
    ['apple-touch-icon', links.icone],
  ].map(([rel, href]) => {
    const link = document.createElement('link')
    link.setAttribute('rel', rel)
    link.setAttribute('href', href)
    document.head.appendChild(link)
    return link
  })
  return () => criados.forEach((link) => link.remove())
}

// O Safari do iPhone não avisa que dá para instalar: o jeito é explicar o caminho pelo Compartilhar.
// Chrome, Firefox e Edge no iPhone se identificam com CriOS, FxiOS e EdgiOS.
export function ehIphoneSafari(userAgent) {
  const ua = userAgent || ''
  return /iPhone|iPod/.test(ua) && /Safari/.test(ua) && !/CriOS|FxiOS|EdgiOS|OPiOS/.test(ua)
}

// 'botao' (o navegador ofereceu instalar), 'iphone' (explica o caminho) ou null (não mostra nada)
export function modoDeInstalacao({ instalado, temPedido, userAgent }) {
  if (instalado) return null
  if (temPedido) return 'botao'
  if (ehIphoneSafari(userAgent)) return 'iphone'
  return null
}

// O navegador dispara "beforeinstallprompt" uma vez, às vezes antes da tela com o botão abrir:
// o evento fica guardado aqui até alguém usar. "appinstalled" limpa.
export function guardarPedidoDeInstalacao(janela) {
  let pedido = null
  const ouvintes = new Set()
  const mudar = (novo) => {
    pedido = novo
    ouvintes.forEach((ouvinte) => ouvinte(novo))
  }
  janela.addEventListener('beforeinstallprompt', (evento) => {
    evento.preventDefault() // sem a faixa automática: quem decide é o botão
    mudar(evento)
  })
  janela.addEventListener('appinstalled', () => mudar(null))
  return {
    atual: () => pedido,
    usar: () => mudar(null), // o mesmo evento só pode abrir o aviso uma vez
    aoMudar: (ouvinte) => {
      ouvintes.add(ouvinte)
      return () => ouvintes.delete(ouvinte)
    },
  }
}

// Já aberto como app instalado (Android e iPhone)
export function jaInstalado() {
  const tela = window.matchMedia && window.matchMedia('(display-mode: standalone)').matches
  return Boolean(tela || window.navigator.standalone)
}
