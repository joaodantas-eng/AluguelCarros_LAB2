# Plano de implementação: terceira leva de melhorias

> **Para agentes:** SUB-SKILL OBRIGATÓRIA: use superpowers:subagent-driven-development para executar este plano tarefa por tarefa.

**Objetivo:** fazer o que sobrou da lista de 23 ideias aprovada em 27/11/2026 e que não depende do dono do produto, e as correções pequenas que valem a pena no `docs/superpowers/backlog-pos-etapa1.md`. Os itens da lista são:
- item 6: vistoria com fotos;
- item 8: adicionais;
- item 11: agenda da frota;
- item 17: manutenção e multas;
- item 21: instalar como app;
- item 22: primeiros passos da locadora nova.

O item 23 (endereço próprio por locadora) fica de fora, porque precisa de um domínio comprado pelo dono.

**Origem:** o dono pediu em 08/12/2026 ("Faz tudo"), depois de ler a lista do que faltava. As decisões abaixo foram tomadas pelo Claude com a delegação de 04/12/2026 ("pode ir fazendo e depois eu só decido no final") e fazem o papel de spec. O dono revisa no final.

**Tecnologia:**
- back-end: Spring Boot 4 / Java 25, PostgreSQL, Flyway, testes em H2;
- front-end: React 19 + Vite e vitest.

## Decisões (escolha do Claude, com delegação do dono)

1. **Correções do back-end** (do backlog)
   - **Aprovar também o cliente:** aprovar um pedido com essa opção marcada só muda a situação de um cliente `AGUARDANDO`. Um cliente `BLOQUEADO` continua bloqueado, e o pedido não é aprovado: dá 400 "Este cliente está bloqueado. Desbloqueie o cadastro antes de aprovar o pedido".
   - **Fotos de carro desativado:** a foto pública de um carro desativado, ou de uma locadora inativa, passa a dar 404, como o logo já dá.
   - **Envio malformado:** um envio de arquivo sem a parte `arquivo` (ou multipart malformado) responde 400 no formato `{ "mensagem": "Envie um arquivo" }`.
   - **Senha nova igual à atual:** dá 400 "A senha nova precisa ser diferente da atual", tanto para a equipe quanto para o cliente.
   - **Maiúsculas:** `toUpperCase()` passa a usar `Locale.ROOT` em `ConfiguracoesService`.
   - **Contrato próprio igual ao padrão:** a comparação ignora diferenças de fim de linha (CRLF) e espaços no fim do texto.
2. **Correções do front-end** (do backlog)
   - **Pedido duplicado:** o envio do pedido (revisão) e o de cadastro na hora ficam protegidos contra clique duplo por uma trava síncrona (`useRef`), não só pelo botão desabilitado.
   - **Telefone com 55:** o link `tel:` da ajuda põe `+` também quando o número já começa com 55 e tem 12 ou 13 dígitos.
   - **Cliente bloqueado:** na tela de clientes, o cliente bloqueado mostra o botão "Desbloquear" (com confirmação "Desbloquear {nome}?"), e não mais "Aprovar". As etiquetas "Bloqueado" e "Aguardando" ganham tons diferentes: Bloqueado fica em `erro`.
   - **Perfil do cliente:** "Trocar senha" envia só a troca de senha, sem gravar o nome e o celular editados e não salvos.
   - **Fotos do carro:** durante o envio de fotos, as setas de ordem e o botão de apagar ficam desabilitados.
   - **Voltar para a lista (Frota):** com alterações não salvas no formulário, pergunta "Sair sem salvar as alterações?".
   - **Bloqueios do carro:** um bloqueio que termina no passado some da lista sem precisar recarregar.
   - **Aviso de sucesso em Pedidos:** some ao trocar o filtro.
