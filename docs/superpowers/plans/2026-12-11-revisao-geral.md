# Revisão geral (quinta leva) — plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deixar o AlugaCar mais seguro, estável, fácil de manter e fácil de usar para qualquer pessoa, corrigindo o que a revisão geral encontrou.

**Architecture:** Back primeiro (abuso, defeitos de regra, estabilidade, consultas), depois as fundações do front (erro de render, sessão, rotas preguiçosas, peças reaproveitáveis) e por fim o design da vitrine e da área da equipe. Cada tarefa fica verde sozinha.

**Tech Stack:** Spring Boot 4 / Java 25 / JPA / Flyway / H2 nos testes; React 19 + Vite + react-router 7, Vitest (só funções puras em `src/utils`), oxlint.

**Spec:** `docs/superpowers/analises/2026-12-11-revisao-geral.md` (achados com arquivo:linha) + as três decisões do dono abaixo.

## Decisões do dono (11/12/2026)

1. Tocar numa categoria no Início abre a lista dela na hora (a etiqueta pode balançar rapidamente antes).
2. Aprovar pedido exige marcar, um a um, os documentos que o carro pede (recebidos pelo WhatsApp). "Aprovar" só libera com todos marcados.
3. Limites contra abuso: CPF com dígito verificador; no máximo 5 cadastros de cliente por hora por IP; aluguel de no máximo 90 diárias; retirada no máximo 365 dias à frente; no máximo 3 pedidos EM_ANALISE por cliente na mesma locadora.

## Global Constraints

