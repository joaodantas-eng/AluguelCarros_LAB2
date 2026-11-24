# Etapa 2: site com o design novo — plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Objetivo:** aplicar o design "Chaveiro da Locadora" no site inteiro (vitrine pública do cliente e área da equipe). Para isso o plano acrescenta ao back-end:

- fotos dos carros e logo da locadora;
- cor escolhida numa lista;
- caução, itens incluídos e ar-condicionado no carro;
- regras de aluguel;
- três jeitos de aprovar.

**Arquitetura:**

- **Back-end:** ganha uma migração V4 com os campos novos. Fotos e logo ficam no banco, em `bytea`, e saem por URLs públicas da vitrine. Os novos serviços ficam ao lado dos atuais, por área: `vitrine/`, `locadora/`, `cliente/`, `midia/`.
- **Front-end:** é reconstruído sobre tokens CSS do `DESIGN.md`. A cor de cada locadora entra como variáveis CSS, aplicadas a partir de um objeto `tema` que o back-end calcula. A vitrine abre sem login. As datas escolhidas vivem na URL (`?retirada=…&devolucao=…`).

**Tecnologias:**

- **Back-end:** Java 25, Spring Boot 4, Spring Data JPA, Flyway, PostgreSQL. Os testes usam H2, MockMvc e AssertJ.
- **Front-end:** React 19, React Router 7, Vite 8, CSS puro. Entram duas dependências novas:
  - `@fontsource/sora`, para a fonte;
  - `vitest` (só em desenvolvimento), para as funções puras do front.

**Spec:** `docs/superpowers/specs/2026-11-24-etapa2-design-novo-design.md`. Ler também:

- `DESIGN.md`: tokens, componentes e regras com nome, como "Dois Donos", "Branco Garantido" e "Etiqueta Tem Nome";
- `docs/mockups/vitrine-chaveiro.html`: as 4 telas do cliente, que servem de referência visual.

## Restrições globais

