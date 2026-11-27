# Pendências depois da etapa 1

Itens que as revisões da etapa 1 encontraram e deixaram para depois. Nenhum é grave. Estão agrupados por quando convém resolver.

## Decisões do dono do produto

Decididas em 24/11/2026:

- **Atendente e diária:** não bloquear. O atendente continua podendo excluir um carro sem pedidos e cadastrar de novo.
- **Exclusão de conta do cliente:** apagar tudo, inclusive os pedidos encerrados. Fica como está hoje.

Decidida em 24/11/2026, na etapa 2:

- **Cadastro revela CPF:** manter a mensagem "Já existe uma conta com este CPF", com o botão "Entrar na minha conta". É útil para o leigo, mesmo revelando que a pessoa já é cliente da locadora.

Em aberto: nenhuma.

## Antes de produção

- Limite de tentativas de login por IP e por conta (`/api/l/{slug}/login`, `/api/equipe/login`).
- Senha acentuada com mais de 72 bytes dá erro 500. Correção: checar `getBytes(UTF_8).length > 72` antes do BCrypt, em `VitrineService` e `PerfilClienteService`.
- O token continua válido depois de trocar a senha ou de excluir a conta.
- O e-mail da equipe não é guardado em minúsculas. Normalizar no login e no cadastro de equipe.
- As falhas da FIPE, do CEP e do CNPJ não são registradas no log, então não há rastro de cota estourada ou de queda.
- `FIPE_TOKEN` não está documentado num `.env.example`.

## Antes da vitrine nova (etapa 2) — resolvido na etapa 2

- ~~Muitas consultas por página (N+1)~~ Resolvido: a lista carrega os relacionamentos em lote e as fotos numa consulta só. Antes, os relacionamentos `@ManyToOne` e o `@ElementCollection` do Automovel carregam tudo de uma vez (EAGER). Isso afetava a lista da vitrine e a lista de pedidos da equipe.
- ~~Nomes crus da FIPE~~ Resolvido: a vitrine devolve marca e modelo simplificados.
- ~~Carro desativado sem reativar~~ Resolvido: o dono reativa pela tela Frota. Pedidos em análise ou aprovados do carro desativado são cancelados com o parecer "Carro retirado da frota". Falta só a conferência manual na tela (ver "Pendências da etapa 2".)
- Corrida rara: excluir um carro sem pedidos ao mesmo tempo que alguém faz um pedido nele pode dar erro 500.
- O CEP malformado no login, a ordenação instável com diárias iguais e a FIPE 404 que vira 503 são detalhes de mensagem.

## Qualidade do código (sem efeito para o usuário)

- `AuthController` e `ClienteLocadoraController` têm a lógica no próprio controller, sem service.
- ~~`PedidoResponse.paraEquipe` monta o record duas vezes~~ Resolvido na etapa 2.
- Testes que faltam:
  - ATENDENTE em `/api/locadora/**`;
  - token com outro segredo;
  - ida e volta de `codigoFipe`;
  - expiração do cache de 24h;
  - verificações extras do seed.
- Front:
  - respostas atrasadas sem guarda (`FormPedido`, `SeletorFipe`);
  - página vazia depois de excluir ou agir;
  - mensagem de erro que não some;
  - `buscarLocadora` sem uso;
  - 2 avisos do lint;
  - ~~logado na área errada vai para o login em vez da sua tela~~ Resolvido: a vitrine mostra um aviso com "Sair e continuar".
- ~~A seção "Banco de dados" do README está desatualizada~~ Resolvido.
- ~~O `index.css` antigo usa a fonte Roboto~~ Resolvido: o arquivo foi apagado e o front só usa Sora.

## Pendências da etapa 2

Itens pequenos que as revisões da etapa 2 deixaram para depois. Nenhum é grave. Cada um foi conferido no código antes de entrar aqui.

### Conferências manuais (para o dono do produto)

- Desativar um carro que tem pedido em análise e ver, na área do cliente, o pedido cancelado com o motivo "Carro retirado da frota". Só foi conferido pelo código.
- Com a locadora no modo Misto, abrir um carro e ver a caixa "Precisa de aprovação própria". Só tem teste unitário, ninguém viu na tela.

### Vitrine

- A página do carro não mostra o endereço de retirada da loja (o mockup mostra).
- Telefone da ajuda: o link `tel:` só põe o +55 quando o número tem 10 ou 11 dígitos; número já com 55 fica sem o "+".
- Durante um novo carregamento, a lista ou o erro antigo ainda aparece (Categoria e Início).
- Se o endereço da locadora não existe, o tema da locadora anterior continua aplicado.
- A data de "hoje" fica congelada enquanto a página está aberta.
- O botão "Voltar" empilha histórico a cada passo.
- A cor de fundo `#f7f9fb` está fixa no CSS, fora dos tokens.
- Na revisão do pedido, o aviso "não paga nada" pisca antes do perfil chegar, e o carro mostrado pode ficar defasado se as datas mudarem.
- Dá para enviar o pedido duas vezes se o clique for muito rápido; só o botão desabilitado protege.
- A galeria de fotos não tem foco por teclado e não volta para a primeira foto ao trocar de carro.
- O cadastro na hora troca a sessão da equipe sem avisar.
- Não há teste automático do fluxo cadastro → pedido.

### Área do cliente

- "Trocar senha" grava junto o nome e o celular que foram editados e não salvos.
- Meus pedidos busca o detalhe de cada carro, um por um, e não mostra "carregando".
- O erro de CPF repetido é reconhecido pelo texto da mensagem.
- O CSS do formulário de cadastro tem regras sobrepostas.

### Área da equipe

- O cartão de pedido mostra o CPF mascarado (`***.456.789-**`); na etapa 1 era inteiro. Perguntar ao dono se quer o CPF inteiro na retirada.
- No cliente bloqueado, o botão "Aprovar" desbloqueia sem confirmar; "Desbloquear" seria mais claro. Bloqueado e Aguardando têm o mesmo tom de cor.
- Se as configurações falham ao carregar, a caixa "Aprovar também o cliente" some sem aviso próximo.
- O aviso de sucesso da lista de pedidos não some ao trocar o filtro.
- O CSS da barra da equipe tem sobras do modo fixo (`left`, `right`, `bottom`, `z-index`).
- Ao trocar o logo, a barra usa uma cópia antiga das configurações até recarregar.
- Durante o envio de fotos, as setas de ordem e o apagar continuam ativos.
- "Voltar para a lista" na frota descarta o que foi digitado sem avisar.
- O rótulo "Desativado" usa a classe de estilo dos pedidos.

### Back-end

- Aprovar um pedido com "aprovar também o cliente" desbloqueia um cliente que está BLOQUEADO.
- A regra de situação do cliente fica no próprio `ClienteLocadoraController`, sem service, e o "só dono" de reativar é checado no controller.
- Foto pública de carro desativado, ou de locadora inativa, continua acessível (o logo já dá 404 nesse caso).
- Envio de arquivo malformado (sem a parte "arquivo") devolve erro fora do formato `{ "mensagem": "..." }`.
- `ConfiguracoesService` usa `toUpperCase()` sem `Locale.ROOT`.
- A página de detalhe do carro faz uma consulta de ocupações a mais, mesmo sem datas.
- Testes que faltam: os UPDATEs de dados da V4, a caução em `paraEquipe`, o `@EntityGraph` e a contagem de consultas por página.
- `corDe` e `logoUrlDe` ficaram em `LocadoraPublicaResponse`, mas também são usados pelo pacote `locadora`.
