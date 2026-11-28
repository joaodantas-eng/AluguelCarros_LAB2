# Plano de implementação: contrato de locação assinado pelo gov.br

> **Para agentes:** SUB-SKILL OBRIGATÓRIA: use superpowers:subagent-driven-development (recomendada) ou superpowers:executing-plans para executar este plano tarefa por tarefa. Os passos usam caixas de seleção (`- [ ]`).

**Objetivo:** depois que o pedido é aprovado, o site gera o contrato em PDF. O cliente e a locadora assinam pelo gov.br e anexam o arquivo. A retirada só é liberada com as duas assinaturas ou com a marca "assinado no balcão".

**Arquitetura:**
- Um pacote novo `contrato/` no back-end, com:
  - a entidade `ContratoLocacao`, ligada 1:1 ao pedido;
  - o preenchimento do modelo de texto;
  - a geração do PDF com Apache PDFBox;
  - a leitura das assinaturas do PDF que volta;
  - as regras de ciclo de vida: cancelamento, exclusão de conta e guarda por 5 anos.
- Os PDFs ficam em bytea, como as fotos, e só saem por rotas autenticadas.
- No front:
  - uma tela nova do cliente para assinar;
  - estados do contrato nos cartões de pedido da equipe;
  - uma tela de busca de contratos;
  - uma seção nova na Configuração da locadora.

**Tecnologia:**
- **Back-end:** Spring Boot 4, Java 25, PostgreSQL, Flyway, H2 nos testes, Apache PDFBox `org.apache.pdfbox:pdfbox:3.0.5`.
- **Front-end:** React 19 com Vite e vitest.

**Spec:** `docs/superpowers/specs/2026-11-27-contrato-locacao-design.md`. Leia junto com este plano. A spec manda em caso de conflito.

## Restrições globais

