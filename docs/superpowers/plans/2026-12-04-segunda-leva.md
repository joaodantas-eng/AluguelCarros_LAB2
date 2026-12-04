# Plano de implementação: segunda leva de melhorias

> **Para agentes:** SUB-SKILL OBRIGATÓRIA: use superpowers:subagent-driven-development para executar este plano tarefa por tarefa.

**Objetivo:** fazer as melhorias que sobraram da lista aprovada em 27/11/2026 e que não dependem do dono do produto:
- item 5: regras claras no carro;
- item 7: comprovante;
- item 9: desconto por período;
- item 14: pagamento;
- item 15: km e combustível;
- item 18: relatório;
- a troca de senha pela equipe, que ficou pendente na leva anterior.

**Origem:** o dono pediu em 04/12/2026: "Tem mais alguma coisa para fazer que não depende de mim? Pode ir fazendo e depois eu só decido no final." As decisões abaixo foram tomadas pelo Claude com essa delegação e fazem o papel de spec. O dono revisa no final.

**Tecnologia:**
- back-end: Spring Boot 4 / Java 25, PostgreSQL, Flyway, testes em H2;
- front-end: React 19 + Vite e vitest.

## Decisões (escolha do Claude, com delegação do dono)

1. **Minha conta da equipe**
   - Dono e atendente ganham a tela "Minha conta" (`/equipe/conta`), onde trocam a própria senha. A troca pede a senha atual e a nova (mínimo de 6 caracteres e no máximo 72 bytes, como no cliente).
   - A troca encerra as outras sessões e devolve um token novo, como no perfil do cliente.
   - A mensagem "Use Meu perfil para trocar a sua senha" passa a ser "Use Minha conta para trocar a sua senha".
2. **Regras claras do aluguel**
   - Cada locadora configura quatro regras:
     - **combustível:** `MESMO_NIVEL` (padrão), `TANQUE_CHEIO` ou `SEM_REGRA`;
     - **quilometragem:** livre (padrão) ou com limite por dia (de 50 a 2000) e valor por km excedente (R$);
     - **franquia do seguro:** em R$, opcional;
     - **taxa por hora de atraso:** em R$, opcional.
   - As regras aparecem na página do carro e na revisão do pedido, antes de enviar, numa caixa "Regras do aluguel" com frases simples:
     - "Devolva com o mesmo nível de combustível";
     - "Até 200 km por dia; acima disso, R$ 0,80 por km";
     - "Franquia do seguro: R$ 2.000,00";
     - "Atraso: R$ 25,00 por hora".
   - Uma regra sem valor não aparece.
   - Elas entram no contrato como campos novos: `{regras.combustivel}`, `{regras.km}`, `{regras.franquia}` e `{regras.atraso}`. O contrato padrão ganha uma cláusula com elas. Os `CAMPOS` do back e do front continuam idênticos.
3. **Desconto por período**
   - A locadora pode dar desconto percentual a partir de 7 diárias e a partir de 30 diárias, de 0 a 50%, ambos opcionais. Vale o maior desconto aplicável.
   - O cálculo fica num único lugar (`RegrasAluguel.valorTotal`). A vitrine, o pedido e a revisão mostram a linha "Desconto de 10% (7 diárias ou mais): −R$ 90,30".
   - Pedidos que já existem não mudam: o desconto vale só para pedidos novos e fica gravado no pedido.
4. **Comprovante do pedido**
   - O cliente tem a página `/l/{slug}/pedido/{id}/comprovante`, feita para imprimir ou salvar como PDF pelo navegador, com:
     - a locadora;
     - o número do pedido;
     - o carro;
     - as datas;
     - as diárias, o desconto e o total;
     - a caução;
     - as regras do aluguel daquele momento;
     - a situação.
   - Ela tem o botão "Imprimir ou salvar em PDF" (`window.print()`) e CSS de impressão.
   - O link fica no cartão de Meus aluguéis.