3. **Instalar como app**
   - **Vitrine:** cada locadora vira um app com o nome e o logo dela. O back-end serve:
     - `GET /api/vitrine/{slug}/manifest.webmanifest` (tipo `application/manifest+json`), com `name` = nome da locadora, `short_name` = nome cortado em 12 caracteres, `start_url` e `scope` = `/l/{slug}`, `display: standalone`, `theme_color` = a cor da marca, `background_color: #ffffff` e os ícones 192 e 512;
     - `GET /api/vitrine/{slug}/icone-{tamanho}.png`, só com 192 ou 512 (outro tamanho dá 404). O ícone é um PNG quadrado: o logo centralizado sobre fundo branco, com 12% de margem; sem logo, a inicial do nome em branco sobre a cor da marca. É gerado com Java2D e guardado em cache em memória por slug, tamanho e `logoAtualizadoEm`.
   - **Equipe:** um app "AlugaCar Equipe", com `GET /api/app/equipe.webmanifest` (`start_url` e `scope` = `/equipe`) e os ícones `GET /api/app/icone-{tamanho}.png` (as letras "AC" em branco sobre `#111111`).
   - **No front:**
     - `LayoutVitrine` coloca `<link rel="manifest">` e `<link rel="apple-touch-icon">` da locadora no `<head>` e tira ao sair; `LayoutEquipe` e `LoginEquipe` fazem o mesmo com os da equipe;
     - `index.html` ganha `<meta name="apple-mobile-web-app-capable" content="yes">`;
     - um service worker mínimo (`public/sw.js`) só repassa as requisições, sem guardar nada em cache, e só é registrado no build de produção (`import.meta.env.PROD`).
   - **Botão de instalar:** o componente `ui/BotaoInstalar.jsx` aparece na tela Ajuda da vitrine e na tela Locadora da equipe:
     - com `beforeinstallprompt`, mostra o botão "Instalar no celular";
     - no iPhone (Safari, sem o evento), mostra o texto "No iPhone: toque em Compartilhar e depois em Adicionar à Tela de Início";
     - já instalado (`display-mode: standalone`), não mostra nada.
4. **Primeiros passos da locadora nova** (só para o dono)
   - Um cartão "Primeiros passos" no topo da tela Pedidos, com 5 passos, cada um com um link para a tela certa:
     1. "Envie o logo" (`logoTipo` preenchido);
     2. "Cadastre o WhatsApp" (`whatsapp` preenchido);
     3. "Cadastre o primeiro carro" (pelo menos 1 carro ativo);
     4. "Coloque fotos em um carro" (pelo menos 1 foto);
     5. "Revise o contrato e as regras do aluguel", que fica feito quando o dono salva as configurações ao menos uma vez depois de criada a locadora (coluna `locadoras.configuracoes_revisadas`).
   - Mostra "3 de 5 feitos" e uma barra de progresso acessível.
   - O cartão some sozinho quando os 5 estão feitos. O dono também pode escondê-lo com "Esconder", que grava `locadoras.primeiros_passos_ocultos`.
   - **Rota:** `GET /api/locadora/primeiros-passos` (só dono) devolve `{ passos: [{ chave, feito }], feitos, total, oculto }`, e `PUT /api/locadora/primeiros-passos/oculto` esconde o cartão.
   - **Migração V16:** `locadoras.primeiros_passos_ocultos boolean NOT NULL DEFAULT false` e `configuracoes_revisadas boolean NOT NULL DEFAULT false`. As locadoras que já existem ficam com `configuracoes_revisadas = true`, porque já estão em uso.