- Tudo o que o usuário vê, os comentários e os commits ficam em português. Cada commit termina com `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- Nunca mostrar valores de `backend/.env`.
- Não alterar as migrações V1 a V5 nem o seed V900. A migração nova é a `V6__contrato.sql`, com DEFAULT em toda coluna nova NOT NULL de tabela existente, porque o V900 roda fora de ordem.
- **Endereço, CNH e RG do cliente** nunca são gravados em tabela nem em log. Eles existem só dentro dos PDFs.
- **Download de PDF:**
  - nunca por rota pública;
  - responde com `Content-Type: application/pdf` e `Cache-Control: private, no-store`;
  - o cliente só baixa os pedidos dele, e a equipe só os da locadora dela.
- **Tipo de arquivo:** é conferido pelos bytes iniciais `%PDF-`, nunca pelo nome.
- **Limite do contrato:** 10 MB, conferido no front e no back. A mensagem é "O contrato pode ter no máximo 10 MB".
- **Hash:** SHA-256 em hexadecimal minúsculo.
- **Guarda:** 5 anos (`Period.ofYears(5)`), contados do dia da devolução real, ou da devolução prevista, ou do cancelamento.
- **Ambiente local:** o back-end roda na 8081 (`-Dspring-boot.run.arguments=--server.port=8081`, perfis dev,local) e o front em http://localhost:5175. As portas 8080 e 5173 são de outro projeto e não podem ser tocadas.
- **Dados de teste do banco local:** nunca apagar pedidos nem clientes que já existem.

## Foco da revisão

1. **Foto de carro depois de subir o limite do multipart para 11 MB:** uma foto de 6 MB continua recusada com "A foto pode ter no máximo 5 MB", sem erro 500. O teste fica na Task 3.
2. **Texto do dono com caracteres fora da fonte do PDF:** emoji, "≥" ou aspas exóticas não podem dar erro 500. Esses caracteres viram "?" no PDF. O teste fica na Task 2.
3. **Contrato longo:** um texto de 30 mil caracteres ou uma palavra gigante sem espaço quebram linha e página, sem sair da margem e sem erro. O teste fica na Task 2.
4. **Campo desconhecido no modelo:** um campo como `{cliente.email}`, que não existe, é recusado ao salvar, com a mensagem "Campo desconhecido no contrato: {cliente.email}". Sem isso, o campo apareceria cru no contrato do cliente. O teste fica na Task 1.
5. **Cliente que excluiu a conta:** a lista de pedidos da equipe, a busca de contratos e o download continuam funcionando com `cliente` nulo, sem erro 500. O teste fica na Task 4.

---

### Task 1: Modelo de contrato da locadora (back-end)

**Arquivos:**
- Criar: `backend/src/main/resources/db/migration/V6__contrato.sql`.
- Criar: `backend/src/main/resources/contrato/contrato-padrao.txt`.
- Criar: `backend/src/main/java/br/pucminas/aluguelcarros/contrato/ModeloContrato.java`.
- Modificar:
  - `model/Locadora.java`;
  - `locadora/ConfiguracoesRequest.java`, `ConfiguracoesResponse.java`, `ConfiguracoesService.java` e `ConfiguracoesController.java`.
- Testes: `ModeloContratoTest.java` (unidade) e `locadora/ConfiguracoesIT.java` (acrescentar).

**Interfaces:**

- **Produz, em `ModeloContrato`:**
  - `static final List<String> CAMPOS`, com os nomes sem chaves, nesta ordem:
    - locadora: `locadora.nome`, `locadora.cnpj`, `locadora.endereco`, `locadora.regras`;
    - carro: `carro.marca`, `carro.modelo`, `carro.ano`, `carro.cor`, `carro.placa`, `carro.numeroFrota`;
    - pedido: `pedido.numero`, `pedido.retirada`, `pedido.devolucao`, `pedido.diarias`, `pedido.valorDiaria`, `pedido.total`, `pedido.caucao`, `pedido.itensIncluidos`;
    - cliente: `cliente.nome`, `cliente.cpf`, `cliente.endereco`, `cliente.cnh`, `cliente.rg`;
    - contrato: `contrato.codigo`, `contrato.data`.
  - `static String padrao()`: lê `contrato/contrato-padrao.txt` do classpath, em UTF-8.
  - `static void validar(String texto)`: lança `RegraNegocioException("Campo desconhecido no contrato: {x}")` para o primeiro `{...}` fora de `CAMPOS`. Também recusa um texto vazio com "Escreva o texto do contrato" e um texto com mais de 50000 caracteres com "O contrato pode ter no máximo 50000 caracteres".
  - `static String preencher(String texto, Map<String, String> valores)`: troca cada `{campo}` pelo valor. Valor nulo ou em branco vira `não se aplica`.
- **Produz, em `Locadora`:**
  - `boolean exigirContrato`, com padrão true (coluna `exigir_contrato boolean NOT NULL DEFAULT true`);
  - `String modeloContrato`, que pode ser nulo e quer dizer "usa o padrão" (coluna `modelo_contrato text`).
- **Produz, nas configurações:**
  - `ConfiguracoesRequest` ganha `Boolean exigirContrato` e `String modeloContrato`. Mandar `modeloContrato` nulo ou igual ao padrão grava nulo.
  - `ConfiguracoesResponse` ganha `boolean exigirContrato`, `String modeloContrato` (sempre o texto em vigor, nunca nulo) e `boolean modeloContratoPadrao`.
  - `GET /api/locadora/configuracoes/contrato/padrao` devolve `{ "texto": "..." }` aos dois papéis.

**V6 (esta task cria a migração toda; as Tasks 2 a 4 só usam):**

- As duas colunas de `locadoras` descritas acima.
- `pedidos_aluguel.cliente_id` passa a aceitar nulo.
- Tabela `contratos_locacao`:
  - `id` identity e `pedido_id` bigint UNIQUE NOT NULL, com referência a `pedidos_aluguel`;
  - `locadora_id` bigint NOT NULL;
  - `situacao` varchar(30) NOT NULL;
  - `codigo` varchar(12) NOT NULL UNIQUE;
  - versão gerada: `pdf_gerado` bytea, `hash_gerado` varchar(64), `gerado_em` timestamp;
  - versão do cliente: `pdf_cliente` bytea, `hash_cliente` varchar(64), `cliente_enviou_em` timestamp;
  - versão final: `pdf_final` bytea, `hash_final` varchar(64), `final_enviado_em` timestamp, `final_enviado_por_id` bigint;
  - balcão: `balcao_por_id` bigint, `balcao_em` timestamp;
  - `conferido_por_codigo` boolean NOT NULL DEFAULT false;
  - cópia para busca: `cliente_nome` varchar(150), `cliente_cpf` varchar(11);
  - `guardar_ate` date.
- Índices em `(locadora_id, cliente_cpf)` e em `guardar_ate`.

**Contrato padrão:**
- Português claro, com as cláusulas que a spec lista na seção "O contrato padrão", nessa ordem, numeradas.
- Usa todos os `CAMPOS`.
- Termina com o espaço para as assinaturas: "Assinado eletronicamente pelo gov.br pelas duas partes".

- [ ] **Step 1: testes que falham** em `ModeloContratoTest`:
  - `preencher` troca `{cliente.nome}`;
  - `preencher` com valor nulo dá `não se aplica`;
  - `validar("… {cliente.email} …")` lança a mensagem exata;
  - `validar` aceita o `padrao()`;
  - `padrao()` contém todos os `CAMPOS`.
- [ ] **Step 2:** rode `cd backend && mvn -q test -Dtest=ModeloContratoTest` e veja falhar.
- [ ] **Step 3:** implemente `ModeloContrato`, o arquivo do contrato padrão e a V6.
- [ ] **Step 4: testes em `ConfiguracoesIT`:**
  - o DONO salva `modeloContrato` com campo desconhecido e recebe 400 com a mensagem;
  - salva um texto válido, e o GET devolve o texto com `modeloContratoPadrao=false`;
  - salva o texto padrão, e o GET devolve `modeloContratoPadrao=true`;
  - o ATENDENTE recebe o padrão em `/contrato/padrao`;
  - `exigirContrato` começa true e pode ser desligado.
- [ ] **Step 5:** implemente as mudanças das configurações e rode `mvn -q test` com tudo passando.
- [ ] **Step 6: commit** `feat(contrato): modelo de contrato por locadora`.

### Task 2: Gerar o contrato em PDF (back-end)

**Arquivos:**
- Modificar: `backend/pom.xml`, com PDFBox 3.0.5.
- Criar no pacote `contrato/`: `ContratoLocacao.java`, `SituacaoContrato.java`, `ContratoRepository.java`, `GeradorContratoPdf.java`, `ContratoService.java`, `DadosContratoRequest.java`, `ContratoClienteController.java`.
- Testes: `contrato/GeradorContratoPdfTest.java` e `contrato/ContratoClienteIT.java`.

**Interfaces:**

- **Consome:** `ModeloContrato.preencher/padrao` e `Locadora.modeloContrato` (Task 1).
- **Produz:**
  - `enum SituacaoContrato { AGUARDANDO_CLIENTE, ASSINADO_CLIENTE, COMPLETO, ASSINADO_BALCAO }`.
  - A entidade `ContratoLocacao` mapeia a tabela da V6. `pedido` é `@OneToOne(optional = false)`, e os bytea ficam `@Basic(fetch = LAZY)`.
  - `ContratoRepository`: `findByPedidoId(Long)`, `findByLocadoraIdAndPedidoId(Long, Long)`.
  - `GeradorContratoPdf.gerar(String textoPreenchido, String codigo, Long pedidoId, byte[] logoOuNull, String logoTipoOuNull) -> byte[]`, com:
    - página A4, fonte Helvetica e Helvetica-Bold (Standard 14);
    - quebra por palavra; palavra mais larga que a linha é cortada à força;
    - caractere que a WinAnsiEncoding não codifica vira `?`;
    - logo no topo da primeira página, quando houver;
    - rodapé em toda página: `Contrato {codigo} · Pedido nº {pedidoId} · página X de Y`;
    - cabeçalho na primeira página: `Código do contrato: {codigo}`.
  - `ContratoService.gerar(UsuarioLogado cliente, Long pedidoId, DadosContratoRequest dados) -> byte[]`, que:
    - aceita só pedido APROVADO, do próprio cliente, com `locadora.exigirContrato`, e com situação AGUARDANDO_CLIENTE ou ASSINADO_CLIENTE ainda sem versão final;
    - cria ou substitui `pdf_gerado`, `hash_gerado` e `gerado_em`;
    - mantém o `codigo` se o contrato já existe; se não, sorteia 8 caracteres de `ABCDEFGHJKLMNPQRSTUVWXYZ23456789`;
    - volta a situação para AGUARDANDO_CLIENTE e apaga `pdf_cliente` se houver.
  - `DadosContratoRequest(String endereco, String cnh, String rg)`, com as validações:
    - `endereco`: 10 a 200 caracteres, mensagem "Informe o endereço completo";
    - `cnh`: exatamente 11 dígitos depois de tirar o que não é dígito, mensagem "O número da CNH tem 11 dígitos";
    - `rg`: 3 a 20 caracteres, mensagem "Informe o RG".
  - `POST /api/cliente/pedidos/{id}/contrato`, com JSON `DadosContratoRequest`, devolve 200 `application/pdf` com `Content-Disposition: attachment; filename="contrato-pedido-{id}.pdf"` e `Cache-Control: private, no-store`.
  - `static String sha256(byte[])` em `ContratoService`.

**Valores do preenchimento:**
- Datas no formato `dd/MM/yyyy 'às' HH'h'mm`.
- Dinheiro como `R$ 1.234,56`.
- CPF como `000.000.000-00`.
- Itens incluídos separados por `, `.
- `contrato.data` é a data de geração, em `dd/MM/yyyy`.
- `locadora.regras` recebe `regrasAluguel`.

**Mensagens:**
- Pedido fora de APROVADO: "O contrato só pode ser gerado depois que o pedido for aprovado".
- Locadora que não exige contrato: "Esta locadora não usa contrato pelo site".
- Contrato já completo ou no balcão: "O contrato deste pedido já está completo".

- [ ] **Step 1: testes que falham** em `GeradorContratoPdfTest`. Todos abrem o PDF com `Loader.loadPDF` e extraem o texto com `PDFTextStripper`:
  - o PDF abre e o texto contém o código e "Pedido nº 7";
  - um texto com "Olá 😀 ≥ ação" gera o PDF, e o texto extraído contém "ação" e "?";
  - um texto de 30000 caracteres gera mais de uma página;
  - uma palavra de 300 letras gera sem exceção;
  - com logo PNG, o PDF tem uma imagem na página 1.
- [ ] **Step 2:** rode `mvn -q test -Dtest=GeradorContratoPdfTest` e veja falhar.
- [ ] **Step 3:** implemente o pom, a entidade, o repositório e o gerador.
- [ ] **Step 4: testes em `ContratoClienteIT`:**
  - pedido EM_ANALISE recebe 400 com a mensagem;
  - pedido APROVADO recebe 200 com `%PDF-`, e o texto contém o nome do cliente, a placa, o endereço enviado e `R$`;
  - gerar duas vezes mantém o mesmo código;
  - outro cliente recebe 404;
  - CNH com 10 dígitos recebe 400 com a mensagem;
  - a locadora com `exigirContrato=false` recebe 400;
  - depois de gerar, nenhuma coluna de `contratos_locacao` contém o endereço, a CNH nem o RG enviados. Confira com SQL em todas as colunas de texto.
- [ ] **Step 5:** implemente o service e o controller e rode `mvn -q test` com tudo passando.
- [ ] **Step 6: commit** `feat(contrato): gerar o contrato em PDF para o cliente`.

### Task 3: Assinaturas, download, balcão e trava da retirada (back-end)

**Arquivos:**
- Criar no pacote `contrato/`: `LeitorAssinaturas.java`, `ContratoEquipeController.java`.
- Modificar: `ContratoService.java`, `ContratoClienteController.java`, `locadora/PedidoLocadoraService.java` (registrarRetirada), `dto/PedidoResponse.java`, `exception/TratadorDeErros.java`, `application.properties`.
- Testes: `contrato/LeitorAssinaturasTest.java`, `contrato/ContratoAssinaturaIT.java`, e acrescentar em `midia/MidiaIT.java`.

**Interfaces:**

- **Consome:** o que a Task 2 produz.
- **Produz:**
  - `LeitorAssinaturas.contar(byte[] pdf) -> int`: o número de dicionários de assinatura (`PDDocument.getSignatureDictionaries().size()`). Um PDF inválido vira `RegraNegocioException("Envie o contrato em PDF")`.
  - `LeitorAssinaturas.ehVersaoDe(byte[] assinado, byte[] anterior, String codigo) -> Conferencia`, onde `Conferencia` é um enum: `POR_BYTES`, `POR_CODIGO` ou `NAO_CONFERE`. A ordem é:
    1. se `assinado` começa com os bytes de `anterior` (atualização incremental), é `POR_BYTES`;
    2. se não, e o texto extraído contém `Código do contrato: {codigo}`, é `POR_CODIGO`;
    3. se não, é `NAO_CONFERE`.
  - **Rotas do cliente:**
    - `POST /api/cliente/pedidos/{id}/contrato/assinado`, multipart `arquivo`, devolve `PedidoResponse`. Exige no mínimo 1 assinatura e confere contra `pdf_gerado`. A situação vira ASSINADO_CLIENTE. Pode ser reenviado enquanto não há versão final.
    - `GET /api/cliente/pedidos/{id}/contrato` devolve o `pdf_final` quando a situação é COMPLETO. Fora disso, 404 com "O contrato ainda não está completo".
  - **Rotas da equipe** (os dois papéis, na mesma locadora):
    - `GET /api/locadora/pedidos/{id}/contrato?versao=cliente|final`;
    - `POST /api/locadora/pedidos/{id}/contrato/assinado`, multipart: exige no mínimo 2 assinaturas e a situação ASSINADO_CLIENTE, e confere contra `pdf_cliente`. A situação vira COMPLETO.
    - `PATCH /api/locadora/pedidos/{id}/contrato/balcao`: vale para AGUARDANDO_CLIENTE ou ASSINADO_CLIENTE, com o pedido APROVADO. A situação vira ASSINADO_BALCAO, com `balcao_por_id` e `balcao_em`.
  - **Ao virar COMPLETO ou ASSINADO_BALCAO:**
    - copiar o nome e o CPF do cliente para `cliente_nome` e `cliente_cpf`;
    - apagar `pdf_gerado` e `pdf_cliente`, mantendo os hashes;
    - gravar `conferido_por_codigo` se alguma conferência foi `POR_CODIGO`.
  - **`PedidoResponse`** ganha `SituacaoContrato situacaoContrato`, que fica nulo quando a locadora não exige contrato ou o pedido não está APROVADO, RETIRADO ou DEVOLVIDO. Sem linha na tabela, vale AGUARDANDO_CLIENTE. Ganha também `String codigoContrato` e `String hashContrato` (o hash final, só na visão da equipe).
  - **`registrarRetirada`**: com `exigirContrato` ligado e a situação diferente de COMPLETO e de ASSINADO_BALCAO, lança "O contrato deste pedido ainda não foi assinado pelas duas partes".
  - **Multipart:** `max-file-size=10MB` e `max-request-size=11MB`. No `TratadorDeErros`, uma URI que termina em `/contrato/assinado` devolve "O contrato pode ter no máximo 10 MB".

**Mensagens:**
- Sem `%PDF-` ou arquivo ilegível: "Envie o contrato em PDF".
- Mais de 10 MB: "O contrato pode ter no máximo 10 MB".
- 0 assinaturas: "Este contrato ainda não foi assinado".
- Equipe com menos de 2 assinaturas: "O contrato precisa ter a assinatura do cliente e a da locadora".
- `NAO_CONFERE`: "Este arquivo não é o contrato deste pedido. Baixe o contrato de novo e assine esse arquivo."
- Envio depois de completo: "O contrato deste pedido já está completo".

**PDFs assinados nos testes:**
- Crie um helper `PdfAssinadoDeTeste` em `src/test`. Ele usa `PDDocument.addSignature(PDSignature, SignatureInterface)` e `saveIncremental`, com uma `SignatureInterface` que devolve bytes fixos. Não precisa de BouncyCastle, porque só se conta a assinatura, sem validar o certificado.
- Para 2 assinaturas, assine de novo o resultado, também em modo incremental.

- [ ] **Step 1: testes que falham** em `LeitorAssinaturasTest`:
  - um PDF sem assinatura conta 0, um com uma conta 1, um com duas conta 2;
  - bytes que não são PDF dão a exceção;
  - uma versão incremental dá `POR_BYTES`;
  - um PDF regravado inteiro (load e `save`), com o código no texto, dá `POR_CODIGO`;
  - o PDF de outro pedido dá `NAO_CONFERE`.
- [ ] **Step 2:** rode e veja falhar.
- [ ] **Step 3:** implemente `LeitorAssinaturas`.
- [ ] **Step 4: testes em `ContratoAssinaturaIT`**, cobrindo o fluxo todo:
  - gerar, o cliente enviar o gerado sem assinar (400 "ainda não foi assinado"), enviar assinado (ASSINADO_CLIENTE);
  - a equipe enviar com 1 assinatura (400), enviar com 2 (COMPLETO);
  - o cliente baixa o final;
  - `pdf_gerado` e `pdf_cliente` ficam nulos e `cliente_cpf` fica preenchido.
  - **Retirada:**
    - sem contrato, 400 com a mensagem;
    - depois de COMPLETO, 200;
    - com balcão, 200;
    - com `exigirContrato=false`, 200 sem contrato.
  - **Envio por outra locadora:** 404.
  - **Download:** o header tem `no-store`.
  - **Cliente sem login:** 401.
- [ ] **Step 5: teste em `MidiaIT`:** uma foto de 6 MB continua dando 400 com "A foto pode ter no máximo 5 MB".
- [ ] **Step 6:** implemente o resto e rode `mvn -q test` com tudo passando.
- [ ] **Step 7: commit** `feat(contrato): assinaturas, balcão e retirada só com contrato`.

### Task 4: Cancelamento, exclusão de conta, guarda de 5 anos e busca (back-end)

**Arquivos:**
- Modificar:
  - `ContratoService.java`;
  - `cliente/PedidoClienteService.java` (cancelar);
  - `locadora/PedidoLocadoraService.java` (cancelar, registrarDevolucao, listar);
  - `locadora/AutomovelLocadoraService.java` (cancelamento ao desativar);
  - `cliente/PerfilClienteService.java` (excluir);
  - `model/PedidoAluguel.java`, com `cliente` `optional = true`;
  - `dto/PedidoResponse.java`;
  - `AluguelCarrosApplication.java`, com `@EnableScheduling`.
- Criar no pacote `contrato/`: `LimpezaContratos.java`, `ContratoResumoResponse.java`.
- Testes: `contrato/ContratoCicloDeVidaIT.java`.

**Interfaces:**

- **Consome:** o que a Task 3 produz.
- **Produz:**
  - `ContratoService.aoCancelar(PedidoAluguel pedido)`, chamado nos 3 lugares que mudam o status para CANCELADO:
    - contrato incompleto (AGUARDANDO_CLIENTE ou ASSINADO_CLIENTE): apaga a linha;
    - COMPLETO ou ASSINADO_BALCAO: `guardar_ate` = data de hoje mais 5 anos.
  - `ContratoService.aoDevolver(PedidoAluguel pedido)`: `guardar_ate` = data de `devolucaoReal` mais 5 anos.
  - **Exclusão de conta:** os pedidos com contrato COMPLETO ou ASSINADO_BALCAO ficam, com `cliente = null`. Os outros pedidos e os contratos deles são apagados, e o cliente é apagado. A regra de "aluguel em andamento" continua como está.
  - **`PedidoResponse.paraEquipe`** com cliente nulo:
    - `clienteNome` = `contrato.clienteNome + " (conta excluída)"`;
    - `clienteCpf` = `contrato.clienteCpf`;
    - `clienteCelular` e `situacaoCliente` = null.
  - `LimpezaContratos.limpar()`, com `@Scheduled(cron = "0 30 3 * * *")` e usando o `Clock`. Apaga os contratos com `guardar_ate` anterior a hoje. Se o pedido estiver com `cliente` nulo, apaga o pedido também.
  - `GET /api/locadora/contratos?busca=&page=`:
    - lista só COMPLETO e ASSINADO_BALCAO da locadora;
    - a busca casa com o número do pedido (exato), o CPF (só dígitos, exato), o nome (contém, sem diferenciar maiúscula) ou a placa (sem diferenciar maiúscula);
    - página de 20, ordenada pela retirada mais recente;
    - devolve `Page<ContratoResumoResponse(Long pedidoId, String codigo, SituacaoContrato situacao, String clienteNome, String clienteCpf, boolean contaExcluida, String placa, String carro, LocalDateTime retirada, String hashFinal)>`.

- [ ] **Step 1: testes que falham** em `ContratoCicloDeVidaIT`:
  - cancelar um pedido com contrato ASSINADO_CLIENTE apaga o contrato;
  - cancelar com contrato COMPLETO mantém o contrato e põe `guardar_ate` em hoje mais 5 anos (use o relógio de teste);
  - desativar o carro com contrato em andamento apaga o contrato;
  - um cliente com um pedido DEVOLVIDO de contrato COMPLETO e um DEVOLVIDO sem contrato exclui a conta. O primeiro fica com cliente nulo e o segundo some;
  - a lista de pedidos da equipe, depois disso, mostra "(conta excluída)" sem erro 500;
  - a busca pelo CPF desse cliente acha o contrato e o download do final funciona;
  - `LimpezaContratos.limpar()` com o relógio avançado 5 anos e 1 dia apaga o contrato e o pedido órfão;
  - a busca não mostra contratos de outra locadora.
- [ ] **Step 2:** rode e veja falhar.
- [ ] **Step 3:** implemente e rode `mvn -q test` com tudo passando.
- [ ] **Step 4: commit** `feat(contrato): guarda de 5 anos, exclusão de conta e busca`.

### Task 5: Tela do cliente para assinar (front)

**Arquivos:**
- Criar: `frontend/src/utils/contrato.js`, `frontend/src/utils/contrato.test.js` e `frontend/src/vitrine/AssinarContrato.jsx`.
- Modificar:
  - `frontend/src/services/api.js`;
  - `frontend/src/App.jsx`, com a rota `pedido/:pedidoId/contrato` dentro de `/l/:slug`, protegida para cliente como `alugueis`;
  - `frontend/src/pages/MeusPedidos.jsx`.

**Interfaces:**

- **Consome:** as rotas do cliente das Tasks 2 e 3 e `PedidoResponse.situacaoContrato`.
- **Produz em `api.js`:**
  - Um helper interno `requisicaoArquivo(caminho, metodo, corpo) -> Promise<Blob>`. É igual a `requisicao`, mas devolve `resposta.blob()` quando dá certo e lê `{mensagem}` quando dá erro.
  - `gerarContrato(pedidoId, dados) -> Blob`.
  - `enviarContratoAssinado(pedidoId, arquivo) -> PedidoResponse`.
  - `baixarMeuContrato(pedidoId) -> Blob`.
- **Produz em `utils/contrato.js`:**
  - `LIMITE_CONTRATO = 10 * 1024 * 1024`;
  - `validarDadosContrato({ endereco, cnh, rg }) -> string | null`, com as mesmas mensagens e regras do back-end (Task 2);
  - `conferirArquivoContrato(arquivo) -> string | null`:
    - "O contrato pode ter no máximo 10 MB";
    - "Envie o contrato em PDF" quando o tipo não é `application/pdf` e o nome não termina em `.pdf`;
  - `etapaDoContratoCliente(situacao) -> { texto, acao } | null`:
    - AGUARDANDO_CLIENTE → `{ texto: 'Falta assinar o contrato', acao: 'Assinar contrato' }`;
    - ASSINADO_CLIENTE → `{ texto: 'Contrato assinado por você. Falta a assinatura da locadora.', acao: null }`;
    - COMPLETO → `{ texto: 'Contrato assinado', acao: 'Baixar contrato' }`;
    - ASSINADO_BALCAO → `{ texto: 'Contrato assinado na locadora', acao: null }`;
    - null → null;
  - `baixarArquivo(blob, nome)`: cria um link `a[download]` temporário e libera a URL.

**Tela `AssinarContrato`, em 3 passos numa coluna, no padrão `ac-*`:**

1. **"Seus dados para o contrato":**
   - campos de endereço completo, número da CNH e RG;
   - a nota: "Esses dados vão só para dentro do contrato. Eles não ficam salvos no site.";
   - o botão "Gerar e baixar contrato".
   - Os três campos ficam lembrados só no aparelho, em `localStorage`, na chave `alugacar.contrato.{slug}`, envolvido em try/catch.
2. **"Assine pelo gov.br":** uma lista numerada com os passos da spec, mais o link `https://assinador.iti.br`, que abre em nova aba. A nota fixa: "Precisa de conta gov.br nível prata ou ouro. Se não conseguir, fale com a locadora pelo WhatsApp." O botão de WhatsApp vem de `linkWhatsApp`, com a mensagem "Olá, {locadora}! Não estou conseguindo assinar o contrato do pedido nº {id} pelo gov.br.".
3. **"Envie o contrato assinado":** o input `accept="application/pdf,.pdf"`, a checagem `conferirArquivoContrato` antes de enviar e a mensagem de erro da API embaixo. Quando dá certo, volta para `/l/{slug}/alugueis` com o aviso "Contrato enviado. Agora falta a assinatura da locadora."