5. **Pagamento**
   - O pedido ganha `situacaoPagamento`, que pode ser `A_COMBINAR` (padrão) ou `PAGO`, além de `pagoEm`. A equipe marca "Pago" ou desfaz no cartão do pedido, com confirmação.
   - A locadora pode cadastrar uma chave Pix (texto, até 120 caracteres). Quando há chave e o pedido está APROVADO e não pago, o cliente vê "Pague pelo Pix: {chave}" com o botão "Copiar chave".
   - O site não processa pagamento: só registra a situação.
6. **Km e combustível na retirada e na devolução**
   - Ao registrar a retirada, a equipe informa o km do painel e o nível de combustível: `VAZIO`, `UM_QUARTO`, `METADE`, `TRES_QUARTOS` ou `CHEIO`. Ao registrar a devolução, informa os mesmos dois dados.
   - Com limite de km, o site calcula o km excedente (km rodado − limite × diárias) e o valor extra.
   - O site também calcula as horas de atraso (devolução real depois da prevista, arredondadas para cima) e o valor extra, quando há taxa de atraso.
   - Com regra de combustível, mostra "Combustível abaixo do combinado" quando o nível da devolução é menor que o exigido. Não há cobrança automática de combustível.
   - O resumo da devolução mostra os extras ("Km excedente: 120 km = R$ 96,00"; "Atraso: 3 h = R$ 75,00"), o total dos extras e o total geral. Os extras ficam gravados no pedido.
   - Os campos novos são opcionais, para não quebrar o fluxo de hoje: sem km, não há cálculo de km.
7. **Relatório do mês** (só para o dono, na tela nova "Relatório", `/equipe/relatorio`)
   - escolha de mês e ano;
   - faturamento: a soma de `valorTotal` mais os extras dos pedidos DEVOLVIDO com devolução real no mês;
   - número de aluguéis devolvidos;
   - ocupação por carro: os dias alugados no mês ÷ os dias do mês, em %, contando os pedidos APROVADO, RETIRADO e DEVOLVIDO que cruzam o mês;
   - a lista ordenada da maior para a menor ocupação.
   - Tudo é calculado por consulta, sem carregar a frota inteira com N+1.

## Restrições globais

- **Idioma e commits:** tudo voltado ao usuário, os comentários e os commits ficam em português. Os commits terminam com `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`, exatamente assim.
- **Segredos e migrações:**
  - nunca mostrar valores de `backend/.env`;
  - não alterar as migrações V1 a V9, a 8.1 nem o seed V900;
  - as migrações novas começam em V10 e têm DEFAULT nas colunas NOT NULL novas de tabelas existentes.
- **Dinheiro:** valores em `BigDecimal` com 2 casas, arredondamento `HALF_UP`. No front, `formatarPreco`.
- **Ambiente:**
  - back-end na 8081: `cd backend && mvn -o -q spring-boot:run -Dspring-boot.run.profiles=dev,local -Dspring-boot.run.arguments=--server.port=8081`, em segundo plano. O dono autorizou reiniciar a 8081 e a 5175;
  - front em http://localhost:5175, com `API_PORT=8081`;
  - Maven sempre com `-o`;
  - as portas 8080 e 5173 são de outro projeto e não podem ser tocadas.
- **Dados do banco local:**
  - nunca apagar pedidos, clientes, fotos, contratos nem equipe existentes;
  - não gerar senha nem trocar senha dos clientes de teste (CPF 71460238001 e 38512099402, senha teste123) nem da equipe do seed (dono@estrela.test e atendente@estrela.test, senha no README);
  - para testar a troca de senha, criar um atendente de teste e desativá-lo no fim;
  - nunca escrever senha em relatório.

## Foco da revisão