5. **Agenda da frota** (dono e atendente)
   - **Tela:** `equipe/Agenda.jsx`, em `/equipe/agenda`. Mostra 14 dias a partir de hoje, com "Semana anterior", "Próxima semana" e "Hoje".
   - **A partir de 900 px:** uma grade com uma linha por carro ativo (nome, número da frota e placa) e uma coluna por dia. As faixas se estendem pelos dias:
     - **pedido:** com o nome do cliente e o status. APROVADO e RETIRADO na cor da marca; EM_ANALISE tracejado, com o texto "em análise";
     - **bloqueio:** cinza, com o motivo;
     - **devolução atrasada:** um RETIRADO cuja devolução prevista já passou se estende até hoje e ganha a etiqueta "Atrasado".
   - **No celular:** uma lista por carro, com as faixas em texto ("12/12 a 15/12 · Maria Souza · Aprovado") ou "Livre nos 14 dias".
   - Tocar numa faixa de pedido abre `/equipe/pedidos` com a busca preenchida pelo número do pedido.
   - **Rota:** `GET /api/locadora/agenda?inicio=AAAA-MM-DD&dias=14`, com `dias` de 7 a 31 (fora disso dá 400). Devolve `{ inicio, dias, carros: [{ automovelId, carro, numeroFrota, placa, faixas: [{ tipo: "PEDIDO"|"BLOQUEIO", pedidoId, status, cliente, inicio, fim, atrasado, motivo }] }] }`.
     - Entram os pedidos EM_ANALISE, APROVADO e RETIRADO que cruzam o período, e os DEVOLVIDO cuja devolução real cai no período (do início ao fim real).
     - Faz no máximo 3 consultas (carros, pedidos e bloqueios), sem N+1.
   - **Navegação:** "Agenda" fica na barra lateral para os dois papéis (`soBarraLateral`). No celular, a tela Frota ganha o link "Ver a agenda da frota" no topo.
6. **Adicionais** (cadeirinha, motorista extra, entrega...)
   - **Configuração:** a locadora cadastra até 10 adicionais, cada um com:
     - nome (de 2 a 40 caracteres);
     - valor (de R$ 0,01 a R$ 9.999,99);
     - cobrança `POR_DIA` ou `POR_ALUGUEL`;
     - situação ativo ou inativo.
     A tela é a seção "Adicionais" em Locadora. Um adicional não é apagado: é desativado, para não quebrar pedidos antigos.
   - **Pedido:** na revisão do pedido, o cliente marca os adicionais ativos, numa lista de caixas: "Cadeirinha infantil · R$ 15,00 por dia". O valor de cada um é `valor × diárias` (POR_DIA) ou `valor` (POR_ALUGUEL).
   - **Total do pedido:** `subtotal − desconto + adicionais`. O desconto por período não vale para os adicionais. O cálculo fica em `RegrasAluguel.valorTotal`, que passa a receber a lista de adicionais escolhidos e devolve `Preco` com o campo novo `valorAdicionais`.
   - **Retrato no pedido:** os adicionais escolhidos ficam gravados no pedido, em `pedido_adicionais` (nome, valor, cobrança e valor total). Mudar o adicional depois não muda os pedidos que já existem.
   - **Edição do pedido em análise:** o cliente pode trocar os adicionais. Se a lista de ids mudar, o preço é recalculado; se só a observação mudar, o preço continua como estava (regra da leva anterior).
   - **Onde aparecem:** na revisão, no cartão da equipe, em Meus aluguéis, no comprovante e no contrato, com o campo novo `{pedido.adicionais}` ("Cadeirinha infantil (R$ 75,00); Motorista extra (R$ 50,00)" ou "nenhum"). Os `CAMPOS` do back e do front continuam idênticos.
   - **Vitrine:** a página do carro mostra "Adicionais disponíveis" (só a lista, sem escolha).
   - **Migração V17:** as tabelas `adicionais` (id, locadora_id, nome, valor, cobranca, ativo, ordem) e `pedido_adicionais` (id, pedido_id, adicional_id que aceita nulo, nome, valor, cobranca, valor_total), mais `pedidos_aluguel.valor_adicionais numeric(10,2) NOT NULL DEFAULT 0`.
   - **Rotas:**
     - `GET /api/locadora/adicionais` e `POST /api/locadora/adicionais`, só dono;
     - `PUT /api/locadora/adicionais/{id}`, só dono;
     - a vitrine pública (`LocadoraPublicaResponse` ou o detalhe do carro) devolve os adicionais ativos;
     - `PedidoRequest` ganha `adicionais: [ids]`, opcional. Um id inativo ou de outra locadora dá 400 "Adicional indisponível".
