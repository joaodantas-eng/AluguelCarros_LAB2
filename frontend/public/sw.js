// Service worker mínimo: existe só para o navegador aceitar instalar a vitrine e a área da equipe
// como app. Não guarda nada em cache: toda requisição segue direto para a rede, como sem ele.
self.addEventListener('install', () => self.skipWaiting())

self.addEventListener('activate', (evento) => evento.waitUntil(self.clients.claim()))

self.addEventListener('fetch', (evento) => {
  evento.respondWith(fetch(evento.request))
})