**`MeusPedidos`:** o cartão de um pedido com `situacaoContrato` mostra `etapaDoContratoCliente(...).texto` e o botão `acao`. "Assinar contrato" leva à tela nova, e "Baixar contrato" chama `baixarMeuContrato` e `baixarArquivo`.

- [ ] **Step 1: testes que falham** em `contrato.test.js`:
  - `validarDadosContrato` com a CNH "123" dá a mensagem da CNH;
  - os dados válidos dão null;
  - `conferirArquivoContrato` com um arquivo de 11 MB dá a mensagem de tamanho;
  - um `.jpg` dá "Envie o contrato em PDF";
  - `etapaDoContratoCliente` dá o valor certo para cada uma das 4 situações e para null.
- [ ] **Step 2:** rode `cd frontend && npx vitest run src/utils/contrato.test.js` e veja falhar.
- [ ] **Step 3:** implemente os utils, a API, a tela, a rota e o cartão.
- [ ] **Step 4:** rode `npm test`, `npm run lint` e `npm run build`, todos passando.
- [ ] **Step 5: conferência no navegador** (5175, cliente de teste CPF 71460238001, senha teste123):
  - um pedido APROVADO mostra "Assinar contrato";
  - o PDF baixa com os dados;
  - mandar o PDF sem assinar mostra "Este contrato ainda não foi assinado".
  - A conferência é a 390px e a 1280px.
  - Não apague dados existentes.