- **Idioma:** todo texto na tela, mensagem de erro, nome de classe Java, comentário e mensagem de commit é em português. Nos commits: `feat:`/`fix:`/`docs:` + texto em português + a linha `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- **Erros da API:** sempre `{ "mensagem": "..." }`, pelo `TratadorDeErros`. Os códigos são:

| Situação | Código |
|---|---|
| Regra de negócio quebrada (`RegraNegocioException`) | 400 |
| Recurso não encontrado | 404 |
| Acesso negado | 403 |

- **Isolamento entre locadoras:** nenhuma rota devolve foto, logo, carro, cliente ou pedido de outra locadora. Uma rota pública recebe o slug e confere que o recurso pertence a ele. Se não pertencer, responde 404.
- **LGPD:** o site nunca recebe nem guarda documento pessoal. As únicas imagens aceitas são foto de carro e logo.
- **Arquivos aceitos:** JPEG, PNG ou WebP, conferidos pelos primeiros bytes (os "bytes mágicos"), nunca pelo nome ou pelo `Content-Type`. Limites de tamanho:

| Arquivo | Limite |
|---|---|
| Foto de carro | 5 MB |
| Logo | 1 MB |
| Fotos por carro | no máximo 8 |

- **Cores da locadora:** só as da enum `CorLocadora` (Task 1). Os valores de azul, vermelho e petróleo são exatamente os do `DESIGN.md`.
- **Tipografia e cores do front:** só Sora, servida pelo `@fontsource/sora`, sem Google Fonts. Os tokens vêm do `DESIGN.md`, e as cores de categoria nunca pintam botão.
- **Tamanho mínimo:** nenhum texto menor que 12px, e alvos de toque com pelo menos 38px.
- **Testes:**
  - os 132 testes existentes continuam passando;
  - `mvn -q test` (em `backend/`) roda limpo;
  - `npm run lint` e `npm run build` (em `frontend/`) não dão erro.
- **Fuso:** `America/Sao_Paulo`, como na etapa 1. O "agora" vem do `Clock` injetado. Nos testes, use `RelogioDeTesteConfig`.

## Foco da revisão

1. **Foto pedida com o slug de outra locadora** (`/api/l/outra/fotos/{id}`) responde 404. Teste: Task 3.
2. **Arquivo com nome `.jpg` que na verdade é PDF ou texto** é recusado com 400 e a mensagem "Envie uma foto em JPEG, PNG ou WebP". Teste: Task 3.
3. **Cliente bloqueado tenta enviar pedido:** recebe 400 com a mensagem "Seu cadastro está bloqueado. Fale com a locadora pelo WhatsApp.", e nenhum pedido é criado. Teste: Task 2.
4. **Datas inválidas na URL da vitrine** (texto qualquer, ou devolução antes da retirada): a vitrine troca pelas datas sugeridas e não quebra. Teste: Task 5 (`lerDatas`).
5. **Carro alugado por outra pessoa entre o cadastro e o pedido:** a conta continua criada e logada, e a tela mostra o erro da API com "Ver outros carros". Verificação manual: Task 7, Step 6.

---

## Tarefas do back-end

### Task 1: Migração V4, enums novos e configurações da locadora

**Arquivos:**
- Criar: `backend/src/main/resources/db/migration/V4__design_novo.sql`
- Criar: `model/CorLocadora.java`, `model/ModoAprovacao.java`, `model/SituacaoCliente.java`, `locadora/CorResponse.java`, `vitrine/TemaResponse.java`
- Modificar: `model/Locadora.java`, `model/Automovel.java`, `model/Cliente.java`
- Modificar: `locadora/ConfiguracoesRequest.java`, `locadora/ConfiguracoesResponse.java`, `locadora/ConfiguracoesService.java`, `locadora/ConfiguracoesController.java`
- Modificar: `vitrine/LocadoraPublicaResponse.java`
- Teste: `backend/src/test/java/br/pucminas/aluguelcarros/locadora/ConfiguracoesIT.java` (novo)
- Teste: ajustar `EsquemaIT` e `FrotaIT`, se eles comparam os campos de configuração

Todos os caminhos Java ficam em `backend/src/main/java/br/pucminas/aluguelcarros/`.

**Interfaces:**

- **Produz** `enum CorLocadora`. Cada valor guarda `String brand, brandDeep, brandSoft, onBrand2` e tem `String nome()` para exibir. Os 6 valores:
  - `AZUL("Azul", "#1A5FD0", "#154DAA", "#DCE8FD", "#E3ECFF")`
  - `VERMELHO("Vermelho", "#C8102E", "#9E0C24", "#FADDE2", "#FFE6EA")`
  - `PETROLEO("Petróleo", "#0F5E66", "#0A474D", "#D6ECEE", "#DDF0F2")`
  - mais 3 que o implementador escolhe: `VERDE`, `ROXO` e `GRAFITE`.

  Os 3 escolhidos precisam passar na regra "Branco Garantido": branco sobre `brand` com contraste ≥ 4.5:1, e `onBrand2` sobre `brand` também ≥ 4.5:1. Os métodos:
  - `static Optional<CorLocadora> porHex(String hex)`: compara ignorando maiúsculas e minúsculas;
  - `static CorLocadora padrao()`: devolve `AZUL`.
- **Produz** `enum ModoAprovacao { POR_PEDIDO, POR_CLIENTE, MISTO }` e `enum SituacaoCliente { AGUARDANDO, APROVADO, BLOQUEADO }`.
- **Produz** `record TemaResponse(String brand, String brandDeep, String brandSoft, String onBrand2)` com `static TemaResponse de(CorLocadora c)`.
- **Produz** `record CorResponse(String codigo, String nome, TemaResponse tema)`, em que `codigo` é o nome da enum.
- **Campos novos em `Locadora`:**
  - `ModoAprovacao modoAprovacao` (padrão `POR_PEDIDO`);
  - `String regrasAluguel` (pode ser nulo);
  - `byte[] logo`, `String logoTipo` e `LocalDateTime logoAtualizadoEm` (os três podem ser nulos).

  Os bytes do logo usam carregamento LAZY. Use `@Basic(fetch = LAZY)` ou uma tabela separada `locadora_logo`, à escolha do implementador. A condição é que listar locadoras não leia os bytes.
- **Campos novos em `Automovel`:**
  - `BigDecimal caucao` (pode ser nulo);
  - `List<String> itensIncluidos`, em `@ElementCollection` com `@OrderColumn`, na tabela `automovel_itens_incluidos(automovel_id, ordem, item varchar(60))`;
  - `boolean arCondicionado` (padrão `false`);
  - `boolean aprovacaoPropria` (padrão `false`).
- **Campo novo em `Cliente`:** `SituacaoCliente situacao` (padrão `AGUARDANDO`).
- **`ConfiguracoesRequest` muda:**
  - `corPrincipal` sai e entra `@NotBlank String cor`, com o código da enum (como `"AZUL"`). Código desconhecido dá 400 com a mensagem "Escolha uma das cores da lista".
  - `logoUrl` sai (o logo passa a ir por envio de arquivo, na Task 3).
  - Entram `@NotNull ModoAprovacao modoAprovacao` e `@Size(max = 5000, message = "As regras podem ter no máximo 5000 caracteres") String regrasAluguel`. Regras em branco são gravadas como nulo.
- **`ConfiguracoesResponse` e `LocadoraPublicaResponse`:**
  - Ganham `String cor` (o código), `TemaResponse tema`, `ModoAprovacao modoAprovacao` e `String regrasAluguel`.
  - O `logoUrl` passa a ser calculado: `"/api/l/{slug}/logo?v={logoAtualizadoEm em epoch segundos}"` quando há logo, e `null` quando não há.
  - O campo `corPrincipal` continua na resposta, com o hex de `brand`, para não quebrar o front atual até a Task 5.
- **Produz** `GET /api/locadora/configuracoes/cores` → `List<CorResponse>`, na ordem da enum. Dono e atendente podem chamar.

**Regras da migração V4**, que precisa rodar em PostgreSQL e em H2:

- `ALTER TABLE` adicionando as colunas acima, com os padrões dos campos.
- `UPDATE locadoras SET cor_principal = '#1A5FD0'` quando a cor não estiver entre os 6 hex de `brand`.
- `UPDATE clientes SET situacao = 'APROVADO'` para quem tem algum pedido `DEVOLVIDO`. Os demais ficam `AGUARDANDO`.
- Cria a tabela `automovel_itens_incluidos`.

**Passos:**

- [ ] **Step 1: escrever os testes que devem falhar, em `ConfiguracoesIT`**

```java
@Test void donoSalvaCorDaLista() // PUT com cor "PETROLEO" → 200; GET /api/l/{slug} → tema.brand == "#0F5E66", cor == "PETROLEO"
@Test void corForaDaListaDa400() // cor "ROSA" → 400, $.mensagem == "Escolha uma das cores da lista"
@Test void listaDeCoresTemSeisComContraste() // GET /cores → 6 itens; para cada um, contraste(#FFFFFF, brand) >= 4.5 e contraste(onBrand2, brand) >= 4.5 (função de contraste WCAG no próprio teste)
@Test void regrasEmBrancoViramNulo() // regrasAluguel "   " → GET devolve regrasAluguel null
@Test void modoAprovacaoSalvo() // modoAprovacao "MISTO" → GET /api/l/{slug} → modoAprovacao "MISTO"
@Test void atendenteNaoAlteraConfiguracoes() // PUT com token de ATENDENTE → 403
@Test void semLogoLogoUrlNulo() // GET /api/l/{slug} → logoUrl null
```

- [ ] **Step 2: rodar e conferir que falham.** Comando: `cd backend && mvn -q test -Dtest=ConfiguracoesIT`. Esperado: FALHA por compilação ou por asserção.
- [ ] **Step 3: implementar** a migração, as enums, os campos, os records e o serviço, conforme as interfaces acima.
- [ ] **Step 4: rodar a suíte inteira.** Comando: `cd backend && mvn -q test`. Esperado: todos os testes passam, os 132 antigos e os novos. Ajuste os testes antigos que mandavam `corPrincipal` ou `logoUrl` no PUT de configurações, trocando por `cor`.
- [ ] **Step 5: conferir no banco local.** Reinicie o back-end com os perfis `dev,local`. Esperado no log: `Migrating schema "public" to version "4 - design novo"`, sem erro.
- [ ] **Step 6: commit**, com a mensagem `feat: cor da lista, modo de aprovação e regras da locadora`.

---

### Task 2: Jeitos de aprovar, situação do cliente, regras no pedido, desativar e reativar carro

**Arquivos:**
- Modificar: `cliente/PedidoClienteService.java`, `cliente/PedidoRequest.java`, `cliente/PerfilResponse.java`
- Modificar: `locadora/PedidoLocadoraService.java`, `locadora/AvaliacaoRequest.java`
- Modificar: `locadora/ClienteLocadoraController.java`, `locadora/ClienteResumoResponse.java`
- Modificar: `locadora/AutomovelLocadoraService.java`, `locadora/AutomovelLocadoraController.java`, `locadora/AutomovelRequest.java`, `locadora/AutomovelLocadoraResponse.java`
- Modificar: `dto/PedidoResponse.java`
- Criar: `locadora/SituacaoClienteRequest.java`, `regras/Aprovacao.java`
- Teste: `regras/AprovacaoTest.java` (novo, teste unitário), `cliente/PedidoClienteIT.java`, `locadora/PedidoLocadoraIT.java`, `locadora/FrotaIT.java`

**Interfaces:**

- **Consome:** `ModoAprovacao`, `SituacaoCliente` e os campos novos da Task 1.
- **Produz** `final class Aprovacao` com o método `static boolean saiAprovado(ModoAprovacao modo, SituacaoCliente situacao, boolean carroPedeAprovacaoPropria)`. A regra:
  - `POR_PEDIDO`: devolve `false`;
  - `POR_CLIENTE`: devolve `situacao == APROVADO`;
  - `MISTO`: devolve `situacao == APROVADO && !carroPedeAprovacaoPropria`.
- **`PedidoRequest` ganha** `Boolean aceitouRegras`.
- **`PedidoClienteService.criar`:**
  1. Se o cliente estiver `BLOQUEADO`, lança `RegraNegocioException("Seu cadastro está bloqueado. Fale com a locadora pelo WhatsApp.")` antes de qualquer outra checagem.
  2. Se a locadora tiver `regrasAluguel` não nulo e `aceitouRegras` não for `true`, lança `RegraNegocioException("Aceite as regras de aluguel da locadora para enviar o pedido")`.
  3. Se `Aprovacao.saiAprovado(...)` devolver `true`, o status nasce `APROVADO`, com `avaliadoPor = null` e `parecer = "Aprovado automaticamente: cliente já aprovado"`. Se não, nasce `EM_ANALISE`.

  A disponibilidade do carro é conferida igual nos dois casos.
- **`AvaliacaoRequest` ganha** `Boolean aprovarCliente`. Quando a avaliação aprova o pedido e `aprovarCliente == true`, o cliente vira `APROVADO`. Isso vale em qualquer modo, e `null` conta como `false`. A caixa que vem marcada fica por conta do front.
- **`PedidoResponse`:**
  - ganha `SituacaoCliente situacaoCliente`, preenchido só em `paraEquipe`;
  - ganha `BigDecimal caucao`, copiado do carro no momento da resposta.

  Aproveite e resolva a pendência "`paraEquipe` monta o record duas vezes".
- **`PerfilResponse` ganha** `SituacaoCliente situacao`.
- **Produz** `PATCH /api/locadora/clientes/{id}/situacao`, com corpo `record SituacaoClienteRequest(@NotNull SituacaoCliente situacao)`:
  - aceita só `APROVADO` ou `BLOQUEADO`; `AGUARDANDO` dá 400 com "Escolha aprovar ou bloquear";
  - dono e atendente podem chamar;
  - cliente de outra locadora dá 404;
  - devolve `ClienteResumoResponse`, que ganha o campo `situacao`.
- **`AutomovelRequest` e `AutomovelLocadoraResponse` ganham:**
  - `BigDecimal caucao`: pode ser nulo, `@DecimalMin("0")`;
  - `List<String> itensIncluidos`: no máximo 10 itens, cada item com 1 a 60 caracteres depois do `trim`; itens vazios são descartados;
  - `boolean arCondicionado`;
  - `boolean aprovacaoPropria`.

  Mensagens de erro:
  - "Inclua no máximo 10 itens";
  - "Cada item pode ter no máximo 60 caracteres".
- **Desativar carro** (o caminho atual de `excluir` quando o carro tem pedidos): os pedidos dele em `EM_ANALISE` ou `APROVADO` passam para `CANCELADO`, com `parecer = "Carro retirado da frota"`.
- **Produz** `POST /api/locadora/automoveis/{id}/reativar`:
  - devolve 200 com `AutomovelLocadoraResponse`;
  - só o dono pode reativar (atendente recebe 403);
  - carro já ativo dá 400 com "Este carro já está ativo".

**Passos:**

- [ ] **Step 1: testes unitários em `AprovacaoTest`.** Cubra as 9 combinações relevantes: os 3 modos × as 3 situações, com `aprovacaoPropria` `true` e `false` no modo `MISTO`. Pontos que precisam aparecer:
  - `saiAprovado(MISTO, APROVADO, true) == false`;
  - `saiAprovado(POR_CLIENTE, APROVADO, true) == true`;
  - `saiAprovado(POR_PEDIDO, APROVADO, false) == false`.
- [ ] **Step 2: testes de integração.**

```java
// PedidoClienteIT
@Test void clienteBloqueadoNaoPede() // situacao BLOQUEADO → POST pedido → 400 "Seu cadastro está bloqueado. Fale com a locadora pelo WhatsApp."; pedidos.count() inalterado
@Test void regrasExigemAceite() // locadora com regras; aceitouRegras ausente → 400 "Aceite as regras de aluguel da locadora para enviar o pedido"; com true → 201
@Test void semRegrasNaoExigeAceite() // regras null, aceitouRegras ausente → 201
@Test void modoClienteClienteAprovadoSaiAprovado() // POR_CLIENTE + APROVADO → 201, $.status == "APROVADO"
@Test void modoMistoCarroComAprovacaoPropriaFicaEmAnalise() // MISTO + APROVADO + carro.aprovacaoPropria → "EM_ANALISE"
@Test void modoClienteClienteNovoFicaEmAnalise() // POR_CLIENTE + AGUARDANDO → "EM_ANALISE"
@Test void perfilMostraSituacao() // GET /api/cliente/perfil → $.situacao == "AGUARDANDO"
// PedidoLocadoraIT
@Test void aprovarComAprovarClienteMudaSituacao() // avaliação aprovada + aprovarCliente true → cliente APROVADO
@Test void aprovarSemAprovarClienteNaoMuda() // aprovarCliente false → cliente continua AGUARDANDO
@Test void equipeMudaSituacaoDoCliente() // PATCH situacao BLOQUEADO → 200, $.situacao == "BLOQUEADO"
@Test void situacaoAguardandoDa400() // PATCH situacao AGUARDANDO → 400 "Escolha aprovar ou bloquear"
@Test void situacaoDeClienteDeOutraLocadoraDa404()
// FrotaIT
@Test void desativarCancelaPedidosAbertos() // carro com pedido EM_ANALISE e outro APROVADO → DELETE → ambos CANCELADO com parecer "Carro retirado da frota"; pedido DEVOLVIDO intacto
@Test void donoReativaCarro() // POST reativar → 200, ativo true; atendente → 403; carro ativo → 400 "Este carro já está ativo"
@Test void itensIncluidosValidados() // 11 itens → 400 "Inclua no máximo 10 itens"; item de 61 chars → 400 "Cada item pode ter no máximo 60 caracteres"; itens ["  Seguro básico ", ""] → salva ["Seguro básico"]
@Test void caucaoEArCondicionadoVoltamNaResposta()
```

- [ ] **Step 3: rodar e conferir que falham.** Comando: `cd backend && mvn -q test -Dtest='AprovacaoTest,PedidoClienteIT,PedidoLocadoraIT,FrotaIT'`.
- [ ] **Step 4: implementar** conforme as interfaces.
- [ ] **Step 5: rodar a suíte inteira.** Comando: `cd backend && mvn -q test`. Esperado: tudo passa.
- [ ] **Step 6: commit**, com a mensagem `feat: jeitos de aprovar, situação do cliente e reativar carro`.

---

### Task 3: Fotos dos carros e logo da locadora

**Arquivos:**
- Criar no pacote `midia/`:
  - `FotoAutomovel.java` (entidade);
  - `FotoAutomovelRepository.java`;
  - `TipoImagem.java` (detecta o tipo pelos bytes mágicos);
  - `MidiaService.java`;
  - `MidiaEquipeController.java`;
  - `MidiaPublicaController.java`;
  - `FotoResponse.java`;
  - `OrdemFotosRequest.java`.
- Criar: `backend/src/main/resources/db/migration/V5__fotos.sql`
- Modificar:
  - `exception/TratadorDeErros.java`: tratar `MaxUploadSizeExceededException`;
  - `seguranca/SecurityConfig.java`: liberar o GET público de fotos e logo;
  - `application.properties`: limites de multipart.
- Teste: `midia/TipoImagemTest.java`, `midia/MidiaIT.java`

**Interfaces:**

- **Tabela `fotos_automovel`:** `id`, `automovel_id` (FK), `ordem int`, `tipo varchar(20)`, `bytes bytea`, `criada_em timestamp`.
- **Produz** `enum TipoImagem { JPEG("image/jpeg"), PNG("image/png"), WEBP("image/webp") }` com `static Optional<TipoImagem> detectar(byte[] inicio)`. Os bytes mágicos:

| Tipo | Bytes iniciais |
|---|---|
| JPEG | `FF D8 FF` |
| PNG | `89 50 4E 47 0D 0A 1A 0A` |
| WebP | `52 49 46 46 ?? ?? ?? ?? 57 45 42 50` (RIFF e WEBP nos bytes 8 a 11) |

- **Produz** `record FotoResponse(Long id, String url, int ordem)`, com `url = "/api/l/{slug}/fotos/{id}"`.
- **Rotas da equipe** (dono e atendente):
  - `POST /api/locadora/automoveis/{id}/fotos`: multipart, campo `arquivo`. Devolve 201 com `FotoResponse`, e a foto entra no fim da ordem.
  - `PUT /api/locadora/automoveis/{id}/fotos/ordem`: corpo `record OrdemFotosRequest(@NotNull List<Long> ids)`. A lista precisa ter exatamente as fotos do carro. Se não tiver, devolve 400 com "Envie a ordem de todas as fotos do carro". Devolve `List<FotoResponse>`.
  - `DELETE /api/locadora/automoveis/{id}/fotos/{fotoId}`: devolve 204 e reordena as fotos que sobraram para 0..n-1.
  - `PUT /api/locadora/configuracoes/logo`: multipart, campo `arquivo`, só o dono. Devolve `ConfiguracoesResponse`.
  - `DELETE /api/locadora/configuracoes/logo`: só o dono. Devolve 204.
- **Rotas públicas** (sem token):
  - `GET /api/l/{slug}/fotos/{fotoId}`: devolve os bytes com o `Content-Type` do tipo e o cabeçalho `Cache-Control: public, max-age=31536000, immutable`. O id de uma foto nunca muda de conteúdo.
  - `GET /api/l/{slug}/logo`: devolve os bytes com `Cache-Control: public, max-age=31536000, immutable`. A URL leva `?v=` com a data da última troca.

  Nos dois casos, foto ou logo inexistente, ou de outra locadora, dá 404.
- **Mensagens de erro:**
  - tipo inválido: "Envie uma foto em JPEG, PNG ou WebP";
  - foto acima de 5 MB: "A foto pode ter no máximo 5 MB";
  - logo acima de 1 MB: "O logo pode ter no máximo 1 MB";
  - nona foto: "Cada carro pode ter no máximo 8 fotos".
- **`application.properties`:**
  - `spring.servlet.multipart.max-file-size=5MB`;
  - `spring.servlet.multipart.max-request-size=6MB`.

  O `MaxUploadSizeExceededException` vira 400 com a mensagem "A foto pode ter no máximo 5 MB".
- **Produz** `List<FotoResponse> fotosDe(Long automovelId, String slug)` em `MidiaService`, que a Task 4 consome. Deve ser uma consulta só, ordenada por `ordem`, sem carregar os bytes. Use uma projeção ou uma consulta que devolve só `id` e `ordem`.

**Passos:**

- [ ] **Step 1: testes que devem falhar.**

```java
// TipoImagemTest
@Test void detectaJpegPngWebp() // cabeçalhos mínimos de cada tipo → tipo certo
@Test void recusaPdfETexto() // "%PDF-1.7" e "olá" → Optional.empty()
// MidiaIT (gera PNG de 1x1 com javax.imageio no próprio teste)
@Test void enviaFotoEBaixaPelaVitrine() // POST → 201, url; GET url sem token → 200, Content-Type image/png, Cache-Control contém "immutable"
@Test void fotoDeOutraLocadoraDa404() // GET /api/l/outra-slug/fotos/{id} → 404
@Test void pdfComNomeJpgERecusado() // arquivo "carro.jpg" com bytes "%PDF" → 400 "Envie uma foto em JPEG, PNG ou WebP"
@Test void nonaFotoERecusada() // 8 fotos → 9ª → 400 "Cada carro pode ter no máximo 8 fotos"
@Test void reordenaEApaga() // 3 fotos; PUT ordem invertida → ordens 0,1,2 na nova ordem; DELETE a do meio → ordens 0,1
@Test void ordemIncompletaDa400() // PUT com 2 de 3 ids → 400 "Envie a ordem de todas as fotos do carro"
@Test void equipeNaoMexeEmFotoDeCarroDeOutraLocadora() // POST em carro de outra locadora → 404
@Test void logoSoDono() // PUT logo com ATENDENTE → 403; com DONO → 200, logoUrl começa com "/api/l/{slug}/logo?v="
@Test void logoAcimaDe1MbRecusado() // ~1,2 MB com cabeçalho PNG → 400 "O logo pode ter no máximo 1 MB"
@Test void apagarLogoVoltaParaNulo() // DELETE → 204; GET /api/l/{slug} → logoUrl null; GET /api/l/{slug}/logo → 404
```

- [ ] **Step 2: rodar e conferir que falham.** Comando: `cd backend && mvn -q test -Dtest='TipoImagemTest,MidiaIT'`.
- [ ] **Step 3: implementar** conforme as interfaces.
- [ ] **Step 4: rodar a suíte inteira.** Comando: `cd backend && mvn -q test`. Esperado: tudo passa.
- [ ] **Step 5: commit**, com a mensagem `feat: fotos dos carros e logo da locadora`.

---

### Task 4: API da vitrine para o design novo (resumo, fotos, nomes simplificados e N+1)

**Arquivos:**
- Criar: `vitrine/NomeVeiculo.java`, `vitrine/ResumoVitrineResponse.java`, `vitrine/CategoriaResumo.java`
- Modificar:
  - `vitrine/VitrineService.java`, `vitrine/VitrineController.java`;
  - `vitrine/AutomovelVitrineResponse.java`, `vitrine/AutomovelDetalheResponse.java`;
  - `repository/AutomovelRepository.java`, `repository/PedidoRepository.java`;
  - `locadora/PedidoLocadoraService.java`, se a listagem precisar de consulta própria;
  - `application.properties`.
- Teste: `vitrine/NomeVeiculoTest.java`, `vitrine/VitrineIT.java`, `vitrine/ConsultasPorPaginaIT.java` (novo)

**Interfaces:**

- **Consome:** `MidiaService.fotosDe` (Task 3) e os campos novos do carro (Tasks 1 e 2).
- **Produz** `final class NomeVeiculo`:
  - `static String marca(String bruta)`: se tiver `" - "`, fica a parte depois do último `" - "`. Depois, cada palavra em CAIXA ALTA com mais de 3 letras vira "Capitalizada", e palavras de até 3 letras (BMW, GM, RAM) ficam como estão.
  - `static String modelo(String bruto)`: a regra está no bloco abaixo.

  Regra de `modelo(String bruto)`:

```
palavras = bruto.trim().split("\\s+")
resultado = [palavras[0]]            // a primeira palavra sempre fica (HB20, SW4, 208)
para cada palavra seguinte:
    se contém dígito ou termina em "." → pare
    se em maiúsculas é HATCH, SEDAN ou SEDÃ → pule
    acrescente