1. **Desconto:** o total do pedido gravado precisa bater com o total que a vitrine mostrou, para as mesmas datas, com e sem desconto. Pedidos antigos não podem mudar de valor.
2. **Extras da devolução:** precisam usar as regras gravadas no pedido no momento do pedido, e não as regras atuais da locadora. Se o dono mudar a regra depois, o cliente não pode ser cobrado pela regra nova.
3. **Pagamento e relatório:** só da própria locadora (isolamento), e o relatório só para o dono.
4. **Contrato:** os campos novos aparecem no contrato e no editor, e os `CAMPOS` do back e do front continuam idênticos.
5. **Troca de senha da equipe:** exige a senha atual e respeita o limite de 72 bytes. Ela encerra as outras sessões, mas mantém a atual com o token novo.

---

### Task 1: Minha conta da equipe (back e front)
- **Requisitos:** decisão 1.
- **Rota:** `PUT /api/locadora/conta/senha` com `{senhaAtual, senhaNova}` devolve `{token}`. Senha atual errada dá 400 "Senha atual incorreta".
- **Front:**
  - tela `equipe/MinhaConta.jsx`, com nome, e-mail (só leitura) e o formulário de troca;
  - item "Minha conta" no menu para os dois papéis;
  - grava o token novo na sessão.
- **Testes:** troca certa, senha atual errada, 73 bytes, o token antigo morre e o novo vale.
- **Commit:** `feat: minha conta da equipe com troca de senha`

### Task 2: Regras claras do aluguel (back e front)
- **Requisitos:** decisão 2.
- **Migração V10:** `locadoras.regra_combustivel varchar(20) NOT NULL DEFAULT 'MESMO_NIVEL'`, `km_livre boolean NOT NULL DEFAULT true`, `km_limite_dia integer`, `valor_km_excedente numeric(10,2)`, `franquia_seguro numeric(10,2)` e `taxa_atraso_hora numeric(10,2)`.
- **Retrato no pedido:** as mesmas regras são copiadas para o pedido no momento em que ele é criado, nas colunas `pedidos_aluguel.regra_combustivel`, `km_limite_dia`, `valor_km_excedente`, `franquia_seguro` e `taxa_atraso_hora`, todas aceitando nulo. Isso serve ao foco 2. Pedidos antigos ficam com nulo, e nulo quer dizer "sem regra".
- **Onde aparecem:**
  - as configurações (request, response e tela) ganham uma seção "Regras do aluguel";
  - a vitrine pública devolve as regras da locadora;
  - a página do carro e a revisão mostram a caixa;
  - o contrato ganha os 4 campos e uma cláusula no padrão.
- **Frases:** uma função pura `frasesDasRegras(regras)` no front, com teste, e o equivalente no back para o contrato.
- **Testes:** validação (limite de 50 a 2000; valores ≥ 0), retrato no pedido, frases e `CAMPOS` idênticos.
- **Commit:** `feat: regras claras do aluguel`

### Task 3: Desconto por período (back e front)
- **Requisitos:** decisão 3.
- **Migração V11:**
  - `locadoras.desconto_semana_pct integer` e `desconto_mes_pct integer`, aceitando nulo;
  - `pedidos_aluguel.desconto_pct integer NOT NULL DEFAULT 0` e `valor_desconto numeric(10,2) NOT NULL DEFAULT 0`.
- **Cálculo:** `RegrasAluguel.valorTotal(valorDiaria, diarias, descontoSemanaPct, descontoMesPct)` devolve um record `Preco(subtotal, descontoPct, valorDesconto, total)`. A vitrine (`VitrineService`) e o pedido (`DisponibilidadeService`) usam a mesma função. As respostas da vitrine e do pedido ganham `descontoPct` e `valorDesconto`.
- **Front:** a linha de desconto aparece no resumo (`utils/pedido.js` `linhasDoResumo`, `textoDisponibilidade`), na revisão, em Meus aluguéis e no cartão da equipe.
- **Testes:**
  - 6 diárias sem desconto;
  - 7 diárias com o desconto da semana;
  - 30 diárias com o maior;
  - arredondamento;
  - o pedido grava o mesmo total da vitrine;
  - o pedido antigo não muda.
