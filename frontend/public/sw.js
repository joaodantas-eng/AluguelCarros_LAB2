// Service worker mínimo: existe só para o navegador aceitar instalar a vitrine e a área da equipe
// como app. Não guarda nada em cache: toda requisição segue direto para a rede, como sem ele. Pedidos à API nem passam por ele.
self.addEventListener('install', () => self.skipWaiting())

self.addEventListener('activate', (evento) => evento.waitUntil(self.clients.claim()))

self.addEventListener('fetch', (evento) => {
  // Só o próprio site, e nunca a API: ela segue direto para a rede, sem passar pelo service worker
  const url = new URL(evento.request.url)
  if (url.origin !== self.location.origin || url.pathname.startsWith('/api/')) return
  evento.respondWith(fetch(evento.request))
})