- [ ] **Step 6: commit** `feat(frontend): cliente gera, assina e envia o contrato`.

### Task 6: Contrato na área da equipe (front)

**Arquivos:**
- Criar: `frontend/src/equipe/ContratoDoPedido.jsx`, `frontend/src/equipe/Contratos.jsx` e `frontend/src/equipe/ContratoDaLocadora.jsx`.
- Modificar:
  - `frontend/src/services/api.js`;
  - `frontend/src/pages/PedidosAgente.jsx`;
  - `frontend/src/equipe/ConfiguracaoLocadora.jsx`;
  - `frontend/src/utils/equipe.js`, com o item de menu `{ rotulo: 'Contratos', icone: 'documento', para: '/equipe/contratos' }` para os dois papéis;
  - `frontend/src/utils/contrato.js`;
  - `frontend/src/App.jsx`, com a rota `contratos` dentro de `/equipe`.

**Interfaces:**

- **Consome:** as rotas da equipe das Tasks 1, 3 e 4, e `requisicaoArquivo` da Task 5.
- **Produz em `api.js`:**
  - `baixarContratoEquipe(pedidoId, versao) -> Blob`;
  - `enviarContratoLocadora(pedidoId, arquivo)`;
  - `marcarContratoBalcao(pedidoId)`;
  - `buscarContratos(busca, page = 0)`;
  - `contratoPadrao()`.
