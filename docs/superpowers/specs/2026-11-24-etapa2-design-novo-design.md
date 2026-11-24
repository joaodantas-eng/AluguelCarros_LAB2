# Etapa 2: o site com o design novo

## Por que

A etapa 1 deixou o AlugaCar pronto por dentro: várias locadoras no mesmo sistema, login com token, pedidos com datas e valor total, frota cadastrada pela FIPE. Mas o site continua com a cara do trabalho de faculdade (preto e vermelho, Roboto). O cliente só vê carros depois de entrar na conta.

Para vender o AlugaCar para uma locadora, a vitrine precisa parecer um produto de verdade. Ela precisa:

- ter a cor e o logo de quem aluga;
- mostrar fotos reais dos carros;
- ser fácil para um leigo, inclusive pessoas mais velhas, que alugam pelo celular.

A etapa 2 troca o visual do site inteiro pelo design aprovado.

## Referências (já aprovadas)

- **Mockup:** `docs/mockups/vitrine-chaveiro.html`. São as 4 telas do cliente em celular, de 390px de largura.
- **Sistema visual:** `DESIGN.md`. Define cores, tipografia (Sora), etiqueta de chaveiro, regras de contraste e movimento.
- **Wireframes de estrutura:** `docs/wireframes-vitrine.html`.

Quando o mockup e o `DESIGN.md` discordarem, vale o `DESIGN.md`.

## O que o dono do produto decidiu

1. **O site todo muda:** as telas do cliente e as da equipe (dono e atendente).
2. **Cor e logo:** o dono escolhe a cor da locadora e envia o logo pelo painel. A vitrine usa os dois.
3. **Fotos reais:** o dono envia as fotos de cada carro pelo painel.
4. **Carro sem foto:** mostra o desenho da categoria com o aviso "A locadora vai adicionar as fotos em breve".
5. **Caução e itens incluídos, por carro:** no cadastro da frota, cada carro ganha:
   - o valor da caução (opcional);
   - uma lista de itens incluídos, em texto curto por item, como "Seguro básico" e "Quilometragem livre".
   A vitrine mostra os dois na página do carro e no resumo do pedido. A caução fica **fora do total**, com a nota "devolvida no fim, combinada na retirada". Carro sem caução ou sem itens não mostra o bloco correspondente.
6. **Regras de aluguel:** o dono escreve um texto de regras na configuração da locadora.
   - Na revisão do pedido, o cliente abre e lê as regras e precisa marcar "Li e aceito as regras de aluguel da locadora" para enviar.
   - Locadora sem regras escritas não mostra a caixa.
   - O back-end recusa um pedido sem aceite quando a locadora tem regras.
7. **Ar-condicionado:** vira uma caixinha no cadastro do carro e aparece nos cartões.
8. **Mensagem de CPF já cadastrado:** continua como está ("Já existe uma conta com este CPF"), mas agora vem acompanhada do botão "Entrar na minha conta".
9. **Jeito de aprovar, escolhido por cada locadora** na configuração. São três opções:
   - **Pedido por pedido** (padrão, é o que existe hoje): todo pedido entra "em análise" e a equipe aprova ou reprova.
   - **Aprovar o cliente uma vez:** depois que o cliente é aprovado, os pedidos dele entram direto como aprovados, sem análise.
   - **Misto:** igual a "aprovar o cliente uma vez", mas os carros marcados como "Precisa de aprovação própria" no cadastro da frota sempre passam por análise, mesmo para cliente aprovado.

## Escolhas feitas por mim

O dono do produto concordou com as 4 primeiras no resumo. As demais vieram da revisão do documento e ainda precisam da leitura dele.

- **Telas sem mockup próprio** seguem o mesmo `DESIGN.md`. Isso vale para:
  - entrar e cadastro;
  - meus pedidos e perfil;
  - pedidos, clientes e frota da equipe;
  - configuração da locadora.