7. **Vistoria com fotos**
   - **Na equipe:** o cartão de um pedido RETIRADO ou DEVOLVIDO ganha o botão "Vistoria", que abre a tela `equipe/Vistoria.jsx` (`/equipe/pedidos/{id}/vistoria`) com duas seções, "Na retirada" e "Na devolução".
   - **Fotos:** a equipe tira ou escolhe fotos (`<input type="file" accept="image/*" capture="environment" multiple>`), reduzidas no aparelho com `reduzirImagem`. São no máximo 12 fotos por momento, com até 5 MB cada, em JPEG, PNG ou WebP; o tipo é conferido pelos bytes, como nas fotos do carro.
     - As fotos da devolução só são aceitas com o pedido DEVOLVIDO.
     - As fotos da retirada são aceitas com o pedido RETIRADO ou DEVOLVIDO.
   - **Apagar:**
     - uma foto da retirada pode ser apagada enquanto o pedido está RETIRADO;
     - uma foto da devolução pode ser apagada até 48 horas depois de registrada a devolução;
     - depois disso as fotos ficam fixas e dá 400 "Esta foto já faz parte da vistoria e não pode ser apagada". Isso protege o cliente e a locadora.
   - **Cliente:** vê as fotos em Meus aluguéis, no pedido, em "Fotos da vistoria" (miniaturas que ampliam), só leitura. As fotos não são públicas: são buscadas com o token, como blob, e mostradas por `URL.createObjectURL`, que é revogado ao sair.
   - **Migração V18:** a tabela `fotos_vistoria` (id, pedido_id com FK, momento `RETIRADA`|`DEVOLUCAO`, ordem, tipo, bytes, criada_em e enviada_por_id com FK para funcionarios).
     - As fotos seguem o pedido. Na exclusão de conta do cliente, quando o pedido é apagado, as fotos dele também são; quando o pedido fica (contrato completo), elas ficam.
   - **Rotas:**
     - para a equipe: `GET` e `POST /api/locadora/pedidos/{id}/vistoria` (POST multipart com `arquivo` e `momento`), `GET /api/locadora/pedidos/{id}/vistoria/{fotoId}` (bytes) e `DELETE` da mesma;
     - para o cliente: `GET /api/cliente/pedidos/{id}/vistoria` e `GET /api/cliente/pedidos/{id}/vistoria/{fotoId}`;
     - todas isoladas por locadora e, no cliente, pelo dono do pedido. Outro dono dá 404.
