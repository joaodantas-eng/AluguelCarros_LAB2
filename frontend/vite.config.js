import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    // Tudo que começar com /api é repassado para o back-end Spring Boot.
    // Assim o front (porta 5173) e o back (porta 8080) conversam sem problema de CORS.
    // Usamos 127.0.0.1 em vez de "localhost" porque, no Mac, o "localhost" às vezes
    // vira o endereço IPv6 (::1) e a conexão com o Spring falha.
    proxy: {
      // API_PORT troca a porta do back-end quando a 8080 está ocupada por outro projeto.
      // xfwd: manda o X-Forwarded-For com o IP de quem usa o navegador; sem ele, o back-end veria
      // todo login vindo de 127.0.0.1 e o limite de tentativas por IP valeria para todo mundo.
      '/api': { target: `http://127.0.0.1:${process.env.API_PORT ?? 8080}`, xfwd: true },
    },
  },
})
