# Plano de implementação: melhorias rápidas e preparo para produção

> **Para agentes:** SUB-SKILL OBRIGATÓRIA: use superpowers:subagent-driven-development para executar este plano tarefa por tarefa.

**Objetivo:** fazer, sem depender do dono do produto, as melhorias da lista de 27/11/2026 que ele aprovou ("gostei da maioria") e as pendências "Antes de produção" do backlog.

**Origem:**
- Pedido do dono em 03/12/2026: "pode ir fazendo tudo que você dá conta de fazer, sem que eu precise mexer".
- Lista de melhorias aprovada na conversa de 27/11/2026, itens 1, 2, 3, 4, 10, 12, 13, 19 e 20.
- `docs/superpowers/backlog-pos-etapa1.md`, seção "Antes de produção".

Não existe spec separada. As decisões abaixo fazem o papel dela e foram tomadas pelo Claude com a delegação do dono.

**Tecnologia:**
- Back-end: Spring Boot 4, Java 25, PostgreSQL, Flyway e H2 nos testes.
- Front-end: React 19 com Vite e vitest.

## Decisões (escolha do Claude, com delegação do dono)

1. **Esqueci a senha:** sem e-mail. A tela de entrar ganha o link "Esqueci minha senha", que abre o WhatsApp da locadora com a mensagem "Olá, {locadora}! Esqueci minha senha do site. Pode me ajudar?". A mensagem não leva CPF nem outro dado. A equipe gera uma senha provisória em Clientes e manda pelo WhatsApp.
2. **Senha provisória:** 8 caracteres do alfabeto `ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789`, sorteados com `SecureRandom`. A senha aparece uma única vez para a equipe e nunca fica em log.
3. **Trocar a senha invalida as sessões antigas:** o `Usuario` ganha `senhaAlteradaEm`, e um token emitido antes dessa data é recusado com 401. Vale para troca de senha pelo perfil e para senha provisória.
4. **Limite de tentativas de login:** são 5 falhas em 15 minutos, contadas por conta (CPF+slug ou e-mail) e por IP. Na 6ª, a resposta é 429 com "Muitas tentativas. Espere 15 minutos e tente de novo.". O contador fica em memória, numa instância só, o que basta por enquanto. Login certo zera o contador da conta.
5. **Equipe:** o dono cadastra atendentes (nome, e-mail e senha inicial de no mínimo 6 caracteres) e pode desativar e reativar. Atendente desativado não entra. O próprio dono não pode ser desativado. O e-mail é gravado e comparado sempre em minúsculas.
6. **Aba do navegador:** na vitrine, o título é o nome da locadora e o ícone é o logo dela, quando existir. Na equipe, o título é "{locadora} · Equipe". A prévia de link do WhatsApp (og:) precisa de renderização no servidor e fica fora.
7. **Meus aluguéis:** a tela ganha as seções "Próximos" (EM_ANALISE, APROVADO e RETIRADO, com a retirada mais próxima primeiro) e "Anteriores" (DEVOLVIDO, CANCELADO e REPROVADO, com o mais recente primeiro).
8. **Painel do dia:** no topo de Pedidos da equipe aparecem três números clicáveis, que filtram a lista: "Retiradas hoje", "Devoluções hoje" e "Esperando resposta".
9. **Aviso de pedido novo:** o item "Pedidos" do menu mostra quantos pedidos estão EM_ANALISE, atualizado a cada 60 s, e o título da aba ganha o prefixo "(N) ".
10. **Lembrete de retirada:** um pedido APROVADO com retirada até 2 dias à frente ganha o botão "Lembrar pelo WhatsApp", com a mensagem "Olá, {nome}! Lembrete da {locadora}: a retirada do {carro} é {data e hora}. Qualquer dúvida, é só responder aqui.". Pedido sem celular (conta excluída) não mostra o botão.
11. **Bloqueio por datas:** o carro pode ser bloqueado entre duas datas, com motivo (por exemplo, "Revisão"). Enquanto bloqueado, não aparece como livre nem aceita pedidos nessas datas. Um bloqueio não pode cobrir um pedido EM_ANALISE, APROVADO ou RETIRADO; nesse caso aparece "Já existe aluguel nessas datas. Cancele ou mude o pedido antes de bloquear.". Atendente e dono podem bloquear.
12. **QR code da vitrine:** na Configuração da locadora aparece o QR code do endereço da vitrine, com o botão "Baixar QR code (PNG)", gerado no front com a biblioteca `qrcode@1.5.4`.

