---
name: AlugaCar
description: Vitrine white-label de aluguel de carros em que cada carro é um chaveiro da locadora.
colors:
  brand: "#1A5FD0"
  brand-deep: "#154DAA"
  brand-soft: "#DCE8FD"
  on-brand: "#FFFFFF"
  on-brand-2: "#E3ECFF"
  hatch: "#B85000"
  hatch-soft: "#FFEBD6"
  seda: "#7A3FE0"
  seda-soft: "#EDE4FC"
  suv: "#08754F"
  suv-soft: "#D9F2E8"
  ground: "#EEF1F5"
  paper: "#FFFFFF"
  ink: "#15191F"
  ink-2: "#4D5663"
  ink-3: "#6B7482"
  line: "#D9DFE7"
  ok: "#08754F"
  warn: "#9A5B00"
typography:
  display:
    fontFamily: "Sora, system-ui, sans-serif"
    fontSize: "27px"
    fontWeight: 800
    lineHeight: "33px"
    letterSpacing: "-0.02em"
    fontFeature: "tnum"
  headline:
    fontFamily: "Sora, system-ui, sans-serif"
    fontSize: "26px"
    fontWeight: 800
    lineHeight: "30px"
    letterSpacing: "-0.02em"
    fontFeature: "tnum"
  title:
    fontFamily: "Sora, system-ui, sans-serif"
    fontSize: "20px"
    fontWeight: 800
    letterSpacing: "-0.01em"
    fontFeature: "tnum"
  section:
    fontFamily: "Sora, system-ui, sans-serif"
    fontSize: "18px"
    fontWeight: 800
    letterSpacing: "-0.01em"
  body:
    fontFamily: "Sora, system-ui, sans-serif"
    fontSize: "15px"
    fontWeight: 400
    fontFeature: "tnum"
  body-sm:
    fontFamily: "Sora, system-ui, sans-serif"
    fontSize: "14px"
    fontWeight: 400
    lineHeight: "20px"
  label:
    fontFamily: "Sora, system-ui, sans-serif"
    fontSize: "13px"
    fontWeight: 600
  caption:
    fontFamily: "Sora, system-ui, sans-serif"
    fontSize: "12px"
    fontWeight: 600
    fontFeature: "tnum"
rounded:
  sm: "8px"
  md: "12px"
  btn: "14px"
  tag: "18px"
  holder: "20px"
  top: "24px"
  pill: "999px"
spacing:
  xs: "6px"
  sm: "8px"
  md: "12px"
  lg: "16px"
  xl: "24px"
components:
  button-primary:
    backgroundColor: "{colors.brand}"
    textColor: "{colors.on-brand}"
    typography: "{typography.body}"
    rounded: "{rounded.btn}"
    padding: "0 18px"
    height: "48px"
  button-primary-hover:
    backgroundColor: "{colors.brand-deep}"
    textColor: "{colors.on-brand}"
  button-primary-disabled:
    backgroundColor: "{colors.line}"
    textColor: "{colors.ink-3}"
  button-ghost-on-brand:
    textColor: "{colors.on-brand}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.pill}"
    padding: "8px 14px"
  key-tag-hatch:
    backgroundColor: "{colors.hatch}"
    textColor: "{colors.on-brand}"
    rounded: "{rounded.tag}"
    padding: "40px 14px 14px"
  key-tag-seda:
    backgroundColor: "{colors.seda}"
    textColor: "{colors.on-brand}"
    rounded: "{rounded.tag}"
    padding: "40px 14px 14px"
  key-tag-suv:
    backgroundColor: "{colors.suv}"
    textColor: "{colors.on-brand}"
    rounded: "{rounded.tag}"
    padding: "40px 14px 14px"
  key-tag-all:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.on-brand}"
    rounded: "{rounded.tag}"
    padding: "40px 14px 14px"
  fleet-number:
    textColor: "{colors.on-brand}"
    typography: "{typography.caption}"
    rounded: "{rounded.sm}"
    padding: "0 10px 0 6px"
    height: "24px"
  chip:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.md}"
    padding: "0 14px 0 10px"
    height: "38px"
  chip-selected-suv:
    backgroundColor: "{colors.suv}"
    textColor: "{colors.on-brand}"
  input-field:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    typography: "{typography.body}"
    rounded: "{rounded.md}"
    padding: "0 14px"
    height: "50px"
  search:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    typography: "{typography.body}"
    rounded: "{rounded.md}"
    padding: "0 14px"
    height: "52px"
  car-card:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    rounded: "{rounded.tag}"
    padding: "12px 14px 14px"
  key-holder:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    rounded: "{rounded.holder}"
    padding: "10px 10px 10px 14px"
  top-bar:
    backgroundColor: "{colors.brand}"
    textColor: "{colors.on-brand}"
    rounded: "{rounded.top}"
    padding: "14px 18px 22px"
  note:
    backgroundColor: "{colors.brand-soft}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
    padding: "14px"