cada palavra do resultado: se estiver toda em maiúsculas, sem dígito e com mais de 3 letras → Capitalizada
junte com espaço
```

- **`AutomovelVitrineResponse`:**
  - passa a usar `marca` e `modelo` simplificados;
  - ganha `String capaUrl` (a primeira foto, ou nulo), `boolean arCondicionado` e `String combustivel`.
- **`AutomovelDetalheResponse`:**
  - também usa os nomes simplificados;
  - ganha `List<String> fotos` (as URLs, na ordem), `BigDecimal caucao`, `List<String> itensIncluidos`, `boolean arCondicionado`, `String combustivel` e `boolean aprovacaoPropria`.
- **Listagem `GET /api/l/{slug}/automoveis`:** ganha o parâmetro `Cambio cambio`, que é opcional.
- **Produz `GET /api/l/{slug}/resumo?retirada&devolucao`:**
  - As datas são obrigatórias. Se faltar alguma, devolve 400 com "Informe a retirada e a devolução".
  - A resposta é `record ResumoVitrineResponse(List<CategoriaResumo> categorias, CategoriaResumo todos, List<AutomovelVitrineResponse> maisAlugados)`.
  - `record CategoriaResumo(Categoria categoria, int livres, BigDecimal desdeDiaria)`: em `todos`, o campo `categoria` fica nulo.
  - **`livres`:** conta os carros ativos livres nas datas.
  - **`desdeDiaria`:** é a menor diária entre os livres, ou nula se não houver nenhum livre.
  - **`categorias`:** vem sempre nas 3 categorias, na ordem HATCH, SEDA e SUV, mesmo quando uma tem 0 livres.
  - **`maisAlugados`:** os até 3 carros ativos com mais pedidos de qualquer status. Em empate, vence a menor diária e depois o menor id. Se nenhum carro tiver pedido, vêm os 3 de menor diária. A lista inclui carros ocupados, com `livre=false`.
- **N+1:**
  - Acrescentar `spring.jpa.properties.hibernate.default_batch_fetch_size=50`.
  - Nas consultas de listagem de pedidos (`findByLocadoraId…`, `findByClienteIdOrderByIdDesc`), usar `@EntityGraph(attributePaths = {"cliente", "automovel"})`.
  - A ocupação da vitrine deve ser carregada uma vez por página, e não uma vez por carro. Para isso, criar em `PedidoRepository` o método `List<PedidoAluguel> findByAutomovelIdInAndStatusIn(Collection<Long> ids, Collection<StatusPedido> status)` e agrupar em memória.

**Passos:**

- [ ] **Step 1: testes que devem falhar.**

```java
// NomeVeiculoTest
@Test void marcas() // "GM - Chevrolet"→"Chevrolet"; "VW - VolksWagen"→"VolksWagen"; "FIAT"→"Fiat"; "BMW"→"BMW"; "Hyundai"→"Hyundai"
@Test void modelos() // "ONIX HATCH 1.0 12V Flex 5p Mec."→"Onix"; "Creta 2.0 16V Flex Aut."→"Creta"; "COMPASS LONGITUDE 2.0 4x2 Flex 16V Aut."→"Compass Longitude"; "HB20 Sense 1.0 Flex 12V Mec."→"HB20 Sense"; "SW4 SRX 2.8 4x4 Diesel Aut."→"SW4 SRX"; "Onix"→"Onix"
// VitrineIT
@Test void resumoContaLivresPorCategoria() // 2 HATCH livres (129, 149), 1 HATCH ocupado (99), 0 SEDA, 1 SUV → HATCH livres 2 desde 129; SEDA 0 desde null; todos livres 3 desde 129
@Test void resumoSemDatasDa400() // "Informe a retirada e a devolução"
@Test void maisAlugadosPorQuantidadeDePedidos() // carro A 3 pedidos, B 1, C 0, D 2 → [A, D, B]
@Test void maisAlugadosSemPedidosUsaMenorDiaria()
@Test void filtroDeCambio() // ?cambio=AUTOMATICO → só automáticos
@Test void detalheTrazFotosCaucaoEItens() // 2 fotos → fotos.size()==2 na ordem; caucao; itensIncluidos
@Test void listaUsaNomeSimplificado() // carro "GM - Chevrolet"/"ONIX HATCH 1.0…" → marca "Chevrolet", modelo "Onix"
// ConsultasPorPaginaIT — conta comandos SQL com org.hibernate.stat.Statistics (hibernate.generate_statistics=true no perfil test)
@Test void listaDaVitrineNaoCresceComOsCarros() // 3 carros vs 12 carros (cada um com pedido e foto): número de comandos igual nas duas listagens
@Test void listaDePedidosDaEquipeNaoCresceComOsPedidos() // 3 vs 12 pedidos: número de comandos igual
```

- [ ] **Step 2: rodar e conferir que falham.** Comando: `cd backend && mvn -q test -Dtest='NomeVeiculoTest,VitrineIT,ConsultasPorPaginaIT'`.
- [ ] **Step 3: implementar** conforme as interfaces.
- [ ] **Step 4: rodar a suíte inteira.** Comando: `cd backend && mvn -q test`. Esperado: tudo passa.
- [ ] **Step 5: commit**, com a mensagem `feat: resumo da vitrine, fotos nas respostas e menos consultas por página`.

---

## Tarefas do front-end

Todos os caminhos abaixo partem de `frontend/src/`. Antes de cada tarefa do front, suba o back-end (perfis `dev,local`) e o front (`npm run dev`) para conferir no navegador, em 390px e em 1280px de largura.

### Task 5: Base visual — fonte, tokens, tema da locadora, componentes e funções puras

**Arquivos:**
- Criar:
  - `estilos/tokens.css`: tokens do `DESIGN.md`;
  - `estilos/base.css`: reset, tipografia e layout;
  - `estilos/componentes.css`.
- Criar componentes em `ui/`:
  - `ui/Botao.jsx`, `ui/Campo.jsx`, `ui/Etiqueta.jsx` (etiqueta de chaveiro), `ui/Chip.jsx`;
  - `ui/CartaoCarro.jsx`, `ui/DesenhoCategoria.jsx`, `ui/FotoCarro.jsx`, `ui/Aviso.jsx`;
  - `ui/TopoLocadora.jsx`, `ui/LogoLocadora.jsx`, `ui/BarraAbas.jsx`, `ui/NumeroFrota.jsx`, `ui/Icone.jsx`.
- Criar funções em `utils/`:
  - `utils/tema.js`, `utils/datas.js`, `utils/whatsapp.js`;
  - `utils/categorias.js`, `utils/aprovacao.js`.
- Criar os testes `utils/datas.test.js`, `utils/whatsapp.test.js` e `utils/aprovacao.test.js`.
- Modificar: `main.jsx` (importa `@fontsource/sora` nos pesos 400, 600, 700 e 800, e os 3 CSS), `services/api.js`, `package.json`.
- Apagar: `index.css` só no fim da Task 9, quando nenhuma tela usar mais o CSS antigo. Até lá, os dois convivem.

**Interfaces:**

- **`utils/tema.js`:**
  - `aplicarTema(tema)`: define `--brand`, `--brand-deep`, `--brand-soft` e `--on-brand-2` em `document.documentElement`;
  - `temaPadrao`: o tema AZUL.
- **`utils/datas.js`:**
  - `datasSugeridas(agora: Date) → { retirada: Date, devolucao: Date }`: retirada amanhã às 09:00, devolução 2 dias depois da retirada às 09:00.
  - `lerDatas(searchParams, agora)`: devolve as datas da URL quando as duas são válidas, a retirada é no futuro e a devolução é depois da retirada. Senão, devolve `datasSugeridas(agora)`.
  - `paraParametro(date)`: devolve o formato `"YYYY-MM-DDTHH:mm"`, sem fuso.
  - `rotuloData(date)`: devolve o texto como `"Sex, 12 dez · 9h"`, ou `"9h30"` quando os minutos não são zero.
  - `diarias(retirada, devolucao)`: arredonda para cima as horas divididas por 24, com mínimo 1.
- **`utils/whatsapp.js`:**
  - `linkWhatsApp(numero, texto)`: monta `https://wa.me/{55+numero quando o número tem 10 ou 11 dígitos, senão o número}?text={encodeURIComponent(texto)}`.
  - `mensagemDocumentos(pedido, locadora)` devolve exatamente:
    `"Olá, {nome da locadora}! Fiz o pedido nº {id} do {marca} {modelo} ({rotuloData retirada} até {rotuloData devolucao}). Vou enviar meus documentos por aqui."`