- **Produz em `utils/contrato.js`:** `rotuloContratoEquipe(situacao) -> { texto, tom }`:
  - AGUARDANDO_CLIENTE → `('Aguardando o cliente', 'espera')`;
  - ASSINADO_CLIENTE → `('Assinado pelo cliente — falta a locadora', 'atencao')`;
  - COMPLETO → `('Contrato completo', 'ok')`;
  - ASSINADO_BALCAO → `('Assinado no balcão', 'ok')`.

**`ContratoDoPedido`, dentro do cartão do pedido em `PedidosAgente`, quando há `situacaoContrato`:**
- a etiqueta do `rotuloContratoEquipe`;
- em ASSINADO_CLIENTE: "Baixar o assinado pelo cliente" e "Enviar contrato com nossa assinatura" (input PDF, com a mesma checagem de 10 MB);
- em AGUARDANDO_CLIENTE ou ASSINADO_CLIENTE: "Marcar como assinado no balcão", com o `Confirmar` existente e o texto "Use só quando o cliente assinou o contrato em papel aqui na locadora.";
- em COMPLETO: "Baixar contrato", mais o código, o hash final em fonte pequena e o link "Conferir no validador do governo" para `https://validar.iti.gov.br`.
- **"Registrar retirada":** fica desabilitado, com a dica "Falta o contrato assinado pelas duas partes", quando a situação não é COMPLETO nem ASSINADO_BALCAO. O back-end já recusa também.