---

# Design System: AlugaCar

## Overview

**Creative North Star: "O Chaveiro da Locadora"**

Cada carro é um chaveiro pendurado no balcão da locadora. A categoria é a cor da etiqueta, o número da frota é o número gravado nela ("Nº 07"), e fazer o pedido é pegar a chave. A interface é de celular, densa mas calma: fundo azul-acinzentado claro, papel branco para conteúdo, um topo sólido na cor da locadora e etiquetas coloridas que são o único elemento "objeto" da tela. Tudo o mais é plano e quieto para que as etiquetas e os preços falem.

O sistema tem duas camadas de cor com donos diferentes. A cor da locadora (`--brand`) é configuração de cada cliente da plataforma e veste o topo, o botão principal, o foco e os links. As cores de categoria (Hatch, Sedã, SUV) são do sistema, iguais em todas as locadoras, e só aparecem em etiquetas, chips, números de frota e nas faixas das imagens dos carros. Uma nunca toma o lugar da outra.

O preço é tipografia de primeira classe: Sora em peso 800 com algarismos tabulares, sempre "por dia" ao lado do total das datas. O público é leigo e inclui pessoas mais velhas, então nada depende só de cor: toda etiqueta tem nome escrito, todo status tem ícone e texto.

**Key Characteristics:**
- Etiqueta de chaveiro (cantos de 18px e um furo no canto superior esquerdo, sem argola) como assinatura reutilizável.
- Topo sólido na cor da locadora com cantos inferiores de 24px; o resto da tela é fundo `ground` e superfícies `paper`.
- Três cores de categoria fixas, cada uma com um par "soft" para faixas de imagem.
- Sora em toda a interface, algarismos tabulares, pesos altos (700/800) para preços e títulos.
- Porta-chaves fixo no rodapé que assume a cor da etiqueta escolhida.
- Movimento único e físico: a etiqueta balança presa pelo furo.

## Colors

Uma paleta de balcão: neutros frios e limpos, uma cor de marca trocável por locadora e três cores de etiqueta saturadas e fixas.

### Primary
- **Azul da Locadora** (`brand`, padrão): topo da vitrine, barra das telas internas, botão principal, anel de foco, links, aba ativa, ícone do aviso. É o valor padrão de uma configuração por locadora; a locadora escolhe uma de seis cores (enum `CorLocadora`) e o front aplica as variáveis de CSS. Além do Azul: **Vermelho** (`#C8102E`, deep `#9E0C24`, soft `#FADDE2`, on-brand-2 `#FFE6EA`), **Petróleo** (`#0F5E66`, deep `#0A474D`, soft `#D6ECEE`, on-brand-2 `#DDF0F2`), **Verde** (`#1B7A3E`, deep `#14602F`, soft `#D8EFE0`, on-brand-2 `#E0F3E6`), **Roxo** (`#6B3FC4`, deep `#5530A0`, soft `#E7DDFA`, on-brand-2 `#EDE5FB`) e **Grafite** (`#3A4350`, deep `#2A313B`, soft `#E0E4EA`, on-brand-2 `#E8EBF0`).
- **Azul Profundo** (`brand-deep`): hover do botão principal. Cada locadora fornece o seu.
- **Azul Névoa** (`brand-soft`): fundo do aviso "Você ainda não paga nada" e halo de foco de campos.
- **Branco sobre Marca** (`on-brand`) e **Névoa sobre Marca** (`on-brand-2`): texto e texto secundário dentro do topo.

### Secondary (cores de etiqueta, do sistema)
- **Laranja Hatch** (`hatch`) com **Pêssego** (`hatch-soft`): etiqueta, chip e número de frota de Hatch; o soft é a faixa atrás da imagem do carro.
- **Violeta Sedã** (`seda`) com **Lavanda** (`seda-soft`): o mesmo papel para Sedã.
- **Verde SUV** (`suv`) com **Hortelã** (`suv-soft`): o mesmo papel para SUV.
- A etiqueta "Ver todos" e o chip "Automático" usam **Tinta** (`ink`) como quarta cor neutra de etiqueta.