- **Fotos e logo ficam no próprio banco**, numa coluna `bytea`, servidos por uma URL pública da API. Assim a troca do banco local para o Supabase não exige outro serviço.
- **Cor da locadora:** é escolhida numa lista pronta de cores que passam na regra "Branco Garantido" do `DESIGN.md`. Não existe seletor livre. A lista começa com azul, vermelho e petróleo (valores no `DESIGN.md`), mais 3 cores que o construtor escolhe com contraste conferido.
- **Locadora sem logo:** mostra um quadrado com a inicial do nome, na cor da locadora.
- **Hora da retirada e da devolução:** o cliente escolhe o dia e a hora, como já acontece hoje. A regra das diárias, que conta períodos de 24h e arredonda para cima, não muda, e a folga em dias entre aluguéis continua valendo. Sem datas escolhidas, a vitrine sugere as datas iniciais: retirada amanhã às 9h e devolução 2 dias depois às 9h.
- **Contagem "N livres" e "desde R$ X":** só contam os carros ativos que estão livres nas datas da tela. Como a vitrine sempre tem datas (as escolhidas ou as sugeridas), a contagem nunca fica sem referência.
- **Chip "Automático":** filtra pelo câmbio, junto com a categoria.
- **Frases das categorias** ("Econômico, para a cidade", "Porta-malas grande", "Alto, para viagem e família"): são textos fixos do sistema, iguais em todas as locadoras.
- **Cadastro na hora do pedido:** "Enviar pedido" faz duas chamadas em sequência, primeiro o cadastro e depois o pedido. Se o pedido falhar, por exemplo porque o carro foi alugado nesse meio-tempo, a conta continua criada e a pessoa já fica logada. A tela mostra o erro e oferece "Ver outros carros".
- **Cores:**
  - a API passa a aceitar só as cores da lista;
  - a migração troca qualquer cor fora da lista pelo azul padrão;
  - a Locadora Estrela do seed fica azul.
- **Dados de exemplo:** o seed não ganha fotos. A demonstração mostra o desenho da categoria com o aviso. Os testes geram imagens pequenas na hora.
- **Carro desativado:**
  - a frota ganha o botão "Reativar";
  - ao desativar um carro, os pedidos dele que estão em análise ou aprovados são cancelados, com o motivo "Carro retirado da frota", e passam a aparecer assim para o cliente.
- **Como o jeito de aprovar funciona:**
  - **Situação do cliente:** cada cliente tem uma situação na locadora: "aguardando aprovação" (quando a conta é nova), "aprovado" ou "bloqueado". Na tela de clientes, a equipe aprova ou bloqueia. Cliente bloqueado não consegue enviar pedido e vê a mensagem "Fale com a locadora pelo WhatsApp".
  - **Primeiro pedido nos modos "cliente" e "misto":** um cliente ainda não aprovado pode fazer pedido. O pedido entra em análise. Ao aprovar esse pedido, a equipe vê a caixa "Aprovar também o cliente para os próximos pedidos", que já vem marcada.
  - **Pedido aprovado na hora:** o carro precisa estar livre, como em qualquer pedido. Na confirmação, o cliente lê "Pedido aprovado" em vez de "Em análise", e o botão do WhatsApp continua aparecendo para combinar a retirada.
  - **Textos da vitrine** acompanham o modo:
    - quando o pedido vai para análise: "A locadora confere seus documentos e responde pelo WhatsApp";
    - quando o pedido é aprovado na hora: "Seu pedido já sai aprovado".
  - **Troca de modo:** vale só para os pedidos novos. Os pedidos que já estão em análise continuam como estão.
  - **Locadoras que já existem:** começam no modo "pedido por pedido". Os clientes que já existem começam como "aprovado" se tiverem algum pedido devolvido, e como "aguardando aprovação" se não tiverem.
- **Aba "Meus aluguéis" sem login:** leva para a tela de entrar e, depois do login, volta para onde a pessoa estava.

## O que entra

### Cliente (vitrine pública em `/l/:slug`)

A vitrine abre **sem login**. O cliente só precisa de conta na hora de enviar o pedido.

As telas seguem o mockup:

1. **Início da locadora:**
   - topo na cor da locadora, com logo e nome;
   - as datas de retirada e devolução;
   - a busca;
   - as 4 etiquetas de categoria (Hatch, Sedã, SUV, Ver todos), cada uma com a contagem de carros livres e o "desde R$ X/dia";
   - a lista "Mais alugados";
   - o porta-chaves no rodapé.
2. **Carros da categoria:**
   - os chips de categoria e o de "Automático";
   - a ordenação: menor preço, maior preço, mais novo;
   - cartões com o número da frota, a diária e o total;
   - "Livre nas suas datas" ou "Alugado nessas datas · Livre a partir de".
3. **Página do carro:**
   - a galeria de fotos ("1 de N fotos");
   - as especificações e as datas, com o total;
   - os documentos que a locadora pede e o aviso de que eles vão pelo WhatsApp;
   - a barra de compra "Quero este carro".
4. **Revisar e enviar pedido:**
   - o resumo com o chaveiro do carro;
   - "Seus dados": quem não tem conta se cadastra ali mesmo, e quem tem clica em "Entrar na minha conta";
   - o bloco "Documentos pelo WhatsApp";
   - o aviso "Você ainda não paga nada";
   - o botão "Enviar pedido".