**`Contratos` (/equipe/contratos):**
- campo de busca com a dica "Nº do pedido, nome, CPF ou placa";
- lista com o código, o cliente, a marca "(conta excluída)" quando for o caso, o carro, a placa, a retirada e "Baixar contrato";
- paginação com o `Paginacao` existente.

**`ContratoDaLocadora`, nova seção "Contrato" em `ConfiguracaoLocadora`, só para o dono:**
- a caixa "Exigir contrato assinado pelo site";
- um textarea com o modelo e o contador "N de 50000";
- ao lado, ou abaixo no celular, a lista dos campos `{...}`, e um toque insere o campo no cursor;
- o botão "Voltar ao contrato padrão", que chama `contratoPadrao()` e põe o texto na caixa;
- o aviso fixo "Este é um modelo de partida. Peça a um advogado para revisar antes de usar.";
- tudo é salvo junto no "Salvar" existente.
- A prévia é o texto preenchido no front com dados de exemplo fixos ("Maria Exemplo", placa "ABC1D23" etc.), mostrado num bloco de leitura. A lista de campos vem de uma constante `CAMPOS_CONTRATO` em `utils/contrato.js`, idêntica à do back-end.
- Teste de unidade para `preencherPrevia(texto, exemplo)`: troca os campos e põe "não se aplica" nos vazios.