### Neutral
- **Balcão** (`ground`): fundo de todas as telas; também a cor do furo da etiqueta, que "mostra" o fundo através dela.
- **Papel** (`paper`): cartões, lista, campos, porta-chaves, barra de compra, barra de abas.
- **Tinta** (`ink`): texto principal e etiqueta neutra.
- **Tinta 2** (`ink-2`): texto secundário (metadados, "por dia", dicas).
- **Tinta 3** (`ink-3`): placeholder e texto de botão desabilitado; usar só sobre `paper` (4.7:1), nunca sobre `ground` (4.2:1).
- **Fio** (`line`): bordas de 1px a 1.5px, divisores, fundo de botão desabilitado.

### Status
- **Livre** (`ok`): "Livre nas suas datas", ícones de incluído. Tem o mesmo valor de `suv`; por isso aparece sempre com ícone de check e texto.
- **Ocupado** (`warn`): "Alugado nessas datas", sempre com ícone de relógio e a data "Livre a partir de".

### Named Rules
**The Dois Donos Rule.** `brand` é da locadora; `hatch`, `seda` e `suv` são do sistema. A cor da marca nunca pinta uma etiqueta de categoria, e uma cor de categoria nunca pinta um botão de ação.

**The Branco Garantido Rule.** Toda cor de marca configurada precisa manter texto branco (`on-brand`) a pelo menos 4.5:1 e `on-brand-2` a pelo menos 4.5:1 sobre ela, e fornecer `brand-deep` mais escuro para hover. Os três exemplos do build passam (azul 5.9:1, vermelho 5.9:1, petróleo 7.5:1). Uma cor clara de locadora deve ser escurecida antes de virar `brand`, não acompanhada de texto escuro.

**The Etiqueta Tem Nome Rule.** Uma cor de categoria nunca aparece sozinha: a etiqueta tem o nome escrito, o chip tem o rótulo, o número de frota diz "Nº 07 · SUV" quando está fora de contexto.

## Typography

**Display Font:** Sora (com system-ui, sans-serif)
**Body Font:** Sora
**Label/Mono Font:** Sora com `font-variant-numeric: tabular-nums` em todo o documento

**Character:** Uma única família geométrica e amigável, usada em pesos altos para preço e título e em 400 a 600 para leitura. Os algarismos tabulares fazem preços e datas alinharem em colunas como numa tabela de balcão.

### Hierarchy
- **Display** (800, 27px, 33px): o título do topo da vitrine ("Escolha seu carro e pegue a chave").
- **Headline** (800, 26px, 30px): nome do carro e diária na página do carro; total da barra de compra fica em 22px/800.
- **Title** (800, 20px): nome da categoria na etiqueta, título da barra interna, diária no cartão do carro. O total no chaveiro de revisão sobe para 24px.
- **Section** (800, 18px): títulos de seção ("Que tipo de carro você procura?", "Seus dados"); rótulos de bloco dentro de páginas usam 16px/800.
- **Body** (400 a 700, 15px): campos, busca, nomes na lista, botão.
- **Body-sm** (400 a 600, 14px, 20px): chips, aviso, linhas do chaveiro de revisão, itens incluídos.
- **Label** (600, 13px): rótulos de campo, especificações, "desde R$ X/dia", seletor de ordenação.
- **Caption** (600, 12px): número de frota, contagem "12 livres", "por dia", dicas, abas. É o piso; nada menor.

### Named Rules
**The Preço em Negrito Rule.** Todo valor em reais é peso 800 e vem acompanhado da unidade em texto menor e `ink-2` ("por dia", "total · 2 diárias"). Diária e total aparecem juntos sempre que há datas.

**The Piso de 12 Rule.** 12px é o menor tamanho da interface, e só para metadados curtos em peso 600.

## Layout

Celular primeiro, tela de 390px. Calha lateral de 16px para conteúdo (18px para títulos de seção e para o topo). Ritmo vertical em 12px entre cartões, 16px entre blocos e 24px antes de cada título de seção. Grade de categorias 2 por 2 com 12px de vão e etiquetas de no mínimo 120px de altura. Especificações em 3 colunas iguais, datas em 2 colunas iguais com 8px de vão.

O rodapé é fixo e empilha, de baixo para cima: barra de abas em `paper`, porta-chaves flutuando 12px das bordas, e um degradê de 18px de `ground` transparente para sólido que separa a rolagem. Na página do carro o porta-chaves dá lugar à barra de compra (total + botão). O conteúdo rolável reserva espaço inferior para que nada fique sob o rodapé.