- **`utils/categorias.js`:** `CATEGORIAS` = `[{ codigo: 'HATCH', nome: 'Hatch', frase: 'Econômico, para a cidade', classe: 'hatch' }, { codigo: 'SEDA', nome: 'Sedã', frase: 'Porta-malas grande', classe: 'seda' }, { codigo: 'SUV', nome: 'SUV', frase: 'Alto, para viagem e família', classe: 'suv' }]`.
- **`utils/aprovacao.js`:** `saiAprovado(modo, situacao, aprovacaoPropria)`, com a mesma regra da Task 2. Cliente sem login conta como `'AGUARDANDO'`.
- **`ui/FotoCarro`** recebe `{ url, categoria, nome }`:
  - com `url`, mostra a imagem com `loading="lazy"` e `alt="{nome}"`;
  - sem `url`, mostra `DesenhoCategoria` sobre a cor "soft" da categoria e o texto "A locadora vai adicionar as fotos em breve".
- **`ui/LogoLocadora`** recebe `{ logoUrl, nome }`: com logo, mostra a imagem; sem logo, mostra um quadrado na cor `--brand` com a inicial do nome.
- **`services/api.js` ganha** as funções:
  - `resumoVitrine(slug, retirada, devolucao)`;
  - `detalheAutomovel(slug, id, retirada, devolucao)`;
  - `coresDisponiveis()`;
  - `enviarFoto(automovelId, arquivo)`, `ordenarFotos(automovelId, ids)`, `apagarFoto(automovelId, fotoId)`;
  - `enviarLogo(arquivo)`, `apagarLogo()`;
  - `mudarSituacaoCliente(id, situacao)`;
  - `reativarAutomovel(id)`;
  - `buscarConfiguracoes()`, `salvarConfiguracoes(dados)`.

  Os envios de arquivo usam `FormData` e não definem `Content-Type`.