5. **Depois do pedido:** uma tela de confirmação com o botão **"Enviar documentos pelo WhatsApp"**. Esse botão ficou combinado na etapa 1. Ele abre `https://wa.me/<whatsapp da locadora>?text=<mensagem pronta>`, com o número do pedido, o carro e as datas na mensagem. O mesmo botão aparece em "Meus aluguéis" nos pedidos em análise ou aprovados.
6. **Barra de abas:** "Início", "Meus aluguéis", "Ajuda".
   - **Meus aluguéis** é a tela atual de pedidos, já no visual novo.
   - **Ajuda** mostra o telefone, o WhatsApp e o endereço da locadora, mais perguntas curtas sobre como o aluguel funciona.
7. **Entrar, cadastro e perfil** no visual novo.

### Equipe (`/equipe`)

- **Pedidos, clientes e frota** no visual novo. A cor da equipe é a da própria locadora.
- O layout é pensado para o celular primeiro e se alarga no computador, porque o atendente usa o balcão.
- **Frota:**
  - enviar, reordenar e apagar as fotos de cada carro, com no máximo 8 fotos por carro;
  - a primeira foto é a capa.
- **Configuração da locadora**, tela nova, só para o dono:
  - nome, WhatsApp, telefone e endereço, que já existem em `/api/locadora/configuracoes`;
  - escolha da cor;
  - envio do logo;
  - uma prévia do topo da vitrine;
  - o texto das regras de aluguel;
  - o jeito de aprovar (pedido por pedido, cliente uma vez ou misto).
- **Cadastro do carro:** ganha os campos caução, itens incluídos, ar-condicionado e "Precisa de aprovação própria" (este último aparece só no modo misto).
- **Clientes:** a tela mostra a situação de cada cliente e tem os botões aprovar e bloquear.

### Back-end

- **Fotos do carro:**
  - tabela nova `foto_automovel`, com id, automóvel, ordem, tipo do arquivo, bytes e data;
  - rotas para a equipe enviar, reordenar e apagar as fotos;
  - rota pública para o navegador baixar a foto, com cache.
- **Logo da locadora:**
  - o logo é guardado no banco;
  - o campo `logoUrl` que já existe passa a apontar para a rota pública do logo.
- **Limites dos arquivos:**
  - aceita só JPEG, PNG e WebP;
  - no máximo 5 MB por foto e 1 MB para o logo;
  - o tipo do arquivo é conferido pelo conteúdo, não só pelo nome.
- **Respostas da vitrine:** incluem as URLs das fotos e a contagem de carros livres por categoria.
- **"Mais alugados":** os carros ativos da locadora com mais pedidos, até 3. Se nenhum carro tiver pedido, mostra os de menor diária.
- **Itens da lista de pendências que a vitrine nova precisa resolver:**
  - excesso de consultas ao banco nas listas da vitrine e de pedidos (N+1);
  - nomes crus da FIPE na vitrine, como "GM - Chevrolet" e "ONIX HATCH 1.0 12V…". A vitrine mostra o nome simplificado, como "Chevrolet" e "Onix";
  - reativar um carro desativado.

## O que não entra

- Pagamento pelo site. Continua sendo combinado na retirada.
- Envio de documentos pelo site. Por causa da LGPD, só pelo WhatsApp.
- Cor livre (seletor de qualquer cor).
- Domínio próprio para cada locadora.
- Agenda da frota, vistoria e avisos automáticos, que ficam para a etapa 3.
- Os demais itens da lista de pendências, que continuam em `docs/superpowers/backlog-pos-etapa1.md`.

## O que seria fracasso mesmo funcionando

- Uma pessoa leiga não conseguir chegar do início até "Enviar pedido" sem ajuda.
- Texto ilegível sobre a cor da locadora.
- Uma informação que depende só de cor.
- Foto pesada travando a vitrine no 4G.
- O site pedindo ou guardando documento pessoal (LGPD).
- Uma locadora vendo foto, logo ou dado de outra.

## Restrições

- Tudo em português.
- Stack atual:
  - front-end: React 19, Vite e CSS puro com variáveis;
  - back-end: Spring Boot 4, Flyway e PostgreSQL, com H2 nos testes.
- Nenhuma biblioteca de componentes nova sem necessidade.
- Fonte Sora servida pelo próprio site, sem depender do Google em tempo de execução.
- A cor da locadora entra como variáveis CSS (`--brand`, `--brand-deep`, `--brand-soft`, `--on-brand-2`), definidas a partir do código da cor escolhida.
- Os erros continuam no formato `{mensagem}`.
- Os 132 testes atuais continuam passando, e cada parte nova do back-end ganha testes.

## O que fica com quem constrói

- A divisão do CSS em arquivos e componentes React.
- As 3 cores extras da lista, desde que passem no contraste.
- O texto das perguntas da Ajuda.
- Como as fotos são reduzidas para a lista, se precisar.