## Restrições globais

- Tudo o que o usuário vê, os comentários e os commits ficam em português. Cada commit termina com `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- Nunca mostrar valores de `backend/.env`. Não alterar as migrações V1 a V6 nem o seed V900. As migrações novas começam em V7 e têm DEFAULT nas colunas NOT NULL novas de tabelas existentes.
- **Ambiente:**
  - back-end na 8081: `cd backend && mvn -o -q spring-boot:run -Dspring-boot.run.profiles=dev,local -Dspring-boot.run.arguments=--server.port=8081`, em segundo plano;
  - front em http://localhost:5175, com `API_PORT=8081`;
  - Maven sempre com `-o`;
  - as portas 8080 e 5173 são de outro projeto e não podem ser tocadas.
- **Dados do banco local:** nunca apagar pedidos, clientes, fotos nem contratos existentes. Clientes de teste: CPF 71460238001 e 38512099402, senha teste123. As credenciais da equipe ficam no seed V900 e não podem ser escritas em relatório.

## Foco da revisão

1. **Senha provisória:** a senha não pode aparecer em log, em resposta de listagem, nem no relatório de teste.
2. **Limite de login:** um IP não pode travar a conta de outra pessoa para sempre. O bloqueio expira em 15 minutos, e o teste prova isso com o relógio de teste.
3. **Token antigo depois da troca de senha:** é recusado. O token novo, emitido na própria troca, continua valendo. Cuidado com a precisão de segundos do `iat`.
4. **Bloqueio por datas:** entra na mesma regra de ocupação que a vitrine e o pedido usam (`regras/Ocupacao`, `DisponibilidadeService`), incluindo o intervalo entre aluguéis, e não pode criar consultas N+1 na vitrine.
5. **Equipe desativada:** o token de um atendente desativado deixa de valer na hora, com a mesma regra do item 3 (gravar `senhaAlteradaEm` ao desativar).

---

### Task 1: Segurança antes de produção (back-end)

**Arquivos:**
- `seguranca/` (AuthController, TokenService, a configuração do JWT e um `LimiteDeTentativas.java` novo);
- `model/Usuario.java`;
- a migração `V7__senha_alterada.sql`;
- `cliente/PerfilClienteService.java` e `vitrine/VitrineService.java` (o limite de 72 bytes);
- `consultas/` (os logs);
- `backend/.env.example` (novo, só com nomes de variáveis).

**Requisitos:**
- **Decisão 3:**
  - coluna `senha_alterada_em timestamp` (pode ser nula; nulo quer dizer "nunca trocou");
  - o token só vale se `iat >= senhaAlteradaEm` truncada para segundos;
  - quem troca a senha pelo perfil recebe um token novo na resposta, ou o front volta a entrar sozinho (verifique o que o front espera e mantenha o perfil funcionando).
- **Decisão 4**, com a mensagem exata.
- **Senha com mais de 72 bytes em UTF-8:** o cadastro e a troca de senha devolvem 400 com "A senha pode ter no máximo 72 caracteres".
- **E-mail da equipe em minúsculas** no login, comparado com `lower()`.
- **Falhas da FIPE, do CEP e do CNPJ:** vão para o log em `WARN`, com o serviço e o status, sem dado pessoal.
- **`backend/.env.example`:** traz todas as variáveis que o `application*.properties` lê, com valores vazios ou de exemplo, e um comentário por variável. Cite `FIPE_TOKEN`.

**Testes:**
- a 6ª tentativa errada dá 429;
- depois de 15 minutos no relógio de teste, volta a responder 401 ou 200;
- login certo zera o contador;
- o token antigo dá 401 depois da troca de senha;
- uma senha de 73 bytes acentuada dá 400 com a mensagem;
- `Equipe@Estrela.com` entra.

**Commit:** `feat(seguranca): limite de login, sessão nova ao trocar senha e ajustes antes de produção`

### Task 2: Equipe e senha provisória (back-end e front-end)

**Arquivos:**
- back-end: `locadora/EquipeController.java`, `locadora/EquipeService.java`, os DTOs, `Funcionario` (`ativo boolean NOT NULL DEFAULT true`, migração V8), `locadora/ClienteLocadoraController.java` e um service de senha provisória;
- front-end: `equipe/Equipe.jsx` (nova), `pages/Clientes.jsx`, `pages/Login.jsx`, `services/api.js`, `utils/equipe.js` (o menu "Equipe" só para o dono) e `App.jsx`.

**Rotas** (todas só para o DONO, exceto a senha provisória, que vale para os dois papéis):
- `GET /api/locadora/equipe` lista `{id, nome, email, papel, ativo}`;
- `POST /api/locadora/equipe` recebe `{nome, email, senha}` e cria um ATENDENTE. Um e-mail repetido em qualquer locadora dá 400 "Já existe alguém da equipe com este e-mail";
- `PATCH /api/locadora/equipe/{id}/ativo` recebe `{ativo}`. Desativar o DONO dá 400 "O dono não pode ser desativado". Desativar grava `senhaAlteradaEm` (decisão 5);
- `POST /api/locadora/clientes/{id}/senha-provisoria` devolve `{senha}`. A senha sai só nessa resposta, grava `senhaAlteradaEm`, e o cliente tem que ser da locadora.

**Login:** um atendente inativo recebe a mesma resposta de credencial inválida.

**Front:**
- **Tela Equipe:** a lista, o formulário "Adicionar atendente" e o botão "Desativar" ou "Reativar", com o `Confirmar` existente.
- **Clientes:** o botão "Gerar senha provisória" (com confirmação). Depois de gerar, aparece a caixa "Senha provisória: XXXX" e o botão "Mandar pelo WhatsApp", com a mensagem "Olá, {nome}! Sua senha provisória do site da {locadora} é {senha}. Entre e troque em Meu perfil.". O botão só aparece quando há celular. A senha some ao sair da tela.
- **Login do cliente:** o link "Esqueci minha senha" (decisão 1), que só aparece quando a locadora tem WhatsApp.

**Testes:**
- back-end: CRUD da equipe, isolamento entre locadoras, inativo não entra, a senha provisória funciona no login e invalida o token antigo, e o atendente não consegue usar `/equipe`;
- front-end: utils da mensagem e do menu.

Confira tudo no navegador.

**Commit:** `feat: equipe da locadora e senha provisória`

### Task 3: Vitrine e área do cliente (front-end)

**Arquivos:** `utils/tema.js` (ou um util novo de aba), `vitrine/LayoutVitrine.jsx`, `equipe/LayoutEquipe.jsx`, `pages/MeusPedidos.jsx`, `utils/aluguel.js` e os testes.

**Requisitos:**
- **Decisões 6 e 7.**
- **Ícone da aba:** usa a URL pública do logo. Sem logo, volta ao `favicon.svg`. Ao sair da vitrine, o título volta para "AlugaCar".
- **Aviso de "Contrato enviado":** não reaparece ao recarregar Meus aluguéis. Limpe o state com `navigate(location.pathname, { replace: true, state: null })` depois de mostrar.

**Testes:** `separarAlugueis(pedidos) -> { proximos, anteriores }` com a ordenação da decisão 7, e `tituloDaAba(...)`.

**Commit:** `feat(frontend): aba com a marca da locadora e aluguéis próximos e anteriores`

### Task 4: Painel do dia, aviso de pedido novo e lembrete (back-end e front-end)

**Arquivos:**
- back-end: `GET /api/locadora/pedidos/resumo-do-dia`, que devolve `{retiradasHoje, devolucoesHoje, esperandoResposta}`, nos dois papéis. Use `Clock`, com contagens por consulta agregada, sem carregar a lista.
- back-end: o filtro da listagem de pedidos ganha `dia=retirada|devolucao` (hoje) além do `status` que já existe.
- front-end: `pages/PedidosAgente.jsx`, `equipe/LayoutEquipe.jsx`, `utils/equipe.js` e `utils/whatsapp.js`.

**Requisitos:**
- **Decisões 8, 9 e 10.**
- **Retiradas hoje:** pedidos APROVADO com retirada hoje.
- **Devoluções hoje:** pedidos RETIRADO com devolução hoje.
- **Esperando resposta:** pedidos EM_ANALISE.
- **Contagem no menu:** a mesma rota, a cada 60 s, só com a aba visível (`document.visibilityState`).

**Testes:**
- back-end: as contagens com o relógio fixo;
- front-end: `mensagemLembrete(...)` e `mostraLembrete(pedido, agora)` (true até 2 dias antes, false sem celular ou fora do APROVADO).

**Commit:** `feat: painel do dia, aviso de pedido novo e lembrete pelo WhatsApp`

### Task 5: Bloqueio do carro por datas (back-end e front-end)

**Arquivos:**
- back-end: a migração V9 `bloqueios_automovel` (`id`, `automovel_id` FK, `inicio timestamp`, `fim timestamp`, `motivo varchar(80)`, `criado_em`, `criado_por_id`), a entidade e o repositório, `regras/Ocupacao` e `pedido/DisponibilidadeService`, `vitrine/VitrineService`, e as rotas `GET/POST /api/locadora/automoveis/{id}/bloqueios` e `DELETE /api/locadora/automoveis/{id}/bloqueios/{bloqueioId}`.
- front-end: a seção "Bloquear datas" no formulário do carro já salvo (`components/FormAutomovel.jsx` ou um componente novo em `equipe/`), com a lista dos bloqueios futuros e o botão "Tirar bloqueio".

**Requisitos:**
- **Decisão 11.**
- `fim` precisa ser depois de `inicio`, senão aparece "A data final precisa ser depois da inicial".
- O motivo é obrigatório, de 3 a 80 caracteres.
- Na vitrine, o carro bloqueado aparece como ocupado, com "Livre a partir de" calculado igual a um aluguel. Use a mesma regra, sem duplicar a lógica.
- Um pedido que cai dentro do bloqueio é recusado com a mesma mensagem de carro ocupado que já existe.
- Os bloqueios da página da vitrine são buscados em lote.

**Testes:**
- bloqueio sobre um pedido ativo dá 400;
- a vitrine mostra ocupado nas datas;
- o pedido nas datas é recusado;
- tirar o bloqueio libera;
- isolamento entre locadoras;
- `ConsultasPorPaginaIT` continua passando.

**Commit:** `feat: bloquear carro por datas`

### Task 6: QR code, limpeza do repositório e documentação

**Arquivos:**
- `frontend/package.json` (`qrcode@1.5.4`) e `equipe/ConfiguracaoLocadora.jsx` (ou um componente novo `equipe/QrCodeVitrine.jsx`);
- `.gitignore` e o índice do git;
- `README.md` e `docs/superpowers/backlog-pos-etapa1.md`.

**Requisitos:**
- **Decisão 12:** o QR code aponta para `{window.location.origin}/l/{slug}`. Escreva a URL embaixo e um texto de uso: "Imprima e cole no balcão ou nos carros. O cliente aponta a câmera e abre a sua vitrine.".
- **Limpeza:**
  - rode `git rm --cached .DS_Store`, porque o arquivo está no `.gitignore` mas já é rastreado;
  - acrescente `.playwright-mcp/` ao `.gitignore`.
- **Documentação:**
  - no README, descreva as funcionalidades novas e as rotas novas;
  - no backlog, marque o que foi resolvido em "Antes de produção" e as melhorias feitas;
  - registre os Minor adiados deste plano.

**Commit:** `feat: QR code da vitrine, limpeza do repositório e documentação`