- **`package.json`:** acrescenta `"test": "vitest run"`, `@fontsource/sora` em dependencies e `vitest` em devDependencies.
- **Página de componentes:** a rota `/dev/componentes` só existe com `import.meta.env.DEV`. Ela mostra cada componente nos 3 temas de exemplo e nas 3 categorias, para a revisão visual.

**Passos:**

- [ ] **Step 1: testes das funções puras.**

```js
// datas.test.js
test('sugere amanhã 9h e devolução 2 dias depois', ...) // agora 2026-11-24T15:30 → retirada 2026-11-25T09:00, devolucao 2026-11-27T09:00
test('lerDatas troca datas inválidas pela sugestão', ...) // retirada="abc" → sugestão; devolucao antes da retirada → sugestão; retirada no passado → sugestão
test('lerDatas aceita datas válidas', ...)
test('rotuloData', ...) // 2026-12-12T09:00 → "Sex, 12 dez · 9h"; 2026-12-12T09:30 → "Sex, 12 dez · 9h30"
test('diarias', ...) // 48h → 2; 49h → 3; 2h → 1
// whatsapp.test.js
test('acrescenta 55 em número brasileiro', ...) // "31999990000" → começa com "https://wa.me/5531999990000?text="
test('mantém número que já tem país', ...) // "5531999990000" → "https://wa.me/5531999990000?text="
test('mensagem de documentos', ...) // texto exato do contrato
// aprovacao.test.js — os mesmos casos de AprovacaoTest
```