Alvos de toque têm no mínimo 38px (chips), 40px (ícones) e 48px a 52px para ações e campos.

## Elevation & Depth

Quase plano. Superfícies se separam por cor (`paper` sobre `ground`) e por fio de 1px `line`, não por sombra. Sombra só aparece em três situações: objetos que flutuam sobre a rolagem (porta-chaves, botão voltar sobre a galeria), resposta a hover, e a etiqueta escolhida, que se levanta.

### Shadow Vocabulary
- **Flutuante** (`box-shadow: 0 6px 18px rgba(21,25,31,.10)`): porta-chaves, botão voltar na galeria, hover do cartão de carro.
- **Etiqueta em hover** (`box-shadow: 0 8px 20px rgba(21,25,31,.18)`): ponteiro sobre uma etiqueta de categoria.
- **Etiqueta escolhida** (`box-shadow: 0 10px 22px rgba(21,25,31,.22)` com `translateY(-3px)`): a etiqueta selecionada se levanta do quadro.
- **Furo** (`box-shadow: inset 0 1px 2px rgba(0,0,0,.25)`): profundidade do furo da etiqueta.

### Named Rules
**The Só a Chave Levanta Rule.** Em repouso, só o que flutua sobre a rolagem ou sobre uma imagem tem sombra (porta-chaves, voltar na galeria). Cartões, listas e campos são planos; nas etiquetas, a sombra é resposta a hover ou à escolha, não decoração.

## Shapes

Cantos generosos e consistentes, em uma escala curta: 8px para peças pequenas (número de frota, seletor), 12px para campos, chips, listas, datas e avisos, 14px para botões e argola do porta-chaves, 18px para etiquetas e cartões de carro (o cartão de carro é uma etiqueta grande), 20px para o porta-chaves, 24px nos cantos inferiores do topo, e pílula apenas para o botão fantasma sobre a marca e o contador de fotos.

A silhueta assinatura é a etiqueta: retângulo de 18px com um furo circular de 14px a 13px do topo e 14px da esquerda, preenchido com `ground`; não há argola desenhada, o furo sozinho diz "chaveiro". O número de frota repete a forma em miniatura com um anel vazado de 9px. Divisores internos de resumos (cartão de carro, chaveiro de revisão) são tracejados, como o picote de uma etiqueta.

## Components

### Buttons
Diretos e grandes, feitos para o polegar.
- **Shape:** cantos suaves (14px), altura 48px, peso 700 a 15px.
- **Primary:** fundo `brand`, texto `on-brand`, padding lateral 18px. Um por tela: "Ver SUVs", "Quero este carro", "Enviar pedido".
- **Hover / Active:** hover escurece para `brand-deep` em 150ms; ao tocar, encolhe para 98%.
- **Disabled:** fundo `line`, texto `ink-3`, cursor bloqueado. "Enviar pedido" fica assim até aceitar as regras.
- **Fantasma sobre a marca:** texto `on-brand`, borda 1.5px branca a 50%, pílula ("Entrar", "Mudar datas").
- **Ícone sobre a marca:** 40px, cantos de 12px, fundo preto a 18% sobre `brand` (voltar).

### Chips
- **Style:** `paper`, borda 1.5px `line`, cantos de 12px, 38px de altura, com bolinha de 10px na cor da categoria antes do rótulo.
- **State:** selecionado inverte: fundo na cor da categoria (ou `ink` para filtros neutros), texto e bolinha brancos, borda transparente.

### Cards / Containers
- **Cartão de carro:** `paper`, cantos de 18px, fio 1px `line`. Faixa de imagem de 80px no tom `-soft` da categoria com o número de frota no canto superior esquerdo; corpo com nome (17px/800) e diária (20px/800) em linha, depois divisor tracejado e linha de disponibilidade + total.
- **Carro ocupado:** sem faixa de imagem, nome em `ink-2` riscado (2px), diária em `ink-2`, status `warn` com ícone e "Livre a partir de".
- **Lista "Mais alugados":** `paper`, cantos de 12px, linhas separadas por fio, miniatura de 64×44 no tom soft da categoria.
- **Aviso:** fundo `brand-soft`, cantos de 12px, ícone circular de 28px em `brand`.
- **Disponibilidade:** fundo `suv-soft`, ícone circular `ok`, título em `ok` e a conta "2 diárias × R$ 219 = R$ 438".