- Tudo em português (textos, mensagens, comentários, nomes novos).
- Erros da API sempre no formato `{"mensagem": "..."}`; "agora" vem do `Clock` injetável; dados isolados pela locadora do token.
- Não mexer nas portas 8080 e 5173. Back de teste em 8081, front em 5175.
- Não trocar senha das contas de teste nem apagar dados de teste. Não escrever senhas em relatório.
- Documentos do cliente só pelo WhatsApp (LGPD); o sistema nunca guarda CNH/comprovantes.
- Front: nada abaixo de 12px; alvos de toque ≥ 44px; nada depende só de cor; respeitar `prefers-reduced-motion`; usar os tokens de `estilos/tokens.css`.
- Não rodar formatador em arquivos inteiros; não usar `git add -f`; commits com o trailer `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- Verificação: back `cd backend && mvn -o -q test`; front `cd frontend && npm test && npm run lint && npm run build`.

## Review Focus

1. Cliente de teste existente (CPFs 71460238001 e 38512099402) continua entrando e pedindo depois do dígito verificador — teste no Task 1.
2. Pedido já em EM_ANALISE editado pelo cliente (mudar datas) não conta como "4º pedido" — teste no Task 1.
3. Sessão vencida no meio de um formulário da equipe volta para a mesma tela depois do login — teste de `enderecoDeEntrada` no Task 5.
4. Pedido aprovado de carro que não exige documento nenhum: a caixa de aprovar não trava — teste de `podeAprovar` no Task 11.
5. Foto de celular grande (4000×3000) continua sendo aceita e sai reduzida — teste no Task 3.

---

### Task 1: Limites contra abuso e valores sem teto (back)

**Files:**
- Modify: `backend/.../regras/Cpf.java`, `regras/RegrasAluguel.java`, `vitrine/VitrineService.java` (cadastro), `pedido/DisponibilidadeService.java` ou `cliente/PedidoClienteService.java` (criação do pedido), `seguranca/LimiteDeTentativas.java` (nova conta "cadastro por IP"), controller do cadastro público (ler IP via `HttpServletRequest.getRemoteAddr()`).
- Test: `CpfTest` (novo ou existente), `RegrasAluguelTest`, novo `LimitesDoPedidoIT`.

**Interfaces:**
- Produces: `Cpf.valido(String)` passa a conferir os dois dígitos verificadores e recusa 11 dígitos iguais; `RegrasAluguel.MAXIMO_DE_DIARIAS = 90`, `RegrasAluguel.ANTECEDENCIA_MAXIMA_DIAS = 365`; `PedidoClienteService.MAXIMO_EM_ANALISE = 3`.

Mensagens exatas (400):
- CPF: "Confira o CPF: os números não formam um CPF válido."
- Cadastro: 429 "Muitos cadastros feitos daqui em pouco tempo. Tente de novo daqui a uma hora." (5 por hora por IP, janela deslizante como os outros limites de `LimiteDeTentativas`).
- Período: "O aluguel pode ter no máximo 90 diárias. Para períodos maiores, fale com a locadora."
- Antecedência: "A retirada pode ser marcada até 1 ano à frente."
- Em análise: "Você já tem 3 pedidos esperando resposta nesta locadora. Aguarde a resposta antes de fazer outro."
- Total acima de 99.999.999,99 (aluguel ou extras) → 400 "O valor passou do limite que o sistema aceita. Confira as datas e os valores." em vez de 500.

- [ ] Testes que falham: CPF `52998224725` válido, `52998224724` inválido, `11111111111` inválido, os dois CPFs de teste válidos; 91 diárias recusado e 90 aceito; retirada a 366 dias recusada; 4º pedido EM_ANALISE recusado e edição de um dos 3 aceita; 6º cadastro do mesmo IP em 1h recebe 429; extra de atraso gigantesco devolve 400.
- [ ] Implementar; conferir que dados de seed (V900) não violam a regra nova.
- [ ] `mvn -o -q test` verde; commit `feat: limites contra cadastros e pedidos abusivos`.

### Task 2: Regras que falhavam: retirada dupla e senha atual do cliente (back + Perfil)

**Files:** `locadora/PedidoLocadoraService.java` (`registrarRetirada`), `cliente/PerfilRequest.java`, `cliente/PerfilClienteService.java`, o request de exclusão de conta do cliente, `frontend/src/pages/Perfil.jsx`, `frontend/src/services/api.js`.

- Retirada: travar o carro (mesma trava usada na reserva) e, se outro pedido do mesmo carro estiver RETIRADO, 400 "O carro ainda não foi devolvido do pedido nº X. Registre a devolução dele antes."
- Cliente: trocar senha e excluir conta exigem `senhaAtual` (campo novo). Errada → 400 "A senha atual não confere." com `LimiteDeTentativas.contaDaTrocaDeSenha` (5 erros → 429 com a mensagem já usada pela equipe). Alterar só nome/celular não pede senha.
- Front: Perfil ganha o campo "Senha atual" que aparece quando há senha nova, e na confirmação de excluir conta.
- [ ] Testes IT: segunda retirada recusada; troca sem/errada/certa; exclusão sem senha recusada.
- [ ] Commit `fix: carro não sai duas vezes e cliente confirma a senha atual`.

### Task 3: Estabilidade do servidor: fuso, imagens e PDF (back)

**Files:** `AluguelCarrosApplication.java` (ou a classe `main`), `application.properties`, `app/GeradorDeIcone.java`, `midia/MidiaService.java`, `vistoria/VistoriaService.java`, `contrato/ContratoService.java`, novo `midia/Imagens.java`.

**Interfaces:**
- Produces: `Imagens.dimensoes(byte[]) -> Dimension` (lê só o cabeçalho via `ImageReader`, sem decodificar); `Imagens.reduzir(byte[], int ladoMaximo) -> byte[]` (JPEG qualidade 0.85, mantém proporção; se já for menor, devolve os bytes originais); `Imagens.MAXIMO_DE_PIXELS = 40_000_000`.
- Fuso: `TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))` no início do `main`, antes do Spring; manter `hibernate.jdbc.time_zone` coerente (mesmo fuso). Comentário explicando o porquê.
- Imagens: logo, foto do carro e foto de vistoria recusam acima de 40 MP com 400 "A imagem é grande demais. Envie uma foto de até 40 megapixels."; fotos do carro e da vistoria são reduzidas para 1600 px no lado maior antes de gravar; o logo é recusado acima de 2000 px no lado maior ("O logo pode ter no máximo 2000 pixels de lado.").
- `GeradorDeIcone`: falha ao decodificar (inclusive `OutOfMemoryError`/`Error`) entra no cache como "sem ícone" para não repetir.
- `ContratoService`: ler e validar o PDF (texto, hash) antes de abrir a transação; dentro da transação só travar e gravar (mesmo padrão `TransactionTemplate` do `GeradorDeIcone`). `spring.jpa.properties.jakarta.persistence.lock.timeout=5000`.
- [ ] Testes: foto 4000×3000 aceita e gravada com lado maior 1600; imagem de 8000×6000 recusada (gerar PNG pequeno em bytes com cabeçalho grande não é viável — gere uma `BufferedImage` 1×1 e teste `dimensoes` + um PNG real 7000×6000 de cor única, que comprime bem); envio de contrato continua passando nos ITs existentes.
- [ ] Commit `fix: servidor estável com fotos grandes, PDFs e fuso fixo`.

### Task 4: Consultas, erros e detalhes do back

**Files:** `vitrine/VitrineService.java`, `pedido/PedidoRepository.java`, `locadora/ClienteLocadoraController.java`, `cliente/ClienteRepository.java`, `comum/CacheExpiravel.java`, `seguranca/ValidadorDeSessao.java`, `model/Locadora.java` + migração Flyway nova (`version bigint not null default 0`), `TratadorDeErros.java`, `locadora/AgendaService.java`/`AgendaController.java`, `equipe/EquipeService.java`, `locadora/PedidoLocadoraController.java`, `dto/PedidoResponse.java`.

- Vitrine e `ocupacoesDo`: DEVOLVIDO só entra se `devolucaoReal >= :inicioDaBusca` (filtro na consulta, não em memória).
- Clientes: uma consulta agrupada para contar pedidos da página; filtros novos `situacao` (AGUARDANDO/APROVADO/BLOQUEADO) e `busca` (nome contém, sem caixa; CPF ou celular só dígitos, começa com) — tudo no servidor.
- Pedidos da equipe: `busca` opcional além do `numero` — nome do cliente (contém) ou CPF (dígitos).
- `PedidoResponse` ganha `List<DocumentoExigido> documentosExigidos` (do carro; lista vazia se não houver). Usado no Task 11.
- Caches: remover vencidos a cada escrita quando passar de 1000 entradas (ou agendado, como `LimiteDeTentativas`).
- `Locadora` com `@Version`; conflito → 409 "Outra pessoa salvou as configurações agora há pouco. Recarregue a página e tente de novo."
- `TratadorDeErros`: `ErrorResponseException`, `ServletException` de parâmetro faltando, 405 e 415 saem como `{mensagem}` em português ("Falta a informação: ano.", "Essa ação não existe neste endereço.", "Formato de envio não aceito.").
- Agenda: `inicio` fora de 2000-01-01..2100-12-31 ou `dias` fora de 1..62 → 400 "Escolha uma data entre 2000 e 2100."
- `EquipeService.cadastrar`: só a restrição do e-mail vira "e-mail repetido"; reconhecer pelo nome da restrição com um utilitário único `comum/Restricoes.violou(DataIntegrityViolationException, String nome)` usado também por `VitrineService` e `AutomovelLocadoraService`.
- [ ] Testes IT para cada item com regra (filtros de clientes, busca de pedidos, devolvido antigo fora da vitrine, 409, formatos de erro, agenda).
- [ ] Commit `fix: consultas mais leves, filtros no servidor e erros sempre em português`.

### Task 5: Fundações do front: erro de render e sessão

**Files:** novo `frontend/src/ui/LimiteDeErro.jsx`, `main.jsx`, `vitrine/LayoutVitrine.jsx`, `equipe/LayoutEquipe.jsx`, `services/api.js`, `App.jsx`, `pages/LoginEquipe.jsx`, `equipe/FotosDoCarro.jsx`, `equipe/Vistoria.jsx`, novo `equipe/useEnvioDeFotos.js`, `utils/sessao.js` (novo, puro) + teste.

**Interfaces:**
- `LimiteDeErro` (class component, `getDerivedStateFromError`): mostra "Algo deu errado nesta tela." + botão "Recarregar a página" (`location.reload()`) + link "Voltar ao início"; chave `resetKeys` = `location.pathname` para limpar ao trocar de tela. Um na raiz e um em volta de cada `<Outlet>` dos dois layouts.
- `api.js`: `class SessaoVencida extends Error`; `chamar` lança `SessaoVencida` em vez de devolver `null` (401 com sessão, ou 401/403 numa rota `/locadora/**` ou `/cliente/**` sem sessão compatível). As telas não mostram `SessaoVencida` (helper `ehSessaoVencida(erro)`).
- `utils/sessao.js`: `enderecoDeEntrada(sessao, caminhoAtual)` → `/l/{slug}/entrar?volta=...` ou `/equipe/entrar?volta=...` (`volta` só caminho interno, mesma regra já usada no login do cliente). `LoginEquipe` passa a respeitar `?volta=`.
- `App`: ouve o evento `storage` da chave da sessão e chama `setSessao` com o valor novo (sair em outra aba sai aqui; trocar de perfil manda para a entrada certa).
- `useEnvioDeFotos(enviar)`: o laço de envio único, que ignora retorno vazio; usado por FotosDoCarro e Vistoria.
- [ ] Testes puros de `enderecoDeEntrada` (cliente, equipe, volta externa recusada).
- [ ] Commit `fix: tela nunca fica branca e a sessão vencida volta para onde estava`.

### Task 6: Rotas sob demanda e CSS por área

**Files:** `App.jsx`, `estilos/componentes.css` → `estilos/comum.css`, `estilos/vitrine.css`, `estilos/cliente.css`, `estilos/equipe.css`, `main.jsx`.

- `lazy()` para todas as telas da equipe, `MeusPedidos`, `AssinarContrato`, `Comprovante`, `Perfil` e `/dev/componentes`; `<Suspense>` com um carregando discreto ("Carregando…" centralizado, `aria-busy`) dentro dos layouts. O `qrcode` deve sair do pacote inicial.
- Dividir `componentes.css` pelas seções que ele já tem, sem mudar uma linha de regra, importando os arquivos na mesma ordem em `main.jsx` (mudança só de organização, nada visual).
- [ ] `npm run build` sem o aviso de pacote acima de 500 kB; comparar visualmente vitrine e Pedidos antes/depois.
- [ ] Commit `perf: site do cliente baixa só o que usa`.

### Task 7: Peças reaproveitáveis e arquivos menores (front)

**Files:** novo `ui/Folha.jsx`; `equipe/Confirmar.jsx`, `pages/Clientes.jsx` (ConfirmarBloqueio), `vitrine/SeletorDatas.jsx`, `ui/FotoAmpliada.jsx`, `RegrasAluguel`; `pages/PedidosAgente.jsx` → pasta `equipe/pedidos/` (`Pedidos.jsx`, `CaixaAvaliar.jsx`, `CaixaRetirar.jsx`, `CaixaDevolver.jsx`, `usePrevia.js`, `ConfirmarNoCartao.jsx`); mover `pages/{Clientes,Frota,LoginEquipe}.jsx` para `equipe/` e `pages/{MeusPedidos,Perfil,Login,Cadastro}.jsx` para `cliente/`; `utils/dinheiro.js` (centavos, formatar) e `utils/datas.js` (doisDigitos, MESES, SEMANA, DIA_EM_MS, dia UTC) com os duplicados apontando para eles; apagar `paraCampoDataHora`; novo `ui/useCarga.js`.

**Interfaces:**
- `<Folha aberta titulo aoFechar>`: `<dialog>` com `showModal()`, fecha com Esc, guarda o elemento que tinha o foco ao abrir e devolve o foco a ele ao fechar (no `useLayoutEffect` de limpeza).
- `useCarga(carregar, deps) -> { dados, erro, carregando, recarregar }`: descarta resposta antiga, ignora `SessaoVencida`, `recarregar` mostra "carregando" de novo. Aplicar nas listas: Pedidos, Frota, Clientes, Contratos, Agenda, Relatório, MeusPedidos.
- Caixas abertas no cartão levam o foco ao primeiro campo; ao fechar com sucesso, o foco volta ao cartão.
- [ ] Testes de `utils/dinheiro.js` e dos ajudantes movidos; lint/build verdes; nenhuma mudança visual.
- [ ] Commit `refactor: peças únicas para folhas, carregamento, dinheiro e datas`.

### Task 8: Vitrine: navegação e carregamento

**Files:** `vitrine/LayoutVitrine.jsx`, `vitrine/Inicio.jsx`, `vitrine/Categoria.jsx`, `vitrine/PaginaCarro.jsx`, `vitrine/RevisarPedido.jsx`, `vitrine/contexto.js`, `vitrine/Ajuda.jsx`, `pages|cliente/Login.jsx`, CSS da vitrine.

- Ao trocar de endereço (PUSH/REPLACE), voltar ao topo; ao voltar (POP), manter a posição.
- Início: tocar na etiqueta abre `/l/{slug}/carros?categoria=X` com as datas (balança 250 ms antes, sem atraso com movimento reduzido). O porta-chaves vira "Ver todos os carros".
- Esqueletos com a forma dos cartões (Categoria) e do chaveiro (Revisão); a página do carro passa o carro carregado no `state` para a Revisão mostrar na hora e só revalidar.
- `useDatasDaVitrine` usa `useHoje()`; se a data da URL ficou no passado, mostra aviso "As datas escolhidas já passaram. Escolha novas datas." em vez de trocar sozinho.
- Lista vazia com filtros ganha botão "Limpar filtros"; carro ocupado mostra "Mudar datas"; faixa de filtros com dica de rolagem (sombra na borda); placeholder da busca curto ("Buscar carro"); "Hatchs" → "Ver carros hatch" (texto por categoria, sem plural inventado).
- Ajuda: endereço com "Ver no mapa" (reusar `enderecoNoMapa`); sem rolagem fantasma.
- Login do cliente: "Voltar" respeita `?volta=`; o Início não mostra "Entrar" com sessão de equipe.
- [ ] Conferir no navegador a 375px: abrir carro começa no topo; tocar Hatch abre a lista.
- [ ] Commit `feat: vitrine abre direto, começa no topo e não fica em branco`.

### Task 9: Vitrine: revisão do pedido e formulários

**Files:** `vitrine/RevisarPedido.jsx`, `vitrine/DadosDoCliente.jsx`, `pages|cliente/Cadastro.jsx`, `vitrine/PaginaCarro.jsx`, `utils/` (novas `mascararCpf`, `mascararCelular`, com testes), CSS.

- Barra fixa no rodapé com o total e "Enviar pedido · R$ X" (desligado sem o aceite, com o motivo visível em texto); "Regras do aluguel" recolhidas atrás do link do aceite; frase do desconto só aparece quando há desconto no período.
- Erros de campo junto do campo (`aria-describedby`), não só no fim.
- CPF e celular com máscara enquanto digita, `inputMode="numeric"`, limite de dígitos.
- Senha com botão "Mostrar" (Cadastro, Login, Perfil).
- Formulário da revisão guardado em `sessionStorage` (sem senha) para sobreviver à ida ao WhatsApp.
- Notas que explicam o processo em 14px (`.ac-nota` e texto do porta-chaves); 12px só para legendas.
- Página do carro: "Adicionais disponíveis" sem o ícone de "+" (ícone neutro) e com o texto "Você escolhe na revisão do pedido."; "Caução" com explicação curta ("valor que fica reservado e volta no fim do aluguel").
- [ ] Testes de máscara; conferir no navegador sem enviar pedido.
- [ ] Commit `feat: revisão do pedido curta, com o total junto do botão`.

### Task 10: Equipe: navegação e consistência

**Files:** `utils/equipe.js` (abas), `equipe/LayoutEquipe.jsx`, `ui/Icone.jsx`, `equipe/Clientes.jsx`, `equipe/pedidos/Pedidos.jsx`, `equipe/Frota.jsx`, `equipe/Relatorio.jsx`, `equipe/Vistoria.jsx`, `equipe/DetalhesPedido.jsx`, `equipe/Agenda.jsx`, CSS.

- Celular: abas Pedidos, Agenda, Frota, Clientes e "Mais" (abre lista com Contratos, Equipe, Relatório, Locadora, Minha conta, Sair). Contratos com ícone próprio (documento), diferente de Pedidos.
- Clientes: filtros e busca (nome, CPF, celular) no servidor (Task 4); Pedidos: campo de busca aceita número, nome ou CPF.
- Filtro e página de Pedidos no endereço (`?status=&pagina=`), sobrevivem a abrir a vistoria e voltar.
- Nomes únicos: "Esperando resposta" em número, chip e status; botão continua "Avaliar". Número do carro sempre "Nº 01" (`NumeroFrota`) e com categoria escrita na Frota (`comCategoria`).
- Selo "Cliente novo" não aparece quando o cliente já está aprovado; vistoria fechada não oferece "Tirar ou escolher fotos".
- Chips sem bolinha no "Todos"; agenda do celular com os três botões numa linha; cancelamento diz "O cliente não recebe aviso automático; avise pelo WhatsApp."; "Excluir" da Frota vira link discreto dentro da edição, não ao lado de "Editar" na lista.
- Relatório usa `useHoje`; jargão: tirar "/equipe/entrar" do texto (usar "a página de entrada da equipe" + link).
- [ ] Conferir no navegador a 375px e 1366px.
- [ ] Commit `feat: área da equipe com menu do celular e nomes consistentes`.

### Task 11: Equipe: cartão do pedido com próximo passo e aprovação com documentos

**Files:** `equipe/pedidos/Pedidos.jsx`, `equipe/pedidos/CaixaAvaliar.jsx`, `equipe/ContratoDoPedido.jsx`, `equipe/DetalhesPedido.jsx`, novo `utils/proximoPasso.js` + teste, `utils/aprovacao.js` + teste, CSS.

**Interfaces:**
- `proximoPasso(pedido) -> { acao, rotulo, etapas: [{texto, feita}] }` com `acao` em `'AVALIAR' | 'ASSINAR_NO_BALCAO' | 'RETIRAR' | 'DEVOLVER' | 'RECEBER_EXTRAS' | null`.
  - EM_ANALISE → AVALIAR "Avaliar pedido".
  - APROVADO sem contrato assinado → ASSINAR_NO_BALCAO "Marcar contrato como assinado no balcão"; com contrato → RETIRAR "Marcar retirada".
  - RETIRADO → DEVOLVER "Registrar devolução". DEVOLVIDO com extras não pagos → RECEBER_EXTRAS. Demais → null.
  - `etapas` de APROVADO: "Contrato assinado", "Retirada"; mostradas como lista numerada com ✓ escrito (não só cor).
- `podeAprovar(documentosExigidos, marcados) -> boolean` (true quando a lista é vazia).
- Cartão: um botão principal = próximo passo; demais ações ("Lembrar pelo WhatsApp", "Marcar como pago", "Corrigir devolução", "Vistoria") em linha de botões secundários; "Cancelar pedido" por último, separado, estilo de perigo discreto.
- Caixa de aprovar: lista de caixas de marcar, uma por documento ("CNH recebida", "Comprovante de residência recebido", "Comprovante de renda recebido", "Caução combinada", "Outro documento recebido"), botão "Pedir documentos pelo WhatsApp" (mensagem pronta com os nomes), "Aprovar" desligado com o texto "Marque os documentos recebidos para aprovar." enquanto faltar algum. Recusar não exige marcar.
- [ ] Testes de `proximoPasso` (cada status) e `podeAprovar` (lista vazia, parcial, completa).
- [ ] Commit `feat: cartão do pedido mostra o próximo passo e aprovar confere documentos`.

### Task 12: Equipe: carro com endereço próprio e telas longas com proteção

**Files:** `App.jsx` (rota `frota/:id`), `equipe/Frota.jsx`, novo `equipe/EditarCarro.jsx`, `equipe/ConfiguracaoLocadora.jsx`, novo `ui/useAvisoAoSair.js`, CSS.

- `/equipe/frota/:id` (e `/equipe/frota/novo`) abre a edição; o voltar do navegador volta à lista.
- `useAvisoAoSair(temMudanca)`: `beforeunload` enquanto houver mudança não salva; os botões internos de voltar já perguntam.
- Locadora: seções recolhíveis (Dados e marca, Regras e preços, Contrato, Adicionais) com a primeira aberta; barra "Salvar alterações" fixa no rodapé só quando há mudança; avisos de que logo e adicionais salvam na hora.
- [ ] Conferir no navegador sem salvar nada real (cancelar no fim).
- [ ] Commit `feat: edição do carro com endereço e configurações sem perda`.

### Task 13: Documentação

**Files:** `README.md` (seção "✨ Revisão geral"), `docs/superpowers/backlog-pos-etapa1.md` (riscar o que foi feito, corrigir os itens já resolvidos: `buscarLocadora` usada, lint com 0 avisos; acrescentar o que ficou: testes em PostgreSQL com Testcontainers quando houver Docker, LAZY nas relações do JPA, componente único de busca "da minha locadora", dividir `ContratoService`, armazenar fotos fora do banco, migrar para `createBrowserRouter` para usar `useBlocker`).
- [ ] Commit `docs: revisão geral`.
