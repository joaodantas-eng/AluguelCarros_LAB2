# Etapa 1 — Base multi-locadora (desenho)

Data: 24/11/2026 · Status: rascunho para aprovação

## Por que

O AlugaCar deixa de ser um trabalho de faculdade com uma locadora e um banco e vira uma base que várias locadoras usam, cada uma com sua vitrine. Tudo o que vem depois (vitrine nova, agenda da frota, vistoria, avisos) depende de quatro coisas que o sistema ainda não tem:

1. saber **de qual locadora** é cada carro, funcionário, cliente e pedido;
2. **preço por diária** e cálculo do total;
3. **disponibilidade por datas**, respeitando o intervalo entre aluguéis de cada locadora;
4. um login de verdade (**JWT**) e um banco versionado (**Flyway**).

Contexto de produto completo em `PRODUCT.md`. Telas de referência: `docs/wireframes-vitrine.html` e `docs/mockups/vitrine-chaveiro.html`.

## Objetivos

- Uma instalação, várias locadoras, dados isolados: um funcionário nunca vê nem altera dados de outra locadora.
- Vitrine pública (sem login) por locadora, identificada por um `slug` (ex.: `estrela`).
- Cada carro tem categoria, diária, e a lista de documentos que a locadora exige para alugá-lo.
- A API responde "este carro está livre de X a Y?" e "quando fica livre?", já contando o intervalo da locadora.
- O pedido guarda o valor total calculado no momento em que foi feito.
- Login por JWT; o front não guarda mais a senha.
- Esquema do banco criado e evoluído só por migrations Flyway; `ddl-auto` passa a `validate`.
- Testes automatizados cobrindo as regras de negócio.

## Fora desta etapa (vem depois)

- O botão "Enviar documentos pelo WhatsApp" na tela (etapa 2). Nesta etapa o carro só **declara** quais documentos exige e a locadora tem o número de WhatsApp.
- Telas novas do front (vitrine, agenda da frota, painel do dia). O front desta etapa só se adapta ao JWT e aos campos novos para continuar funcionando.
- Pagamentos, preços por temporada, vistoria, contrato em PDF, WhatsApp.
- Painel de administração da plataforma (criar locadoras pela interface). Nesta etapa locadoras são criadas por migration de dados/seed.

## Anti-objetivos (seria falha mesmo funcionando)

- Guardar arquivo, foto ou número de documento do cliente (CNH, comprovantes). Documentos vão só pelo WhatsApp da locadora; o sistema guarda apenas nome, CPF e celular (LGPD, ver `PRODUCT.md`).

- Um endpoint de locadora que esqueça de filtrar por locadora e vaze dados de outra.
- Disponibilidade calculada só no front (o back-end precisa recusar o pedido conflitante).
- Senha ou token guardado de forma que o front mande a senha em toda requisição.

## Modelo de dados novo

**Sai:** `ContratoCredito`, `TipoAgente`, `TipoProprietario`, `Automovel.proprietario`, `Automovel.matricula`, `Rendimento` e os campos `rg`, `endereco`, `profissao` do cliente (o cadastro passa a ser o mínimo do mockup). `Agente` é substituído por `Funcionario`.

**Locadora** (nova)
- `id`, `nome`, `slug` (único, usado na URL da vitrine), `cnpj` (único), `corPrincipal` (hex, ex. `#1A5FD0`), `logoUrl` (opcional), `endereco` (de retirada), `telefone`, `whatsapp` (número que recebe os documentos dos clientes), `intervaloEntreAlugueisDias` (inteiro ≥ 0, padrão 1), `ativa`.

**Usuario** (abstrata, herança JOINED, como hoje)
- `id`, `nome`, `senha` (BCrypt), `locadora` (obrigatória — todo usuário pertence a uma locadora).
- **Cliente**: `cpf`, `celular`. CPF é único **dentro da locadora** (`UNIQUE(locadora_id, cpf)`); o mesmo CPF pode ter conta em outra locadora. O login do cliente é o CPF.
- **Funcionario**: `email` (único na plataforma, é o login), `papel` = `DONO` ou `ATENDENTE`.

**Automovel**
- `id`, `locadora`, `marca`, `modelo`, `ano`, `cor`, `placa` (única dentro da locadora), `numeroFrota` (o "Nº 07" do chaveiro, único dentro da locadora), `categoria` (`HATCH`, `SEDA`, `SUV`), `cambio` (`MANUAL`, `AUTOMATICO`), `lugares`, `malas`, `valorDiaria` (`numeric(10,2)`), `ativo` (anúncio visível na vitrine), `documentosExigidos` (conjunto de `CNH`, `COMPROVANTE_RESIDENCIA`, `COMPROVANTE_RENDA`, `CAUCAO`, `OUTRO`), `observacaoDocumentos` (texto livre, ex. "caução de R$ 500").
- A placa nunca sai na vitrine pública (só para funcionários).