- [ ] **Step 2: rodar e conferir que falham.** Comando: `cd frontend && npm i && npm test`. Esperado: FALHA.
- [ ] **Step 3: implementar** as funções, os tokens, os componentes, as funções da API e a página `/dev/componentes`.
- [ ] **Step 4: conferir.**
  - `npm test`, `npm run lint` e `npm run build` passam.
  - No navegador, `/dev/componentes` em 390px mostra as etiquetas com furo, os chips, os cartões com e sem foto, o topo nos 3 temas e a barra de abas.
  - O texto branco sobre a cor da marca está legível.
- [ ] **Step 5: commit**, com a mensagem `feat(frontend): base visual do design novo`.

---

### Task 6: Vitrine pública — início e carros da categoria

**Arquivos:**
- Criar:
  - `vitrine/LayoutVitrine.jsx`: carrega a locadora pelo slug, aplica o tema, mostra a barra de abas e entrega `locadora` às telas por contexto;
  - `vitrine/Inicio.jsx`, `vitrine/Categoria.jsx`, `vitrine/SeletorDatas.jsx`, `vitrine/Ajuda.jsx`.
- Modificar: `App.jsx`, para as rotas novas da vitrine.

**Interfaces:**

- **Consome:** tudo da Task 5; `GET /api/l/{slug}`, `/resumo` e `/automoveis` (Task 4).
- **Rotas, todas sem login:**

| Rota | Tela |
|---|---|
| `/l/:slug` | `Inicio` |
| `/l/:slug/carros` | `Categoria`, com os parâmetros opcionais `categoria`, `cambio` e `ordem` (`menor` padrão, `maior`, `novo`) |
| `/l/:slug/ajuda` | `Ajuda` |

  Todas preservam `retirada` e `devolucao` na URL.
- **Produz** o hook `useLocadora()`, que devolve `{ locadora }` a partir do `LayoutVitrine`. As telas das Tasks 7 e 8 o usam.
- **Produz** o hook `useDatasDaVitrine()`, que devolve `{ retirada, devolucao, mudarDatas(r, d) }`. Ele lê da URL com `lerDatas` e grava de volta na URL.
- **Início:**
  - topo com o logo, o nome, o botão "Entrar" (ou o nome do cliente logado) e o título "Escolha seu carro e pegue a chave";
  - as datas, que abrem o `SeletorDatas`, com campos de data e de hora nativos e o botão "Usar estas datas";
  - a busca, que leva para `/carros?busca=`;
  - as 4 etiquetas, cada uma com o nome, a frase, "N livres" e "desde R$ X /dia". A etiqueta com 0 livres mostra "Nenhum livre nessas datas" e continua clicável;
  - "Mais alugados";
  - o porta-chaves fixo no rodapé, como no mockup e no `DESIGN.md`. Tocar numa etiqueta a "pega": ela se levanta e balança, respeitando `prefers-reduced-motion`. O porta-chaves assume a cor dela e mostra "Sua chave · {datas}", "Categoria: {nome}" e o botão "Ver {nome}s", que leva para a categoria. Começa com "Ver todos" pego.
- **Categoria:**
  - barra com a categoria, as datas e "Mudar datas";
  - chips de categoria e de "Automático";
  - "N carros livres nas suas datas" e a ordenação;
  - cartões de carro com "Livre nas suas datas · Total: R$ X" ou "Alugado nessas datas · Livre a partir de {data}".

  Os carros ocupados vêm depois dos livres.
- **Ajuda:**
  - o telefone, como link `tel:`;
  - o WhatsApp, pelo `linkWhatsApp`, com o texto "Olá! Tenho uma dúvida sobre aluguel.";
  - o endereço;
  - 4 perguntas curtas, com texto do implementador e respostas fiéis ao sistema: "Como funciona o pedido?", "Quando eu pago?", "Que documentos preciso?" e "Posso cancelar?".
- **Barra de abas:** "Início" leva a `/l/:slug`, "Meus aluguéis" a `/l/:slug/alugueis` (Task 8) e "Ajuda" a `/l/:slug/ajuda`.
- **Slug inexistente:** a tela mostra "Não encontramos esta locadora. Confira o endereço que você recebeu."

**Passos:**

- [ ] **Step 1: implementar** as rotas e as telas.
- [ ] **Step 2: conferir no navegador** (`/l/estrela`), em 390px e em 1280px.
  - As contagens batem com os carros do seed.
  - Trocar as datas atualiza a URL e as contagens.
  - Abrir `/l/estrela/carros?categoria=SUV&retirada=lixo` mostra as datas sugeridas, sem erro no console.
  - O chip "Automático" filtra.
  - A ordenação funciona.
  - `/l/nao-existe` mostra a mensagem de locadora não encontrada.
- [ ] **Step 3:** `npm run lint`, `npm run build` e `npm test` passam.
- [ ] **Step 4: commit**, com a mensagem `feat(frontend): início e categoria da vitrine nova`.

---

### Task 7: Página do carro, revisão do pedido e confirmação

**Arquivos:**
- Criar:
  - `vitrine/PaginaCarro.jsx`, `vitrine/GaleriaFotos.jsx`;
  - `vitrine/RevisarPedido.jsx`, `vitrine/DadosDoCliente.jsx`, `vitrine/RegrasAluguel.jsx`;
  - `vitrine/PedidoEnviado.jsx`.
