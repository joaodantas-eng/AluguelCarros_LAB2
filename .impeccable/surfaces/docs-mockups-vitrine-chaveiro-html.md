---
version: 1
slug: "docs-mockups-vitrine-chaveiro-html"
primary_target: "docs/mockups/vitrine-chaveiro.html"
related_targets: []
---

# Vitrine do cliente (mockups)

Scope: as 4 telas do fluxo do cliente no celular (390px): início da locadora, carros da categoria, página do carro, revisar e enviar pedido. Mode: Operate (a pessoa conclui a tarefa de alugar). Estrutura vem dos wireframes aprovados em docs/wireframes-vitrine.html.

Audience/job: cliente leigo de uma locadora, no celular, escolhendo categoria → carro → datas → pedido. Pagamento por fora. Conteúdo é exemplo (Locadora Estrela, fictícia).

Constraints: a cor da locadora (--brand) é configurável por locadora; as cores de categoria são do sistema. Nada depende só de cor.

## Direction contract

THESIS: Cada carro é um chaveiro da locadora: categoria é a cor da etiqueta, o número da frota é o número gravado, e fazer o pedido é "pegar a chave". Recusa a loja genérica de cartões cinza com um botão de cor.

OWN-WORLD: Fundo azul-acinzentado claro #EEF1F5, tinta #15191F. Topo sólido na cor da locadora (--brand, padrão #1A5FD0). Três cores de etiqueta fixas: Hatch laranja #B85000, Sedã violeta #7A3FE0, SUV verde #08754F. Etiquetas com cantos de 18px, furo de chaveiro no canto superior esquerdo e número "Nº 07" gravado. Sora em toda a interface, algarismos tabulares.

STORY: A pessoa vê categorias como chaveiros coloridos, entende o preço por dia e o total das datas, confirma que o carro está livre e envia o pedido sabendo que não paga nada agora.

FIRST VIEWPORT: Topo na cor da locadora com nome, "Entrar", título e as duas datas; logo abaixo a busca; grade 2×2 de chaveiros de categoria grandes com preço "desde"; no rodapé, fixo, o porta-chaves ("Sua chave") com o botão principal.

FORM: Chaveiro da locadora, posição 1 da minha lista (IMPECCABLE'S PICK escolhido pela pessoa na rodada 2). seed:b4b5f66780e91559. Movimento assinatura: ao escolher, a etiqueta balança presa pelo furo (rotação amortecida) e "pendura" no porta-chaves do rodapé.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