**PedidoAluguel**
- `id`, `locadora`, `cliente`, `automovel`, `retirada` e `devolucao` (data e hora, `LocalDateTime`), `observacao`, `status`, `criadoEm`, `avaliadoPor` (Funcionario), `parecer`, `valorDiaria` e `quantidadeDiarias` e `valorTotal` (congelados no momento do pedido).
- Status: `EM_ANALISE → APROVADO → RETIRADO → DEVOLVIDO`; `EM_ANALISE → REPROVADO`; `EM_ANALISE → CANCELADO` (cliente) ; `APROVADO → CANCELADO` (locadora). `CONTRATADO` sai; o `Contrato` atual vira o registro da retirada nas etapas seguintes e, nesta etapa, é removido.

## Regras

- **Diárias:** `quantidadeDiarias = teto(horas entre retirada e devolução / 24)`, mínimo 1. Total = diárias × diária do carro. Devolução precisa ser depois da retirada; retirada não pode ser no passado.
- **Disponibilidade:** um carro está ocupado no intervalo `[retirada, devolução + intervalo da locadora)` de todo pedido com status `EM_ANALISE`, `APROVADO` ou `RETIRADO`. Um pedido novo (ou alterado) que cruze esse intervalo é recusado com `{ "mensagem": "Este carro não está livre nessas datas. Livre a partir de 17/12." }`. "Livre a partir de" = maior `devolução + intervalo` entre os pedidos que conflitam.
- A checagem roda dentro de uma transação com trava no carro (`SELECT ... FOR UPDATE` na linha do automóvel), para dois pedidos simultâneos não pegarem o mesmo período.
- Carro com `ativo = false` não aparece na vitrine e não aceita pedido.
- As regras atuais continuam: cliente só altera/cancela em `EM_ANALISE`; locadora só avalia `EM_ANALISE`; carro com pedidos não é excluído (vira `ativo = false`); senha com 6+ caracteres; erros no formato `{ "mensagem": "..." }`.

## Isolamento entre locadoras

- O JWT de quem está logado carrega `usuarioId`, `locadoraId` e `perfil` (`CLIENTE`, `DONO`, `ATENDENTE`).
- Toda consulta das rotas logadas filtra pela `locadoraId` do token, sempre no **service**, com métodos de repositório que recebem a locadora (`findByIdAndLocadoraId` etc.). Um id de outra locadora responde 404, nunca 403 (não revela que existe).
- Um teste de integração por recurso tenta ler/alterar dado de outra locadora e espera 404.

## API (nova forma das rotas)

Públicas (sem login), sempre com o slug da locadora:
- `GET /api/l/{slug}` → nome, cor, logo, endereço, intervalo (para pintar a vitrine).
- `GET /api/l/{slug}/automoveis?categoria=&retirada=&devolucao=&busca=` → carros ativos, com diária, total para as datas e `livre` / `livreAPartirDe`.
- `GET /api/l/{slug}/automoveis/{id}?retirada=&devolucao=` → detalhe com documentos exigidos.
- `POST /api/l/{slug}/clientes` → cadastro (nome, CPF, celular, senha).
- `POST /api/l/{slug}/login` → cliente entra com CPF e senha, recebe o token.

Funcionário:
- `POST /api/equipe/login` → e-mail e senha, recebe o token.

Logadas (locadora vem do token):
- Cliente: `/api/cliente/pedidos` (criar, listar, alterar, cancelar), `/api/cliente/perfil`.
- Funcionário: `/api/locadora/automoveis` (CRUD), `/api/locadora/pedidos` (listar com filtro por status, paginado; avaliar; marcar retirado/devolvido; cancelar aprovado), `/api/locadora/configuracoes` (só `DONO`: nome, cor, logo, endereço, telefone, WhatsApp, intervalo).

Listas paginadas com `page` e `size` (padrão 20).

## JWT

- Biblioteca: suporte nativo do Spring Security (OAuth2 Resource Server com chave HMAC), sem dependência extra de terceiros.
- Token de acesso com validade de 12 horas; sem refresh token nesta etapa (o usuário entra de novo).
- Segredo em `JWT_SECRET` no `.env`.
- O front guarda o token em `localStorage` e manda `Authorization: Bearer ...`; ao receber 401, volta para o login.

## Banco e migrations

