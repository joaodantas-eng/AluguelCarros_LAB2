# Quarta leva — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Resolver os itens pequenos do backlog que não dependem do dono: avisos que faltam, "hoje" que não anda, detalhes de tela, ajustes antes de produção e testes que faltam.

**Architecture:** Correções localizadas no back (Spring Boot) e no front (React). Nenhuma tabela nova. Lógica nova do front vai para `frontend/src/utils/*.js` (testável sem jsdom); os componentes só usam essas funções.

**Tech Stack:** Spring Boot 4 / Java 25, JUnit + MockMvc (testes `*IT`), React 19 + Vite, Vitest sem jsdom, oxlint.

**Spec:** `docs/superpowers/backlog-pos-etapa1.md` (seções "Pendências ..."). Não há spec de design; o backlog é a fonte. Decisões do dono ficam de fora.

## Global Constraints

- Todo texto de tela em português, frases curtas para leigo. Erros do back no formato `{mensagem}`.
- "Agora" no back vem do `Clock` injetável. Dados sempre isolados pela locadora do token.
- Não mudar senhas de teste nem apagar dados do banco local. Nenhuma migração Flyway nova.
- Comandos: back `cd backend && mvn -o -q test`; front `cd frontend && npm test && npm run lint && npm run build`.
- Commits terminam com `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- Aviso de falha de carga, padrão único: `<Aviso tom="erro">` com o texto "Não foi possível carregar {o quê}." e um botão "Tentar de novo" que repete a busca.

## Review Focus

- Tela aberta de um dia para o outro (passa da meia-noite): agenda, manutenção, seletor de datas da vitrine e painel do dia passam a mostrar o dia novo sem recarregar.
- Falha de rede numa lista (fotos, passos, adicionais, configurações): a tela avisa e oferece "Tentar de novo"; nunca mostra lista vazia como se estivesse vazia de verdade.
- Service worker com o site em produção: chamadas `/api/` não passam por ele; com `VITE_SEM_SW=1` no build, o site desinstala o worker antigo.
- Ícone com tamanho `0192` ou `00512`: 404, igual a tamanho inexistente.
- Valor de multa acima do limite: mensagem que fala do limite, não "precisa ser maior que zero".

---

### Task 1: Back — rotas do app, ícone, erros e multas

**Files:**
- Modify: `backend/src/main/java/br/pucminas/aluguelcarros/seguranca/SecurityConfig.java` (linhas 65 e 87: `/api/app/**`)
- Modify: `backend/src/main/java/br/pucminas/aluguelcarros/app/AppController.java` (`tamanho`)
- Modify: `backend/src/main/java/br/pucminas/aluguelcarros/app/GeradorDeIcone.java`
- Modify: `backend/src/main/java/br/pucminas/aluguelcarros/exception/TratadorDeErros.java` (handler da linha 92)
- Modify: `backend/src/main/java/br/pucminas/aluguelcarros/locadora/MultaRequest.java` (e o que mais validar o valor)
- Modify: `backend/src/main/java/br/pucminas/aluguelcarros/locadora/BloqueioController.java`/`BloqueioService.java` (ordem das checagens)
- Test: os `*IT` existentes do app, das multas e dos bloqueios

- [ ] **Step 1: Testes que falham**
  - `GET /api/app/qualquer-coisa` sem token → 401 (antes: liberado). `GET /api/app/equipe.webmanifest` e `GET /api/app/icone-192.png` sem token → 200.
  - `GET /api/app/icone-0192.png` → 404; `GET /api/l/{slug}/icone-0512.png` → 404.
  - `POST` de multa com valor acima do limite → 400 com `mensagem` contendo "no máximo" (o limite atual do campo, em reais, com ponto de milhar). Valor 0 continua com a mensagem de "maior que zero".
  - Criar bloqueio com corpo inválido num carro de outra locadora → 404 (hoje 400).
- [ ] **Step 2: Rodar e ver falhar** — `mvn -o -q test -Dtest='AppIT,ManutencaoMultaIT,BloqueioIT'` (ajuste aos nomes reais das classes).
- [ ] **Step 3: Implementar**
  - SecurityConfig: liberar só `GET /api/app/equipe.webmanifest` e `GET /api/app/icone-*.png` (nas duas listas).
  - `tamanho`: regex `[1-9]\d{0,3}`.
  - GeradorDeIcone: ler da locadora o que o desenho precisa (nome, cor, bytes do logo) numa leitura curta e desenhar o PNG fora da transação. Se o método é `@Transactional`, separe em `dadosDoIcone(slug)` (transacional, somente leitura) e o desenho.
  - Validação do valor da multa: `@DecimalMax` (ou a checagem atual) com mensagem "O valor da multa pode ser no máximo R$ {limite}." usando o limite que já existe no código.
  - Bloqueio: conferir o carro (404 se de outra locadora) antes de validar o corpo. Se a validação é por `@Valid` no controller, troque por validação no service depois da busca do carro.
  - TratadorDeErros: no handler de `MissingServletRequestPartException`/`MultipartException`, registrar `log.warn("Envio malformado: {}", e.getMessage())` antes de responder 400.
- [ ] **Step 4: Rodar a suíte do back** — `mvn -o -q test`, exit 0.
- [ ] **Step 5: Commit** — `fix: rotas do app, ícone, multa acima do limite e bloqueio de outra locadora`

### Task 2: Front — "hoje" que anda e service worker

**Files:**
- Modify: `frontend/src/utils/datas.js`, `frontend/src/utils/datas.test.js`
- Create: `frontend/src/ui/useHoje.js`
- Modify: `frontend/src/equipe/Agenda.jsx:185`, `frontend/src/equipe/ManutencaoDoCarro.jsx:30`, `frontend/src/vitrine/SeletorDatas.jsx:29`, `frontend/src/pages/PedidosAgente.jsx` (painel do dia / `agora` da carga)
- Modify: `frontend/public/sw.js`, `frontend/src/main.jsx:18`

**Interfaces:**
- Produces: `msAteOProximoDia(agora: Date): number` em `utils/datas.js` — milissegundos até 00:00:00.000 do dia seguinte no fuso do computador, mais 1000 ms de folga. `useHoje(): Date` em `ui/useHoje.js` — devolve um `Date` que é trocado na virada do dia (setTimeout com `msAteOProximoDia`, reagendado) e quando a aba volta a ficar visível em outro dia (`visibilitychange`).

- [ ] **Step 1: Teste**
  ```js
  it('conta até a meia-noite seguinte, com 1 s de folga', () => {
    expect(msAteOProximoDia(new Date(2026, 11, 10, 23, 59, 0))).toBe(61_000)
    expect(msAteOProximoDia(new Date(2026, 11, 10, 0, 0, 0))).toBe(86_401_000)
  })
  ```
- [ ] **Step 2: Rodar e ver falhar** — `cd frontend && npx vitest run src/utils/datas.test.js`
- [ ] **Step 3: Implementar** `msAteOProximoDia` e `useHoje`. Trocar os `useState(() => ...new Date())` congelados das quatro telas por valores derivados de `useHoje()`. Na Agenda: se o início mostrado era o "hoje" antigo, ele acompanha o dia novo; se a pessoa navegou para outro período, fica onde está. No painel do dia (PedidosAgente), o resumo é buscado de novo na virada do dia.
- [ ] **Step 4: Service worker** — em `sw.js`, o `fetch` só chama `respondWith` para requisições do mesmo site que não começam com `/api/`. Em `main.jsx`: se `import.meta.env.VITE_SEM_SW === '1'`, em vez de registrar, desinstalar todos os registros (`navigator.serviceWorker.getRegistrations()` → `unregister()`). Documentar `VITE_SEM_SW` no README (seção do front).
- [ ] **Step 5:** `npm test && npm run lint && npm run build` passam.
- [ ] **Step 6: Commit** — `fix: telas abertas acompanham a virada do dia e service worker fora da API`

### Task 3: Front — avisos quando uma lista não carrega

**Files:**
- Modify: `frontend/src/vitrine/FotosVistoria.jsx`, `frontend/src/equipe/Vistoria.jsx`, `frontend/src/equipe/PrimeirosPassos.jsx`, `frontend/src/equipe/AdicionaisDaLocadora.jsx`, `frontend/src/pages/PedidosAgente.jsx` (caixa "Aprovar também o cliente" quando as configurações falham)
- Modify: `frontend/src/pages/MeusPedidos.jsx` (só se for preciso para o aviso das fotos)

- [ ] **Step 1:** Em cada tela, distinguir "carregando", "falhou" e "carregou". Na falha, mostrar o padrão de Global Constraints:
  - fotos da vistoria: "Não foi possível carregar as fotos da vistoria."
  - primeiros passos: "Não foi possível carregar os primeiros passos."
  - adicionais: "Não foi possível carregar os adicionais." — e não mostrar o formulário de novo adicional nem a lista vazia enquanto não carregar.
  - Pedidos: quando as configurações falham, no lugar da caixa que some, um texto curto junto do botão Aprovar: "Não foi possível carregar as configurações. Só o pedido será aprovado." com "Tentar de novo".
- [ ] **Step 2:** Se a decisão de estado ficar em função pura (ex.: `estadoDaCarga(carga)`), testar em `utils`. Caso contrário, `npm test && npm run lint && npm run build` passam.
- [ ] **Step 3: Commit** — `fix: telas avisam quando uma lista não carrega`

### Task 4: Front — agenda, manutenção e multas

**Files:**
- Modify: `frontend/src/equipe/Agenda.jsx`, `frontend/src/utils/agenda.js`, `frontend/src/utils/agenda.test.js`
- Modify: `frontend/src/equipe/ManutencaoDoCarro.jsx`, `frontend/src/utils/manutencao.js`, `frontend/src/utils/manutencao.test.js`
- Modify: `frontend/src/pages/Frota.jsx` / `frontend/src/utils/frota.js` (aviso calculado uma vez)

**Interfaces:**
- Produces: `periodoComoTexto(inicio: string 'AAAA-MM-DD', dias: number): string` em `utils/agenda.js` — ex. `('2026-12-10', 14)` → `"10 a 23 de dezembro"`; atravessando mês `('2026-12-25', 14)` → `"25 de dezembro a 7 de janeiro"`. `ordenarLembretes(lista): lista` em `utils/manutencao.js`, mesma ordem que o servidor devolve (ler `ManutencaoService`/repositório).

- [ ] **Step 1: Testes** de `periodoComoTexto` (os dois exemplos acima) e de `ordenarLembretes` (um lembrete novo com data anterior entra antes dos existentes).
- [ ] **Step 2: Ver falhar**, implementar, ver passar.
- [ ] **Step 3: Tela**
  - Subtítulo da agenda usa `periodoComoTexto` em vez de "próximos 14 dias" fixo.
  - Legenda da agenda ganha "Devolvido" e "Atrasado", com as mesmas classes que as barras já usam.
  - Corrigir o comentário que fala em "cache da sessão" para dizer o que o código faz.
  - Agenda → Pedidos: o link leva o filtro no endereço e a busca de Pedidos lê do endereço quando ele muda (sem ficar fora de sincronia).
  - Lembrete novo entra na lista com `ordenarLembretes`.
  - Frota: o aviso de manutenção/multa é calculado uma vez por renderização (um `useMemo` ou uma função só).
- [ ] **Step 4:** `npm test && npm run lint && npm run build`.
- [ ] **Step 5: Commit** — `fix: agenda mostra o período e a legenda completa, lembrete novo entra em ordem`

### Task 5: Front — vitrine

**Files:**
- Modify: `frontend/src/vitrine/PaginaCarro.jsx`, `frontend/src/vitrine/GaleriaFotos.jsx`, `frontend/src/estilos/tokens.css`, `frontend/src/estilos/base.css` (ou onde estiver `#f7f9fb`)

- [ ] **Step 1:** Página do carro mostra, perto do botão de pedir, um bloco "Retirada e devolução" com o `endereco` da locadora (já vem em `LocadoraPublicaResponse.endereco`, no contexto da vitrine). Sem endereço cadastrado, o bloco não aparece.
- [ ] **Step 2:** Galeria: as miniaturas/setas são `button` focáveis, com `aria-label` "Foto N de M", setas ← → trocam a foto quando a galeria tem foco, e a foto volta para a primeira quando o carro muda (`key` ou efeito no id do carro).
- [ ] **Step 3:** `#f7f9fb` vira um token (`--ac-fundo-suave` ou o nome que combinar com `tokens.css`), usado no lugar do valor fixo.
- [ ] **Step 4:** `npm test && npm run lint && npm run build`.
- [ ] **Step 5: Commit** — `feat: endereço de retirada na página do carro e galeria pelo teclado`

### Task 6: Adicionais

**Files:**
- Modify: `frontend/src/equipe/AdicionaisDaLocadora.jsx`, `frontend/src/utils/adicionais.js`, `frontend/src/utils/adicionais.test.js`
- Modify: `frontend/src/pages/MeusPedidos.jsx` (rótulo "com desconto")
- Modify: back do pedido do cliente (`cliente/PedidoClienteService.java`) para a alteração de datas
- Test: `adicionais.test.js` e o `*IT` de adicionais/pedido do cliente

- [ ] **Step 1: Testes**
  - Front: o limite de 10 testado pela função que decide se pode criar mais (`podeCriarAdicional(lista)` ou a que existir), não só pela constante; `lerReais('1.000,00')` aceito como 1000 no formulário de adicional.
  - Back: cliente altera só as datas de um pedido cujo adicional foi desativado depois → 200, o adicional continua no pedido com o preço já gravado. Enviando a lista de adicionais com o desativado → continua 400 "Adicional indisponível".
- [ ] **Step 2:** Ver falhar, implementar, ver passar.
  - O botão ativar/desativar monta o corpo pela mesma função do formulário (sem mandar o valor como texto cru).
  - Em Meus pedidos, quando há adicionais, o total não se chama "com desconto"; usar "Total" e, se houver desconto, a linha do desconto separada.
- [ ] **Step 3:** Suítes do back e do front passam.
- [ ] **Step 4: Commit** — `fix: adicionais — botão de ativar, alteração de datas e rótulo do total`

### Task 7: Testes que faltam no back

**Files:** só testes em `backend/src/test/java/...` (classes `*IT` existentes de pedidos da equipe, devolução, regras/desconto).

- [ ] **Step 1:** Escrever:
  - aprovar pedido sem "aprovar também o cliente" com cliente BLOQUEADO → a resposta atual documentada (ler o código e afirmar o comportamento atual).
  - devolução com km quando a retirada não registrou km → aceita, sem cálculo de km extra.
  - regras do aluguel e descontos da locadora A não aparecem na vitrine nem no pedido da locadora B.
- [ ] **Step 2:** Se algum teste revelar defeito, corrigir no mesmo commit e dizer no relatório.
- [ ] **Step 3: Commit** — `test: casos que faltavam de aprovação, devolução e isolamento das regras`

### Task 8: Backlog e README

**Files:** `docs/superpowers/backlog-pos-etapa1.md`, `README.md`

- [ ] **Step 1:** Riscar (`~~...~~ Resolvido: ...`) cada item resolvido nesta leva, e também os que já estavam resolvidos mas continuavam abertos: "falhas da FIPE, do CEP e do CNPJ não são registradas" (já há `FalhaDeConsulta`), "Excluir um carro sem pedidos apaga as multas" e "A foto da retirada enviada com o pedido já devolvido fica fixa" (corrigidos na revisão final da terceira leva), "1.000,00 é recusado" (se a Task 6 confirmou).
- [ ] **Step 2:** Nova seção "Quarta leva (dezembro de 2026)" com um parágrafo do que mudou e "Decisões do dono para revisar" com as decisões tomadas nesta leva.
- [ ] **Step 3: Commit** — `docs: quarta leva`
