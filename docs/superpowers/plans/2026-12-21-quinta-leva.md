# Quinta leva — plano de implementação

> **Para agentes:** use superpowers:subagent-driven-development. Passos com caixas (`- [ ]`).

**Objetivo:** fechar no servidor as regras que hoje só a tela confere, proteger alterações não salvas em toda navegação da equipe, dar ao cliente a tela de mudar as datas do pedido e aumentar os alvos de toque.

**Arquitetura:** back Spring Boot 4 / Java 25 (regras nos services, erro `{mensagem}` via `RegraNegocioException` → 400); front React 19 + react-router 7 (lógica em funções puras de `src/utils` com teste Vitest, sem jsdom).

**Origem:** pendências da revisão geral em `docs/superpowers/backlog-pos-etapa1.md` e o pedido do dono ("Sim, faz a quinta leva" — itens 1 a 6 propostos).

## Global Constraints

- Tudo em português (textos, mensagens, comentários, commits).
- Erros da API sempre `{mensagem}`; dados isolados pela locadora do token; "agora" vem do `Clock` injetável.
- Documentos só pelo WhatsApp (LGPD): o sistema não guarda documento nem a lista do que foi marcado; só confere na requisição de aprovar.
- Nunca usar as portas 8080 e 5173. Back de teste 8081, front 5175.
- Não alterar dados reais do banco local (não aprovar, cancelar, excluir pedidos/clientes de teste); não trocar senhas de teste.
- Commits com o trailer `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- Back: `cd backend && mvn -o -q test`. Front: `cd frontend && npm test && npm run lint && npm run build` (lint com 0 avisos).
- Alvos de toque ≥ 44 px no que for novo.

## Review Focus

1. Front antigo chamando a aprovação sem a lista de documentos → 400 com mensagem clara, nunca 500.
2. Dois pedidos do mesmo cliente ao mesmo tempo com 2 já em análise → só um passa.
3. Foto de vistoria exatamente no limite das 48 h → ainda aceita (mesma regra de `podeApagar`).
4. Bloqueio de navegação com alteração não salva: o botão Voltar do navegador e o clique numa aba perguntam; depois de salvar, não perguntam.
5. Mudar datas para um período ocupado ou passado → mensagem do servidor, pedido intacto.

---

### Task 1: Servidor confere documentos, vistoria fechada e limite atômico

**Files:** `locadora/AvaliacaoRequest.java`, `locadora/PedidoLocadoraService.java` (~158), `vistoria/VistoriaService.java` (`exigirMomentoAceito`), `cliente/PedidoClienteService.java` (~60), `repository/ClienteRepository.java`; testes IT correspondentes; front `equipe/pedidos/CaixaAvaliar.jsx` + `services/api.js` (enviar a lista).

**Interfaces:**
- `AvaliacaoRequest(boolean aprovado, String parecer, Boolean aprovarCliente, Set<DocumentoExigido> documentosConferidos)` — último campo opcional (nulo = vazio).
- Aprovar (`aprovado=true`) exige `documentosConferidos ⊇ automovel.documentosExigidos`; senão 400 `"Marque os documentos recebidos para aprovar: <nomes separados por vírgula>."` com os nomes: CNH → "CNH", COMPROVANTE_RESIDENCIA → "comprovante de residência", COMPROVANTE_RENDA → "comprovante de renda", CAUCAO → "caução", OUTRO → "outro documento". Reprovar não exige. Nada é gravado.
- Vistoria: com o pedido DEVOLVIDO, adicionar foto (retirada ou devolução) só até o mesmo limite de `limiteDevolucao(pedido)` (instante do limite ainda vale; limite nulo = fixa). Senão 400 `"A vistoria deste pedido já está fechada: as fotos só podem ser enviadas até 48 horas depois de registrar a devolução."`. Conferir antes de decodificar e de novo com o pedido travado.
- Limite de 3 em análise: travar a linha do cliente (`@Lock(PESSIMISTIC_WRITE)` num `findComTravaById`) antes de contar.

- [ ] Testes IT: aprovar sem documentos → 400 com a mensagem; com todos → 200; carro sem documentos exigidos aprova com lista nula; reprovar sem lista → 200.
- [ ] Teste IT: foto na vistoria fechada → 400; no instante do limite → 201 (relógio parado).
- [ ] Teste do limite: com 2 em análise, dois pedidos concorrentes (2 threads, `CountDownLatch`) → exatamente um 201 — se o H2 não permitir, teste unitário do uso da trava e explique no relatório.
- [ ] Implementar; front envia `documentosConferidos` (os marcados) ao aprovar.
- [ ] Suítes; commit `fix: servidor confere documentos, vistoria fechada e limite de pedidos`.

### Task 2: Aviso ao trocar de tela com alteração não salva

**Files:** `frontend/src/main.jsx`, `frontend/src/App.jsx` (rotas), `frontend/src/ui/useAvisoAoSair.js`, telas que o usam (`equipe/EditarCarro.jsx`/`FormAutomovel`, `equipe/ConfiguracaoLocadora.jsx`).

**Interfaces:** migrar de `<BrowserRouter>` para `createBrowserRouter` + `<RouterProvider>` (mesmas rotas, lazy, `LimiteDeErro` e redirecionamentos mantidos; restauração de rolagem de `vitrine/navegacao.js` continua). `useAvisoAoSair(temMudanca)` passa a também usar `useBlocker(temMudanca)`: navegação interna bloqueada abre a confirmação existente (`equipe/Confirmar.jsx`) com "Sair sem salvar as alterações?" / "Sair sem salvar" / "Continuar editando"; confirmar → `blocker.proceed()`, cancelar → `blocker.reset()`. O botão interno "Voltar" não pode perguntar duas vezes.

- [ ] Função pura (ex.: `deveBloquear({temMudanca, atual, proximo})` — mesma rota com só `search` diferente não bloqueia) com teste.
- [ ] Migração do roteador; conferir todas as rotas no navegador (vitrine, cliente, equipe, links antigos redirecionados, voltar/avançar, rolagem).
- [ ] Bloqueio na edição do carro e na Locadora: aba do menu, Voltar do navegador; depois de salvar não pergunta.
- [ ] Suítes; commit `feat: aviso ao sair da tela com alterações não salvas`.

### Task 3: Cliente muda as datas do pedido

**Files:** `frontend/src/cliente/MeusPedidos.jsx` (+ componente novo em `cliente/`), `services/api.js` (`modificarMeuPedido` já existe: `PUT /api/cliente/pedidos/{id}` com `PedidoRequest`; sem `adicionais` mantém os do pedido).

**Interfaces:** em pedido "Esperando resposta" (EM_ANALISE), botão "Mudar datas" abre a escolha de retirada/devolução (reusar o seletor de datas da vitrine, mesmas regras de horário e limites 90 diárias / 365 dias), mostra o novo total antes de confirmar (reusar a cotação que a vitrine usa, se houver endpoint; senão diárias × valor e o aviso "O valor final é confirmado pela locadora"), botão "Salvar novas datas". Erro do servidor (carro ocupado, data passada) aparece na própria caixa; pedido intacto. Sucesso: aviso "Datas alteradas." e a lista recarrega.

- [ ] Funções puras do que for cálculo/validação com teste.
- [ ] Tela; conferir no navegador num pedido de teste em análise — pode alterar datas de um pedido de teste e depois voltar às datas originais.
- [ ] Suítes; commit `feat: cliente muda as datas do pedido em análise`.

### Task 4: Alvos de toque de 44 px

**Files:** `frontend/src/estilos/*.css` (chips de filtro, `.ac-botao-compacto`, demais controles < 44 px).

- [ ] Medir no navegador (375 px) os controles abaixo de 44 px na vitrine, cliente e equipe; levar a ≥ 44 px de área de toque (altura ou `min-height`, ou área por padding/pseudo-elemento sem mudar o visual quando o design pede compacto).
- [ ] Conferir que nada quebrou a linha (agenda com 3 botões numa linha no celular, cartões de pedido).
- [ ] Detector impeccable `--changed`; suítes; commit `fix: alvos de toque de 44 px`.

### Task 5: Documentação

- [ ] README: seção "🖐️ Quinta leva" curta antes de "📑 Contrato de locação (etapa 3)".
- [ ] Backlog: riscar os itens resolvidos em "Pendências da revisão geral" e na quarta leva ("O cliente não tem tela para mudar as datas"), com "Resolvido na quinta leva".
- [ ] Commit `docs: quinta leva`.
