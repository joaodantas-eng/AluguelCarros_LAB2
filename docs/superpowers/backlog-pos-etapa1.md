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

Resolvido nas melhorias rápidas (dezembro de 2026):

- ~~Limite de tentativas de login por IP e por conta~~ Resolvido: 5 falhas em 15 minutos, com resposta 429.
- ~~Senha acentuada com mais de 72 bytes dava erro 500~~ Resolvido: a senha é conferida em bytes e a mensagem é clara.
- ~~O token continuava válido depois de trocar a senha~~ Resolvido: a troca de senha, a senha provisória e a desativação do atendente encerram as sessões antigas. A exclusão de conta já derrubava o token porque o usuário deixa de existir.
- ~~O e-mail da equipe não era guardado em minúsculas~~ Resolvido: login e cadastro de equipe normalizam o e-mail.
- ~~`FIPE_TOKEN` não estava documentado~~ Resolvido: está no `backend/.env.example` e no README.

Ainda aberto:

- As falhas da FIPE, do CEP e do CNPJ não são registradas no log, então não há rastro de cota estourada ou de queda.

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

- O cartão de pedido mostra o CPF mascarado (`***.456.789-**`); na etapa 1 era inteiro. Ver a pergunta ao dono em "Pendências das melhorias rápidas".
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

## Pendências do contrato

Itens que as revisões do contrato de locação deixaram para depois. Cada um foi conferido no código antes de entrar aqui. Nenhum é grave.

### Conferências manuais (para o dono do produto)

- **Pendente: assinar de verdade pelo gov.br e enviar.** Gerar um contrato de teste, assinar em https://assinador.iti.br e enviar. Depois olhar no banco se `conferido_por_codigo` ficou `false`.
  - Se ficou `false`: o gov.br preserva o original e a conferência por bytes (`POR_BYTES`) está confirmada.
  - Se ficou `true`: o gov.br regrava o arquivo e a conferência passa a ser só pelo código. Anotar aqui.
  - Até lá, a conferência por bytes só foi testada com PDF assinado de teste, não com um do gov.br.
- A locadora assinar de verdade e enviar a versão final.
- O botão "Baixar contrato" do cliente, com o contrato COMPLETO.
- A exclusão de conta de um cliente que tem contrato completo: o pedido tem de continuar na busca da equipe, sem o cliente.

### Contrato (back-end)

- O contrato é comparado com o padrão por igualdade exata. Um "\n" a mais no fim, ou CRLF, conta como texto próprio.
- O contrato padrão é lido do disco a cada chamada.
- `locadora_id`, `final_enviado_por_id` e `balcao_por_id` não têm chave estrangeira.
- A cláusula 3.2 diz que a retirada é no endereço da locadora, e "Itens incluídos: não se aplica." fica estranho no texto.
- O gerador de PDF recebe o tipo do logo (`logoTipo`) e não usa.
- O contrato carrega os 3 PDFs ao abrir a linha (`findByPedidoId`). As listagens já usam um resumo leve.
- `codigoContrato` pode aparecer com a situação do contrato vazia (locadora que não exige contrato).
- A conferência do texto lê todas as páginas do PDF. O envio do cliente e o da equipe não conferem se a locadora exige contrato (o balcão confere).
- O aviso "Outra pessoa alterou este contrato agora" vale para qualquer trava de banco ocupada, e o `catch` de `DataIntegrityViolationException` em `gravar()` é amplo.
- Faltam testes: baixar a versão final pela equipe, marcar o balcão a partir de `ASSINADO_CLIENTE`, a mensagem da segunda retirada, e o envio de 6 MB passando pelo multipart.
- `setSituacao` do cliente não confere nulo (`PedidoLocadoraService`).
- A regra de excluir conta fica dividida entre `ContratoService` e `PerfilClienteService`.
- A busca por placa só acha a placa exata.
- A limpeza das 3h30 (`@EnableScheduling`) também fica ligada nos testes.

### Contrato (telas)

- Os erros do formulário do cliente não marcam o campo (`aria-invalid`) nem levam o foco até ele.
- O campo de endereço usa `autoComplete="street-address"`, que pode não encaixar bem num endereço digitado em uma linha.
- A tela de assinar tem `paddingTop` escrito dentro do componente, em vez de estar no CSS.
- Dá para reenviar o contrato assinado do cliente (situação `ASSINADO_CLIENTE`) só pelo endereço da página.
- Na área da equipe, "Inserir campo" não avisa quando o texto já chegou ao limite de 50 000 caracteres.
- A prévia do contrato mostra "não se aplica" para um campo desconhecido, em vez de avisar.
- O botão "Marcar retirada" tinha nome "Registrar retirada" no brief.
- A prévia do texto (`<pre>`) não tem papel (`role`) para leitor de tela.
- Não há teste de componente da tela Contratos nem do foco por teclado do envio de arquivo.

## Pendências das melhorias rápidas

Melhorias feitas em dezembro de 2026: limite de login, sessão que se encerra na troca de senha, equipe e senha provisória ("Esqueci minha senha"), aba com a marca da locadora, aluguéis próximos e anteriores, painel do dia, aviso de pedido novo, lembrete de retirada pelo WhatsApp, bloqueio do carro por datas e QR code da vitrine.

Itens pequenos que as revisões deixaram para depois. Nenhum é grave. Conferidos contra o código antes de entrar aqui.

### Perguntas para o dono (decisão do dono)

- **Decisão do dono:** mostrar o botão "Lembrar pelo WhatsApp" também para pedido aprovado cuja retirada já passou? Hoje ele some depois do horário.
- **Decisão do dono:** mostrar o CPF inteiro na lista de pedidos da equipe? Hoje aparece mascarado.
- **Decisão do dono:** mostrar o aviso de documentos no perfil só nos modos "por cliente" e "misto"? Hoje aparece sempre que o cliente está aguardando aprovação, em qualquer modo.

### Login e segurança

- O teste dos logs não cobre os casos "sem resposta" e "corpo vazio".
- Numa corrida rara, o fim de uma janela de 15 minutos pode devolver uma tentativa a mais (uma tentativa extra, sem risco).
- O limite de login conta só na memória de uma instância; com mais de uma, cada uma conta separado.

### Equipe

- O atendente novo aparece no fim da lista, não em ordem.
- Falta teste do cadastro de e-mail duplicado feito ao mesmo tempo por duas pessoas.
- O nome do teste da migração V8_1 promete mais do que ele prova.

### Aba e Meus aluguéis

- Ao trocar de locadora pelo endereço, a aba pode mostrar a locadora anterior até a nova carregar.
- Falta teste de `aplicarAba` e `restaurarAba`; o teste de `aba.test.js` nunca foi visto falhando.

### Painel do dia e aviso de pedido novo

- O resumo do dia pode chegar fora de ordem ou depois de a tela fechar, e Pedidos faz dois pedidos de resumo ao abrir.
- "Esperando resposta" e o filtro "Em análise" aparecem marcados juntos.
- A hora de "agora" fica congelada enquanto a tela está aberta.
- O cálculo de início e fim do dia está escrito em dois lugares.
- Não há teste da atualização a cada 60 segundos.

### Bloqueio do carro

- Um bloqueio no passado continua na lista da tela até recarregar.
- Com corpo inválido, outra locadora recebe 400 em vez de 404.
- Os testes de integração não cobrem os casos de borda.
- Não há teste de componente da tela de bloqueios.
- As funções `diaSeguinte` e `diaAnterior` são quase iguais.

### QR code

- Não há teste de componente do QR code; só as funções que montam o endereço e o PNG estão testadas.