- [ ] **Step 1: testes que falham:** `rotuloContratoEquipe` com as 4 situações e `preencherPrevia`.
- [ ] **Step 2:** rode e veja falhar, implemente, e rode `npm test`, `npm run lint` e `npm run build`, todos passando.
- [ ] **Step 3: conferência no navegador:**
  - o dono edita o modelo, a prévia muda e salvar com `{cliente.email}` mostra a mensagem do back-end;
  - o atendente não vê a seção Contrato, mas vê o menu Contratos;
  - a retirada fica desabilitada sem contrato;
  - o balcão libera a retirada.
  - Use um pedido criado para o teste. Não mexa nos pedidos de teste que já existem.
- [ ] **Step 4: commit** `feat(frontend): contrato na área da equipe e modelo da locadora`.

### Task 7: Documentação e conferência com o gov.br de verdade

**Arquivos:**
- Modificar: `README.md` (rotas e fluxo do contrato) e `docs/superpowers/backlog-pos-etapa1.md` (o que ficou pendente).

- [ ] **Step 1:** atualize os documentos.
  - No README, descreva o fluxo, as rotas novas, os 10 MB e a guarda de 5 anos.
  - No backlog, registre que a conferência `POR_BYTES` contra um PDF assinado de verdade pelo gov.br depende do teste manual do Step 2.
- [ ] **Step 2: conferência manual, feita pelo dono do produto.** O executor não faz este passo; pede ao usuário. O usuário:
  1. gera um contrato de teste;
  2. assina em https://assinador.iti.br com a conta gov.br dele;
  3. envia o arquivo.
  O executor então confere no banco se `conferido_por_codigo` ficou false. Se ficou false, o gov.br preserva o original, e o caminho por bytes está confirmado. Se ficou true, registre no backlog que o gov.br regrava o arquivo, e que a conferência é feita pelo código.
- [ ] **Step 3: commit** `docs: contrato de locação no README e pendências`.