### Inputs / Fields
- **Style:** `paper`, borda 1.5px `line`, cantos de 12px, 50px de altura, rótulo acima em 13px/600, dica abaixo em 12px `ink-2`.
- **Focus:** borda `brand` e halo de 3px `brand-soft`. A busca (52px, fio de 1px, ícone de lupa) usa o mesmo foco via `:focus-within`.
- **Datas:** dois botões lado a lado com rótulo pequeno e valor 15px/600. Dentro do topo, fundo preto a 18%; em página clara, `paper` com fio.
- **Checkbox:** 22px com `accent-color: brand`.

### Navigation
- **Topo da vitrine:** sólido em `brand`, cantos inferiores de 24px; logo em quadrado branco de 32px, nome da locadora 16px/700, "Entrar", título display e as duas datas.
- **Barra interna:** mesma cor e cantos; voltar, título 20px/800 com subtítulo `on-brand-2` (datas e diárias), ação fantasma à direita.
- **Abas:** `paper` com fio no topo, ícone de 22px sobre rótulo de 12px/600, `ink-2` em repouso e `brand` na ativa.
- **Foco global:** contorno de 3px `brand` com 2px de afastamento.

### Etiqueta de chaveiro (assinatura)
A peça que define o mundo. Fundo na cor da categoria, texto branco, cantos de 18px, padding superior de 40px para abrir espaço ao furo. Conteúdo: contagem no canto superior direito ("12 livres", 12px/600), nome da categoria (20px/800), descrição curta (13px), e "desde **R$ 129**/dia" (13px com valor em 18px/800).
- **Selecionada:** levanta 3px com a sombra de etiqueta escolhida e o furo ganha um anel de 2px `ink`. `aria-pressed` carrega o estado.
- **Movimento:** ao escolher, a etiqueta balança presa pelo furo (origem da rotação no centro do furo, 21px 19px): 0 → -7° → 4° → -1.5° → 0 em 900ms com `cubic-bezier(.2,1.4,.4,1)`. Com `prefers-reduced-motion: reduce`, não há balanço nem transição.
- **Chaveiro de revisão:** a mesma etiqueta em largura total na tela de revisão, com "Nº 07" ao lado do furo, botão "Alterar" no canto, linhas de retirada, devolução e conta, e o total separado por tracejado branco a 50%.

### Número de frota
Miniatura da etiqueta: 24px de altura, cantos de 8px, fundo na cor da categoria, texto branco 12px/700 ("Nº 04"), anel vazado de 9px à esquerda. Fica no canto da imagem do carro; na página do carro inclui a categoria ("Nº 07 · SUV").

### Porta-chaves
Barra flutuante fixa no rodapé: `paper`, cantos de 20px, fio `line`, sombra flutuante. À esquerda a argola de 44px (cantos de 14px) com ícone de chave; ao lado "Sua chave · 12 a 14 dez" e a escolha atual; à direita o botão principal. Ao escolher uma etiqueta, a argola assume a cor dela com ícone branco, e o texto e o botão mudam para a categoria ("Ver SUVs").

## Do's and Don'ts

### Do:
- **Do** usar `brand` só para ação, foco, links, aba ativa e o topo; deixar a cor de categoria só para etiquetas, chips, números de frota e faixas de imagem.
- **Do** validar toda cor de locadora nova contra texto branco a 4.5:1 ou mais, e fornecer `brand-deep`, `brand-soft` e `on-brand-2` junto com ela.
- **Do** escrever o nome da categoria e o status junto da cor; status sempre com ícone e texto.
- **Do** mostrar diária e total juntos, em peso 800 e algarismos tabulares, com a unidade em `ink-2`.
- **Do** manter um único botão principal por tela, de 48px, no porta-chaves, na barra de compra ou ao fim do formulário.
- **Do** usar a etiqueta de 18px com furo para qualquer objeto que represente "um carro" ou "uma categoria" a ser escolhido.
- **Do** desligar o balanço e as transições da etiqueta sob `prefers-reduced-motion: reduce`.

### Don't:
- **Don't** pintar uma etiqueta de categoria com a cor da locadora, nem um botão de ação com laranja, violeta ou verde de categoria.
- **Don't** aceitar uma cor de locadora clara com texto escuro por cima; escurecer a cor até passar com branco.
- **Don't** usar `ink-3` sobre `ground`; ele só passa contraste sobre `paper`.
- **Don't** pôr sombra em cartões e listas em repouso; só peças que flutuam sobre a rolagem ou sobre imagem levam a sombra flutuante.
- **Don't** descer abaixo de 12px em nenhum texto.
- **Don't** criar outros movimentos decorativos; o balanço da etiqueta é o único gesto do sistema.
