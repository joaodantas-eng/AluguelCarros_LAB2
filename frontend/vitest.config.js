import { defineConfig } from 'vitest/config'

// O sistema inteiro trabalha no horário de Brasília. As funções de data usam a hora local,
// então os testes fixam o fuso para darem o mesmo resultado em qualquer máquina.
process.env.TZ = 'America/Sao_Paulo'

export default defineConfig({
  test: {
    environment: 'node',
    include: ['src/**/*.test.js'],
  },
})