- Modificar: `App.jsx`

**Interfaces:**

- **Rotas:**

| Rota | Tela |
|---|---|
| `/l/:slug/carros/:id` | `PaginaCarro` |
| `/l/:slug/pedir/:id` | `RevisarPedido` |
| `/l/:slug/pedido/:pedidoId` | `PedidoEnviado` |

  Todas preservam as datas na URL.
- **Página do carro:**
  - a galeria (passar o dedo e as setas, com "1 de N fotos"; sem foto, o `FotoCarro` com o aviso);
  - o número da frota com a categoria, o nome e a diária;
  - as especificações: lugares, câmbio, malas e ar-condicionado quando houver;
  - "Quando você vai usar?", com as datas e "Livre nessas datas: N diárias × R$ X = R$ Y no total", ou o aviso de ocupado com "Livre a partir de";
  - "O que está incluído", que só aparece com itens;
  - "Para alugar, a locadora pede": os documentos exigidos, mais "Caução de R$ X, combinada na retirada" quando houver caução, e o texto do WhatsApp do mockup;
  - a barra de compra com o total e "Quero este carro", desabilitada e com o texto "Escolha outras datas" quando o carro está ocupado.
- **Revisar pedido:**
  - o chaveiro com o resumo: o carro, as datas, "N diárias × R$ X", "Caução (devolvida no fim) R$ Y" quando houver, e o total;
  - "Seus dados":
    - sem login, mostra o formulário de cadastro (nome, CPF, celular e senha) e o link "Já alugou com a gente? Entrar na minha conta", que leva a `/l/:slug/entrar?volta={url atual}`;
    - logado, mostra o nome e o CPF mascarado;
  - o bloco "Documentos pelo WhatsApp";
  - o aviso, com o texto que depende de `saiAprovado(locadora.modoAprovacao, situacao, carro.aprovacaoPropria)`:
    - `false`: "Você ainda não paga nada. A locadora confere seus documentos, responde pelo WhatsApp se aprova, e combina o pagamento{ e a caução de R$ X} na retirada.";
    - `true`: "Seu pedido já sai aprovado. Você combina o pagamento{ e a caução de R$ X} na retirada.";
  - a caixa "Li e aceito as regras de aluguel da locadora", que só aparece quando `locadora.regrasAluguel` existe. O link "regras de aluguel" abre as regras numa folha sobre a tela, e o botão fica desabilitado até a caixa ser marcada;
  - o botão "Enviar pedido".
- **Ordem do envio quando não há login:**
  1. `cadastrarCliente`, que salva a sessão;
  2. `criarPedido({ automovelId, retirada, devolucao, aceitouRegras })`.

  Se o passo 2 falhar, a sessão continua, os dados da pessoa somem do formulário (agora ela está logada) e a tela mostra a mensagem da API com o botão "Ver outros carros", que leva a `/l/:slug/carros` com as mesmas datas. Se o cadastro falhar com "Já existe uma conta com este CPF", a tela mostra a mensagem com o botão "Entrar na minha conta".
- **Pedido enviado:**
  - o ícone e o título, "Pedido enviado" ou "Pedido aprovado", conforme `pedido.status`;
  - o número do pedido e o resumo;
  - o botão principal "Enviar documentos pelo WhatsApp", que usa `linkWhatsApp(locadora.whatsapp, mensagemDocumentos(pedido, locadora))`;
  - o link "Ver meus aluguéis".

**Passos:**

- [ ] **Step 1: implementar** as telas.
- [ ] **Step 2:** sem login, faça um pedido de ponta a ponta com um CPF novo, em 390px. Confira:
  - que a tela de confirmação aparece;
  - que o link do WhatsApp tem `wa.me/55…` e a mensagem com o número do pedido.
- [ ] **Step 3:** com a locadora no modo `POR_CLIENTE` e o cliente `APROVADO` (mude pelo banco local ou pela Task 9, se já estiver pronta), o pedido sai "Pedido aprovado" e o aviso da revisão muda.
- [ ] **Step 4:** com as regras preenchidas, o botão fica desabilitado até marcar a caixa, e a folha de regras abre e fecha.
- [ ] **Step 5:** um carro sem fotos mostra o desenho com o aviso. Um carro com caução mostra a caução fora do total.
- [ ] **Step 6: corrida.** Abra a revisão de um carro. Em outra aba, faça um pedido aprovado para as mesmas datas. Volte e envie com um CPF novo. Confira que a conta foi criada e logada, que a mensagem de carro ocupado aparece e que "Ver outros carros" funciona.
- [ ] **Step 7:** `npm run lint`, `npm run build` e `npm test` passam.
- [ ] **Step 8: commit**, com a mensagem `feat(frontend): página do carro, revisão e pedido enviado`.

---

### Task 8: Área do cliente — entrar, cadastro, meus aluguéis e perfil

**Arquivos:**
- Modificar, reescrevendo no visual novo: `pages/Login.jsx`, `pages/Cadastro.jsx`, `pages/MeusPedidos.jsx`, `pages/Perfil.jsx`, `components/RotaProtegida.jsx`, `App.jsx`
- Apagar, se ficarem sem uso: `components/FormPedido.jsx`, `components/Navbar.jsx`, `components/Rodape.jsx`, `components/CabecalhoPagina.jsx`

**Interfaces:**

- **Rotas:**
  - `/l/:slug/alugueis` (Meus aluguéis);
  - `/l/:slug/pedidos` redireciona para `/l/:slug/alugueis`;
  - `/l/:slug/entrar`, `/l/:slug/cadastro`, `/l/:slug/perfil`.

  Todas ficam dentro do `LayoutVitrine`, com tema e barra de abas.
- **Volta depois do login:**
  - `RotaProtegida` manda para a tela de entrar com `?volta={caminho+query atual}`;
  - `Login` e `Cadastro`, depois de dar certo, vão para `volta` quando ela começa com `/l/{slug}/`. Sem `volta`, vão para `/l/:slug`. Com qualquer outro valor de `volta`, também vão para `/l/:slug`, para não abrir um redirecionamento para fora do site.
- **Sessão de outro perfil:** quem está logado como equipe e abre uma tela do cliente vê "Você está conectado como equipe da locadora" com o botão "Sair e continuar". Essa é a pendência "logado na área errada".
- **Meus aluguéis:**
  - os cartões com o número da frota, o carro, as datas, o total e o status com ícone e texto;
  - em `EM_ANALISE` e `APROVADO`, o botão "Enviar documentos pelo WhatsApp" e o "Cancelar pedido";
  - em `CANCELADO` com parecer, o parecer aparece, por exemplo "Carro retirado da frota";
  - sem pedidos: "Você ainda não alugou nenhum carro." e o botão "Escolher um carro".
- **Perfil:**
  - os dados, a troca de senha e a exclusão da conta, como na etapa 1, no visual novo;
  - a situação aparece como "Cadastro aprovado", "Aguardando aprovação da locadora" ou "Cadastro bloqueado: fale com a locadora".

**Passos:**

- [ ] **Step 1: implementar** as telas.
- [ ] **Step 2:** sem login, abra `/l/estrela/alugueis`. Deve ir para a tela de entrar e, depois do login, voltar para Meus aluguéis.
- [ ] **Step 3:** com `?volta=https://exemplo.com`, o login leva para `/l/estrela`.
- [ ] **Step 4:** logado como equipe, abra `/l/estrela/alugueis`. Deve aparecer o aviso com "Sair e continuar".
- [ ] **Step 5:** confira em 390px que o cancelamento e o WhatsApp funcionam em Meus aluguéis.
- [ ] **Step 6:** `npm run lint`, `npm run build` e `npm test` passam.
- [ ] **Step 7: commit**, com a mensagem `feat(frontend): área do cliente no visual novo`.