8. **Manutenção e multas** (dono e atendente, na página do carro em Frota)
   - **Lembretes de manutenção**
     - Seção "Manutenção" na página do carro em Frota. Cada lembrete tem:
       - tipo: `TROCA_OLEO`, `REVISAO`, `LICENCIAMENTO`, `SEGURO` ou `OUTRO`;
       - descrição opcional (até 80);
       - data limite e/ou km limite (pelo menos um dos dois);
       - situação aberto ou concluído.
     - O km atual do carro é o maior km de retirada ou de devolução entre os pedidos dele; sem nenhum, é desconhecido.
     - Um lembrete aberto está **vencendo** quando a data limite está a 15 dias ou menos de hoje (ou já passou), ou quando o km atual está a 500 km ou menos do km limite (ou já passou). Ele mostra "Vence em 12/01/2027", "Venceu em 02/12/2026" ou "Faltam 320 km".
     - "Concluir" marca como concluído, com a data. Não há repetição automática: para a próxima troca, a equipe cria um lembrete novo.
   - **Multas**
     - Seção "Multas" na página do carro. A equipe registra a data e hora da infração, a descrição (até 120) e o valor.
     - O site acha sozinho o pedido em que o carro estava com um cliente naquela hora: um pedido RETIRADO ou DEVOLVIDO do carro, cuja retirada vem antes da infração e cuja devolução real (ou, se ainda não houve, o agora) vem depois dela.
     - A multa mostra "Com o carro: {nome}, pedido nº {id}" e o botão "Avisar pelo WhatsApp", com a mensagem pronta (`utils/whatsapp.js`). Sem pedido, mostra "Nenhum aluguel nessa data: o carro estava com a locadora".
     - Situação: `PENDENTE` (padrão), `COBRADA_DO_CLIENTE` ou `PAGA_PELA_LOCADORA`; a equipe troca por um seletor.
     - O cliente não vê as multas no site: a equipe fala com ele pelo WhatsApp.
   - **Aviso:** o resumo do dia (`ResumoDoDia`) ganha `manutencoesVencendo` e `multasPendentes`. A tela Pedidos mostra o aviso "2 lembretes de manutenção vencendo · 1 multa pendente", com link para Frota, quando algum número for maior que zero.
   - **Migração V19:**
     - as tabelas `lembretes_manutencao` (id, automovel_id com FK, tipo, descricao, data_limite, km_limite, concluido_em, criado_em);
     - e `multas` (id, automovel_id com FK, pedido_id que aceita nulo e tem FK, data_infracao, descricao, valor, situacao, criada_em).
     - Na exclusão de conta do cliente, as multas dos pedidos apagados ficam com `pedido_id = null`.
   - **Rotas:**
     - `GET` e `POST /api/locadora/automoveis/{id}/manutencao`, `PATCH /api/locadora/automoveis/{id}/manutencao/{lembreteId}/concluir` e `DELETE` do lembrete;
     - `GET` e `POST /api/locadora/automoveis/{id}/multas` e `PATCH /api/locadora/automoveis/{id}/multas/{multaId}` (`{situacao}`);
     - tudo isolado por locadora.
9. **Documentação:** README (funcionalidades, rotas e migrações até V19) e backlog (o que foi feito, os itens menores adiados e as decisões desta leva para o dono revisar).

## Restrições globais

- **Idioma e commits:** tudo voltado ao usuário, os comentários e os commits ficam em português. Os commits terminam com `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`, exatamente assim.
- **Segredos e migrações:**
  - nunca mostrar valores de `backend/.env`;
  - não alterar as migrações V1 a V15, a 8.1 nem o seed V900;
  - as migrações novas começam em V16 e têm DEFAULT nas colunas NOT NULL novas de tabelas existentes (o seed V900 roda fora de ordem).
- **Dinheiro:** valores em `BigDecimal` com 2 casas, arredondamento `HALF_UP`. No front, `formatarPreco`.
- **Navegação da equipe:** nenhuma aba nova na barra do celular (já são 6 abas). As telas novas entram na barra lateral (`soBarraLateral`) e ganham um link numa tela que já existe.
- **Ambiente:**
  - back-end na 8081: `cd backend && mvn -o -q spring-boot:run -Dspring-boot.run.profiles=dev,local -Dspring-boot.run.arguments=--server.port=8081`, em segundo plano. O dono autorizou reiniciar a 8081 e a 5175;
  - front em http://localhost:5175, com `API_PORT=8081`;
  - Maven sempre com `-o`;
  - as portas 8080 e 5173 são de outro projeto e não podem ser tocadas.
- **Dados do banco local:**
  - nunca apagar pedidos, clientes, fotos, contratos nem equipe existentes;
  - não gerar senha nem trocar senha dos clientes de teste (CPF 71460238001 e 38512099402, senha teste123) nem da equipe do seed (dono@estrela.test e atendente@estrela.test, senha no README);
  - nunca escrever senha em relatório;
  - os dados criados para testar (adicionais, lembretes, multas, fotos de vistoria) podem ficar no banco.
- **Testes verdes ao fim de cada tarefa:**
  - `cd backend && mvn -o -q test`;
  - `cd frontend && npm test && npm run lint && npm run build`.