- Flyway com `V1__esquema_inicial.sql` descrevendo o esquema novo inteiro, e `V2__dados_exemplo.sql` com a Locadora Estrela (exemplo fictício), um dono, um atendente e uns 8 carros nas 3 categorias.
- `spring.jpa.hibernate.ddl-auto=validate`.
- Como o esquema muda muito (sai banco, crédito, rendimentos), o banco atual do Supabase é **recriado do zero**; os dados existentes hoje são de teste.

## Testes

- Docker não está disponível na máquina, então: testes de unidade puros para as regras (diárias, conflito de datas com intervalo, "livre a partir de"), e testes de integração com Spring Boot Test + H2 em modo PostgreSQL rodando as mesmas migrations Flyway.
- Cobertura mínima: regras de disponibilidade, criação de pedido com conflito, isolamento entre locadoras por recurso, login JWT (token válido, inválido, expirado), permissões DONO × ATENDENTE × CLIENTE.

## Front-end nesta etapa

Só o necessário para não quebrar: `services/api.js` passa a guardar o token e mandar `Bearer`; telas atuais de login, pedidos e agente se ajustam aos campos novos (datas com hora, valor total). As telas novas do mockup ficam para a etapa 2.

## Decisões que tomei (pode contestar)

- Login do cliente pelo CPF (o mockup só tem nome, CPF, celular e senha).
- Pedido em análise já segura o carro (primeiro a pedir garante a vez); se a locadora reprovar, o período libera.
- Categorias fixas (Hatch, Sedã, SUV), porque as cores do sistema visual dependem delas. Dá para acrescentar outras depois.
- Datas com hora e diária contada em blocos de 24 horas.
- Carro com pedidos é desativado em vez de excluído.
- H2 nos testes por falta de Docker.

- **Como o front sabe a locadora:** as rotas do cliente ganham o slug já nesta etapa (`/l/:slug/entrar`, `/l/:slug/cadastro`, `/l/:slug/pedidos`), e a equipe entra por `/equipe/entrar`. O token guarda o slug, e o 401 manda de volta para o login certo (do cliente daquela locadora ou da equipe). `/` redireciona para `/l/estrela` só no ambiente de desenvolvimento.
- **Atraso e devolução antecipada:** um pedido `RETIRADO` segura o carro **sem data de fim** até ser marcado `DEVOLVIDO` (carro que não voltou não está livre). Ao marcar `DEVOLVIDO`, a locadora informa a data e hora reais, e o intervalo passa a contar a partir delas. Se um atraso cruzar com um pedido futuro já aprovado, o sistema não cancela nada sozinho; isso aparece como alerta no painel da locadora (etapa 3).
- **Intervalo em dias de calendário:** o carro fica livre a partir das 00:00 do dia `data da devolução + intervalo`. Devolução 15/12 (qualquer hora) com intervalo 2 → livre a partir de 17/12, 00:00. A mensagem "Livre a partir de 17/12" fica exata.
- **Fuso horário:** todo "agora" e toda data são em `America/Sao_Paulo` (fixo nesta etapa; por locadora fica para depois).
- **`Locadora.ativa = false`:** a vitrine e as rotas `/api/l/{slug}/**` respondem 404, e ninguém da locadora consegue entrar. Tokens já emitidos são recusados porque o filtro de autenticação confere a locadora a cada requisição (com cache curto em memória).
- **Tela de clientes da equipe:** a tela atual (feita em volta dos rendimentos) é trocada por uma lista simples de clientes da locadora (nome, CPF, celular, quantidade de pedidos), com `GET /api/locadora/clientes` paginado e teste de isolamento. O `PedidoResponse` para a equipe inclui o celular do cliente.
- **Dados de exemplo só em desenvolvimento:** a Locadora Estrela e seus usuários ficam em `db/dev` (perfil `dev`), fora das migrations que rodam em produção. Em produção, a primeira locadora é criada por uma migration de dados própria quando houver um cliente real.

## Respostas do dono do produto (24/11/2026)

- **Permissões:** o `ATENDENTE` avalia pedidos, marca retirada e devolução, cadastra e edita carros (exceto o valor da diária) e cancela pedidos aprovados. Só o `DONO` muda o valor da diária, as configurações da loja e a equipe. O `CLIENTE` só acessa as próprias coisas.
- **Banco do Supabase:** pode apagar as tabelas atuais do sistema e recriar do zero pelo Flyway. Apagar só as tabelas do sistema (`usuarios`, `clientes`, `agentes`, `cliente_rendimentos`, `automoveis`, `pedidos_aluguel`, `contratos`, `contratos_credito`), nada mais do schema `public`.

## Para o construtor decidir

Estrutura de pacotes, nomes de DTOs, mensagens exatas de erro além das citadas, formato de paginação no JSON (seguindo o padrão do Spring Data).