---

### Task 9: Área da equipe — layout, pedidos e clientes

**Arquivos:**
- Criar: `equipe/LayoutEquipe.jsx`, com a barra superior na cor da locadora, o logo, a navegação "Pedidos · Clientes · Frota · Locadora" (Locadora só para o dono) e "Sair".
- Modificar, reescrevendo no visual novo: `pages/PedidosAgente.jsx`, `pages/Clientes.jsx`, `components/DetalhesPedido.jsx`, `components/StatusBadge.jsx`, `App.jsx`
- Apagar: `index.css` e o import dele, se nenhuma tela usar mais. Se a Task 10 ainda depender dele, apague no fim da Task 10.

**Interfaces:**

- **Tema:** o `LayoutEquipe` busca `buscarConfiguracoes()` uma vez e aplica `tema`.
- **Layout:** no celular, a navegação vira uma barra de abas embaixo. A partir de 900px, vira uma barra lateral e o conteúdo usa até 1100px de largura.
- **Pedidos:**
  - os filtros de status em chips;
  - os cartões com o cliente, o carro, as datas, o total e a caução;
  - a situação do cliente como etiqueta "Cliente novo" quando `situacaoCliente == AGUARDANDO`.
  - Ao aprovar um pedido de um cliente que está `AGUARDANDO`, numa locadora no modo `POR_CLIENTE` ou `MISTO`, aparece a caixa "Aprovar também o cliente para os próximos pedidos", já marcada. O valor da caixa vai em `aprovarCliente`.
  - Ao reprovar, o motivo continua obrigatório.
  - Retirada e devolução funcionam como na etapa 1.
- **Clientes:**
  - a lista com o nome, o CPF mascarado, o celular (como link do WhatsApp) e a situação;
  - os botões "Aprovar" e "Bloquear", com confirmação antes de bloquear: "Bloquear {nome}? Ele não vai conseguir fazer pedidos.";
  - o filtro por situação, feito no front, sobre a página carregada.

**Passos:**

- [ ] **Step 1: implementar** as telas.
- [ ] **Step 2:** no modo `POR_CLIENTE`, um cliente novo faz pedido. A equipe aprova com a caixa marcada. O próximo pedido desse cliente sai aprovado. Confira pelo navegador.
- [ ] **Step 3:** bloquear um cliente pela tela de clientes. Esse cliente tenta pedir e vê a mensagem de bloqueado.
- [ ] **Step 4:** confira em 390px e em 1280px, nos temas azul e vermelho.
- [ ] **Step 5:** `npm run lint`, `npm run build` e `npm test` passam.
- [ ] **Step 6: commit**, com a mensagem `feat(frontend): pedidos e clientes da equipe no visual novo`.

---

### Task 10: Área da equipe — frota com fotos e configuração da locadora

**Arquivos:**
- Modificar, reescrevendo no visual novo: `pages/Frota.jsx`, `components/FormAutomovel.jsx`, `components/SeletorFipe.jsx`
- Criar: `equipe/FotosDoCarro.jsx`, `equipe/ConfiguracaoLocadora.jsx`, `equipe/EscolhaDeCor.jsx`
- Modificar: `App.jsx`, com a rota `/equipe/locadora`, só para o dono. O atendente que abrir essa rota vai para `/equipe/pedidos`.

**Interfaces:**

- **Frota:**
  - a lista com a capa, o número da frota, o nome, a diária e "Desativado" quando for o caso;
  - o botão "Reativar", só para o dono, nos carros desativados.
- **Formulário do carro**, com campos novos:
  - caução, em reais e opcional;
  - itens incluídos, como uma lista editável com "Adicionar item" (no máximo 10);
  - a caixa "Tem ar-condicionado";
  - a caixa "Precisa de aprovação própria", que só aparece quando `modoAprovacao == MISTO`, com a dica "Mesmo clientes aprovados passam por análise neste carro".
- **`FotosDoCarro`:**
  - aparece no formulário de um carro já salvo; num carro novo, mostra "Salve o carro para enviar fotos";
  - envia várias fotos de uma vez, uma requisição por foto, com progresso por foto;
  - mostra as miniaturas, com a marca "Capa" na primeira;
  - tem os botões "←" e "→" para reordenar, com `aria-label` "Mover para a esquerda" e "Mover para a direita";
  - tem o botão "Apagar foto", com confirmação;
  - mostra a mensagem de erro da API por foto;
  - aceita, no input, `image/jpeg,image/png,image/webp`.
- **`ConfiguracaoLocadora`**, só para o dono:
  - nome, WhatsApp, telefone, endereço e intervalo entre aluguéis;
  - `EscolhaDeCor`, com as cores de `coresDisponiveis()` em botões de rádio visíveis (amostra e nome);
  - o logo, com envio, troca e remoção;
  - o modo de aprovação, em 3 opções de rádio com uma frase de explicação cada:
    - "Pedido por pedido: a equipe aprova cada pedido.";
    - "Aprovar o cliente uma vez: depois de aprovado, os pedidos dele já saem aprovados.";
    - "Misto: como o anterior, mas carros marcados pedem aprovação toda vez.";
  - as regras de aluguel, num campo de texto com o contador "N de 5000".
  - A prévia do topo da vitrine (logo, nome e título na cor escolhida) é atualizada enquanto o dono escolhe, antes de salvar.
  - O botão "Salvar" mostra "Alterações salvas".
  - O link "Ver minha vitrine" abre `/l/{slug}` numa nova aba.

**Passos:**

- [ ] **Step 1: implementar** as telas.
- [ ] **Step 2:** envie 3 fotos JPEG num carro, reordene e apague uma. A vitrine mostra a nova capa e a galeria com 2 fotos. Envie um PDF renomeado para `.jpg`: aparece a mensagem "Envie uma foto em JPEG, PNG ou WebP".
- [ ] **Step 3:** troque a cor para Petróleo e envie um logo. A prévia muda antes de salvar, e depois de salvar a vitrine e a área da equipe usam a cor e o logo novos.
- [ ] **Step 4:** desative um carro com pedido em análise. O pedido aparece cancelado com "Carro retirado da frota" para o cliente. Reative o carro, que volta para a vitrine.
- [ ] **Step 5:** confira que o atendente não vê o item "Locadora" nem o botão "Reativar".
- [ ] **Step 6:** apague o `index.css` antigo, se ainda existir, e confira que nenhuma tela usa Roboto (`grep -ri roboto frontend/src` não encontra nada).
- [ ] **Step 7:** `npm run lint`, `npm run build` e `npm test` passam, e `cd backend && mvn -q test` também.
- [ ] **Step 8: commit**, com a mensagem `feat(frontend): frota com fotos e configuração da locadora`.

---

### Task 11: Documentação e pendências

**Arquivos:**
- Modificar:
  - `README.md`: a seção "Banco de dados" passa a citar o banco local e o Supabase, e entram as telas novas, as rotas de fotos e logo e o modo de aprovação;
  - `docs/superpowers/backlog-pos-etapa1.md`: marcar o que a etapa 2 resolveu (N+1, nomes da FIPE, reativar carro, `paraEquipe` duplicado, logado na área errada, README desatualizado, Roboto);
  - `DESIGN.md`: acrescentar as 3 cores novas (verde, roxo e grafite) na seção Primary.

**Passos:**

- [ ] **Step 1:** atualizar os 3 documentos.
- [ ] **Step 2: commit**, com a mensagem `docs: README, pendências e cores depois da etapa 2`.