## Foco da revisão

1. **Isolamento:** as fotos de vistoria, as multas, os lembretes, os adicionais e a agenda de uma locadora nunca aparecem para outra. As fotos de vistoria de um cliente nunca aparecem para outro cliente.
2. **Total com adicionais:** o total gravado no pedido bate com o que a revisão mostrou, com desconto e adicionais juntos. O desconto não incide sobre os adicionais. Pedidos antigos não mudam de valor.
3. **Vistoria fixa:** depois do prazo, nenhuma foto some, nem pela equipe nem pela limpeza. As fotos de pedido apagado (exclusão de conta) somem junto com ele.
4. **Multa no pedido certo:** uma infração no exato instante da retirada ou da devolução real cai no pedido. Uma infração entre dois aluguéis fica sem pedido. Um carro ainda RETIRADO conta até agora.
5. **Agenda sem N+1:** um pedido que começa antes do período, ou termina depois, aparece cortado nas bordas, e nunca some.

---

### Task 1: Correções do back-end
- **Requisitos:** decisão 1.
- **Testes:**
  - aprovar com "aprovar também o cliente" um cliente BLOQUEADO dá 400 e o pedido continua EM_ANALISE;
  - um cliente AGUARDANDO continua sendo aprovado;
  - a foto pública de um carro desativado dá 404;
  - o envio sem a parte `arquivo` dá 400 `{mensagem}`;
  - a senha nova igual à atual dá 400 para o cliente e para a equipe;
  - um contrato igual ao padrão com CRLF ou espaço no fim conta como padrão.
- **Commit:** `fix: correções pequenas do back-end (backlog)`

### Task 2: Correções do front-end
- **Requisitos:** decisão 2.
- **Testes:**
  - funções puras com teste no vitest: o telefone com 55, a escolha "Desbloquear" e o tom da situação;
  - teste de componente da trava contra clique duplo na revisão (dois cliques chamam a API uma vez só).
- **Commit:** `fix: correções pequenas do front-end (backlog)`

### Task 3: Instalar como app
- **Requisitos:** decisão 3.
- **Back-end:**
  - pacote novo `app/`, com `AppController` e `GeradorDeIcone` (Java2D, cache);
  - o `SecurityConfig` libera as rotas novas sem login, e `FiltroLocadoraAtiva` vale para o manifest da vitrine (locadora inativa dá 404).
- **Testes do back-end:**
  - o manifest tem `name`, `start_url` `/l/{slug}` e o content-type certo;
  - o ícone 192 é um PNG de 192×192;
  - o tamanho 100 dá 404;
  - um slug inexistente dá 404;
  - o manifest da equipe.
- **Front:**
  - a função pura `linksDoApp(slug)` (vitrine) / `linksDoApp(null)` (equipe), com teste;
  - `ui/BotaoInstalar.jsx`;
  - `public/sw.js`;
  - o registro em `main.jsx` só em PROD.
- **Commit:** `feat: instalar a vitrine e a área da equipe como app`

### Task 4: Primeiros passos
- **Requisitos:** decisão 4.
- **Migração V16.**
- **Testes do back-end:**
  - uma locadora nova tem 0 de 5;
  - com logo, WhatsApp, carro, foto e configurações salvas tem 5 de 5;
  - esconder grava;
  - o atendente recebe 403;
  - isolamento.
- **Front:**
  - `equipe/PrimeirosPassos.jsx` no topo de Pedidos, só para o dono;
  - `utils/primeirosPassos.js`, com os textos e os links de cada chave, com teste.
- **Commit:** `feat: primeiros passos da locadora nova`

### Task 5: Agenda da frota
- **Requisitos:** decisão 5.
- **Testes do back-end:**
  - um pedido que cruza o início é cortado e aparece;
  - um RETIRADO atrasado vai até hoje com `atrasado: true`;
  - um bloqueio aparece;
  - um carro desativado não aparece;
  - `dias = 40` dá 400;
  - isolamento;
  - no máximo 3 consultas (contagem como no relatório).
