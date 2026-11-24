# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

- **Cliente da locadora (principal):** pessoa comum, sem familiaridade com tecnologia, que quer alugar um carro (por exemplo, para um fim de semana ou uma viagem). Usa principalmente o celular. Quer saber rápido: que carro serve para mim, quanto custa por dia, quanto dá no total, e se está livre nas minhas datas.
- **Funcionário da locadora:** avalia pedidos, cadastra carros, marca pagamento como recebido. Usa o painel interno.

## Product Purpose

AlugaCar é uma base (white-label) de site de aluguel de carros para várias locadoras. Cada locadora tem sua própria vitrine, com sua marca, e o cliente escolhe categoria → carro → datas → envia o pedido. Sucesso: uma pessoa leiga consegue fazer o pedido sozinha, sem ajuda, pelo celular.

## Positioning

Uma plataforma, várias locadoras: a mesma base, personalizada por configuração (logo, cores, nome, textos, regras), sem cópia de código por cliente. Para o cliente final, o site é da locadora; ele não precisa saber que existe uma plataforma por trás.

## Operating Context

- Fluxo do cliente: vitrine pública (sem login) → categoria (Hatch, Sedã, SUV, todos) → lista de carros com diária e total para as datas → página do carro → revisar e enviar pedido (cadastro mínimo: nome, CPF, celular, senha).
- Cada locadora cadastra a própria frota e define um **intervalo entre aluguéis** (em dias, para limpeza/revisão). Disponibilidade = sem pedido ativo sobreposto às datas pedidas, contando esse intervalo após cada devolução. Ex.: devolução dia 15, intervalo de 2 dias → "disponível a partir de 17". O cliente vê essa data quando o carro está ocupado.
- **Documentos pelo WhatsApp, nunca pelo site:** cada locadora escolhe, no anúncio de cada carro, quais documentos exige (ex.: CNH, comprovante de residência, caução). O site só mostra essa lista. Depois de enviar o pedido, o cliente toca em "Enviar documentos pelo WhatsApp", que abre a conversa com a locadora com uma mensagem pronta (nome e número do pedido), e manda os arquivos lá. A locadora confere e aprova ou recusa o aluguel antes da retirada. Nenhum arquivo de documento passa pelo site ou fica salvo no sistema (LGPD).
- Pagamento fica fora do sistema: a locadora combina com o cliente na retirada. O sistema só registra o status (ex.: aguardando pagamento → pago), marcado manualmente.
- O pedido passa por análise da locadora (status `EM_ANALISE` → aprovado/reprovado → contrato).

## Capabilities and Constraints

- Back-end: Java 25, Spring Boot 4, PostgreSQL (Supabase). Front-end: React 19, Vite, React Router, CSS puro.
- Multi-locadora: uma instalação, dados separados por locadora; cada cliente tem uma conta por locadora.
- Sem banco/financiamento: a parte de crédito sai do produto.
- Ainda não implementado (decidido, a fazer): preço por diária, checagem de disponibilidade por datas, JWT, Flyway, entidade Locadora com tema configurável.
- Wireframes aprovados das 4 telas do cliente: `docs/wireframes-vitrine.html`.

## Brand Commitments

- Nenhuma cor ou identidade é obrigatória: a paleta preto/vermelho do protótipo da faculdade pode ser substituída.
- O tema visual precisa ser personalizável por locadora (no mínimo logo, nome e cor principal), então o sistema visual deve funcionar com cores de marca diferentes.

## Evidence on Hand

- Ainda não existe locadora real. Mockups usam uma locadora fictícia, marcada como exemplo; não inventar avaliações, clientes, números de frota reais ou depoimentos.
- Não há fotos reais dos carros.

## Product Principles

1. Simples para quem é leigo: linguagem do dia a dia, poucos passos, poucas opções por tela.
2. O preço sempre à vista: diária e total para as datas escolhidas, sem surpresa no fim.
3. Ver antes de se cadastrar: a vitrine é pública, o cadastro só acontece na hora do pedido.
4. Uma base, várias marcas: tudo que muda entre locadoras é configuração, nunca código.
5. Guardar o mínimo de dados pessoais (LGPD): o sistema só guarda o que precisa para o aluguel acontecer (nome, CPF, celular). Documentos, fotos de documentos e dados financeiros nunca são armazenados; o que for sensível vai direto para a locadora pelo WhatsApp.

## Accessibility & Inclusion

Público leigo e variado (inclusive pessoas mais velhas): texto legível no celular, alvos de toque grandes, contraste adequado, nada que dependa só de cor.