- **Commit:** `feat: desconto por período longo`

### Task 4: Pagamento e comprovante (back e front)
- **Requisitos:** decisões 4 e 5.
- **Migração V12:** `pedidos_aluguel.situacao_pagamento varchar(20) NOT NULL DEFAULT 'A_COMBINAR'`, `pago_em timestamp` e `locadoras.chave_pix varchar(120)`.
- **Rota:** `PATCH /api/locadora/pedidos/{id}/pagamento` com `{pago: boolean}`, para os dois papéis.
- **Respostas:** o `PedidoResponse` ganha `situacaoPagamento`, `pagoEm` e `chavePix` (esta só para o cliente, com pedido APROVADO e não pago).
- **Front:**
  - etiqueta "Pago" ou "Pagamento a combinar" e o botão na equipe;
  - a caixa Pix com "Copiar chave" (`navigator.clipboard`, com aviso "Chave copiada") para o cliente;
  - a página do comprovante, com `@media print`.
- **Testes:** isolamento, marcar e desmarcar, a chave só aparece quando deve, e as funções puras do comprovante.
- **Commit:** `feat: pagamento a combinar ou pago, Pix e comprovante do pedido`

### Task 5: Km, combustível e extras na retirada e na devolução (back e front)
- **Requisitos:** decisão 6.
- **Migração V13:** `pedidos_aluguel.km_retirada integer`, `km_devolucao integer`, `combustivel_retirada varchar(20)`, `combustivel_devolucao varchar(20)`, `km_excedente integer`, `valor_km_extra numeric(10,2)`, `horas_atraso integer`, `valor_atraso numeric(10,2)` e `valor_extras numeric(10,2) NOT NULL DEFAULT 0`.
- **Requests:** a retirada passa a aceitar `{km, combustivel}` opcionais, e a devolução passa a aceitar `{devolucaoReal, km, combustivel}`.
- **Validação:** o km da devolução precisa ser ≥ o km da retirada; se não for, aparece "O km da devolução não pode ser menor que o da retirada".
- **Cálculo:** os extras são calculados com as regras gravadas no pedido (Task 2) e ficam num único lugar, testado.
- **Front:** os campos nos diálogos de retirada e devolução e o resumo dos extras no cartão. O cliente vê os extras em Meus aluguéis e no comprovante.
- **Testes:**
  - km excedente;
  - sem limite;
  - atraso arredondado para cima;
  - atraso zero;
  - regra atual diferente da gravada (usa a gravada);
  - km menor dá 400;
  - fluxo sem km continua igual.
- **Commit:** `feat: km, combustível e extras na retirada e devolução`

### Task 6: Relatório do mês (back e front)
- **Requisitos:** decisão 7.
- **Rota:** `GET /api/locadora/relatorio?ano=&mes=`, só para o DONO. Devolve `{faturamento, alugueis, ocupacao: [{automovelId, carro, numeroFrota, diasAlugados, percentual}]}`.
- **Front:**
  - tela `equipe/Relatorio.jsx` com seletor de mês;
  - números grandes no topo;
  - lista de ocupação com barra de porcentagem acessível (texto do % visível);
  - menu "Relatório" só para o dono.
- **Testes:**
  - faturamento com extras;
  - pedido que cruza o mês conta só os dias do mês;
  - isolamento;
  - ATENDENTE recebe 403;
  - sem N+1 (no máximo 3 consultas).
- **Commit:** `feat: relatório do mês para o dono`

### Task 7: Documentação
- **README:** funcionalidades e rotas novas, migrações até V13.
- **Backlog:** marcar o que foi feito e registrar os minors adiados deste plano. Acrescentar as decisões desta leva que o dono pode querer mudar, como "decisão do dono para revisar": valores padrão das regras, desconto só para pedidos novos e combustível sem cobrança automática.
- **Commit:** `docs: segunda leva de melhorias`