- **Front:**
  - `utils/agenda.js` com as funções puras (colunas dos dias, posição e largura de uma faixa na grade, texto da faixa no celular), com teste;
  - `equipe/Agenda.jsx`;
  - item na navegação e link na Frota.
- **Commit:** `feat: agenda da frota`

### Task 6: Adicionais
- **Requisitos:** decisão 6.
- **Migração V17.**
- **Testes do back-end:**
  - `valorTotal` com adicional POR_DIA e POR_ALUGUEL, com e sem desconto (o desconto não incide sobre o adicional);
  - o pedido grava o retrato;
  - mudar o adicional depois não muda o pedido;
  - adicional inativo ou de outra locadora dá 400;
  - a edição só da observação mantém o preço, e a troca de adicionais recalcula;
  - mais de 10 adicionais dá 400;
  - o campo `{pedido.adicionais}` no contrato;
  - os `CAMPOS` são idênticos.
- **Front:**
  - a seção em Locadora;
  - as caixas na revisão;
  - as linhas no resumo (`utils/pedido.js`), no cartão da equipe, em Meus aluguéis e no comprovante;
  - a lista na página do carro;
  - testes das funções puras.
- **Commit:** `feat: adicionais no pedido`

### Task 7: Vistoria com fotos
- **Requisitos:** decisão 7.
- **Migração V18.**
- **Testes do back-end:**
  - envio e listagem;
  - a 13ª foto dá 400;
  - foto da devolução em pedido RETIRADO dá 400;
  - apagar foto da retirada depois de DEVOLVIDO dá 400;
  - apagar foto da devolução depois de 48 h dá 400 e antes dá certo (com o `Clock` dos testes);
  - outro cliente e outra locadora dão 404;
  - a exclusão de conta apaga as fotos do pedido apagado e mantém as do pedido com contrato completo.
- **Front:**
  - `equipe/Vistoria.jsx`, o botão no cartão e a rota;
  - `vitrine/FotosVistoria.jsx` em Meus aluguéis;
  - funções de API com `requisicaoArquivo`;
  - teste das funções puras (pode apagar? texto do prazo).
- **Commit:** `feat: vistoria com fotos na retirada e na devolução`

### Task 8: Manutenção e multas
- **Requisitos:** decisão 8.
- **Migração V19.**
- **Testes do back-end:**
  - um lembrete vencendo por data (15 dias) e por km (500 km);
  - um lembrete sem data e sem km dá 400;
  - concluir;
  - uma multa no instante da retirada cai no pedido;
  - uma multa entre aluguéis fica sem pedido;
  - uma multa com o carro RETIRADO cai no pedido;
  - os números novos do resumo do dia;
  - isolamento;
  - a exclusão de conta deixa `pedido_id` nulo nas multas.
- **Front:**
  - `equipe/ManutencaoDoCarro.jsx` e `equipe/MultasDoCarro.jsx` na página do carro (como `BloqueiosDoCarro`);
  - `utils/manutencao.js`, com o vencimento e os textos, com teste;
  - o aviso em Pedidos;
  - a mensagem de WhatsApp da multa em `utils/whatsapp.js`, com teste.
- **Commit:** `feat: lembretes de manutenção e multas ligadas ao aluguel`

### Task 9: Documentação
- **Requisitos:** decisão 9.
- **Backlog:**
  - riscar os itens corrigidos nas tasks 1 e 2;
  - uma seção "Terceira leva" com o que foi feito, as decisões para o dono revisar e as pendências menores das revisões.
  - As decisões para revisar:
    - o prazo de 48 h da vistoria;
    - o desconto que não vale para os adicionais;
    - os 15 dias e 500 km de antecedência;
    - o cliente que não vê as multas;
    - a agenda com 14 dias;
    - a entrega no endereço tratada como adicional simples.
- **Commit:** `docs: terceira leva de melhorias`
