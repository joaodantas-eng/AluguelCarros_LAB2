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

- ~~As falhas da FIPE, do CEP e do CNPJ não são registradas no log, então não há rastro de cota estourada ou de queda.~~ Resolvido: já existia: `FalhaDeConsulta` registra no log cada falha da FIPE, do CEP e do CNPJ.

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
  - ~~`buscarLocadora` sem uso~~ Resolvido: a vitrine usa para carregar a locadora;
  - ~~2 avisos do lint~~ Resolvido na revisão geral: o lint passa com 0 avisos;
  - ~~logado na área errada vai para o login em vez da sua tela~~ Resolvido: a vitrine mostra um aviso com "Sair e continuar".
- ~~A seção "Banco de dados" do README está desatualizada~~ Resolvido.
- ~~O `index.css` antigo usa a fonte Roboto~~ Resolvido: o arquivo foi apagado e o front só usa Sora.

## Pendências da etapa 2

Itens pequenos que as revisões da etapa 2 deixaram para depois. Nenhum é grave. Cada um foi conferido no código antes de entrar aqui.

### Conferências manuais (para o dono do produto)

- Desativar um carro que tem pedido em análise e ver, na área do cliente, o pedido cancelado com o motivo "Carro retirado da frota". Só foi conferido pelo código.
- Com a locadora no modo Misto, abrir um carro e ver a caixa "Precisa de aprovação própria". Só tem teste unitário, ninguém viu na tela.

### Vitrine

- ~~A página do carro não mostra o endereço de retirada da loja (o mockup mostra).~~ Resolvido na quarta leva: a página do carro mostra "Retirada e devolução" com o endereço da locadora e o link "Ver no mapa".
- ~~Telefone da ajuda: o link `tel:` só põe o +55 quando o número tem 10 ou 11 dígitos; número já com 55 fica sem o "+".~~ Resolvido: o número com 55 e 12 ou 13 dígitos também ganha o "+".
- Durante um novo carregamento, a lista ou o erro antigo ainda aparece (Categoria e Início).
- Se o endereço da locadora não existe, o tema da locadora anterior continua aplicado.
- ~~A data de "hoje" fica congelada enquanto a página está aberta.~~ Resolvido na quarta leva: o dia mínimo do seletor de datas acompanha a virada do dia.
- O botão "Voltar" empilha histórico a cada passo.
- ~~A cor de fundo `#f7f9fb` está fixa no CSS, fora dos tokens.~~ Resolvido na quarta leva: virou o token `--fundo-suave`.
- Na revisão do pedido, o aviso "não paga nada" pisca antes do perfil chegar, e o carro mostrado pode ficar defasado se as datas mudarem.
- ~~Dá para enviar o pedido duas vezes se o clique for muito rápido; só o botão desabilitado protege.~~ Resolvido: uma trava no envio barra o clique duplo, no pedido e no cadastro.
- ~~A galeria de fotos não tem foco por teclado e não volta para a primeira foto ao trocar de carro.~~ Resolvido na quarta leva: a galeria troca a foto com ← →, tem pontos "Foto N de M" (até 7 fotos) e volta para a primeira ao trocar de carro.
- O cadastro na hora troca a sessão da equipe sem avisar.
- Não há teste automático do fluxo cadastro → pedido.

### Área do cliente

- ~~"Trocar senha" grava junto o nome e o celular que foram editados e não salvos.~~ Resolvido: a troca de senha manda só os dados já salvos.
- Meus pedidos busca o detalhe de cada carro, um por um, e não mostra "carregando".
- O erro de CPF repetido é reconhecido pelo texto da mensagem.
- O CSS do formulário de cadastro tem regras sobrepostas.

### Área da equipe

- O cartão de pedido mostra o CPF mascarado (`***.456.789-**`); na etapa 1 era inteiro. Ver a pergunta ao dono em "Pendências das melhorias rápidas".
- ~~No cliente bloqueado, o botão "Aprovar" desbloqueia sem confirmar; "Desbloquear" seria mais claro. Bloqueado e Aguardando têm o mesmo tom de cor.~~ Resolvido: o botão agora é "Desbloquear", com confirmação, e Bloqueado tem cor própria.
- ~~Se as configurações falham ao carregar, a caixa "Aprovar também o cliente" some sem aviso próximo.~~ Resolvido na quarta leva: a caixa avisa "Não foi possível carregar as configurações. Só o pedido será aprovado.", com "Tentar de novo".
- ~~O aviso de sucesso da lista de pedidos não some ao trocar o filtro.~~ Resolvido: o aviso some ao trocar o filtro.
- O CSS da barra da equipe tem sobras do modo fixo (`left`, `right`, `bottom`, `z-index`).
- Ao trocar o logo, a barra usa uma cópia antiga das configurações até recarregar.
- ~~Durante o envio de fotos, as setas de ordem e o apagar continuam ativos.~~ Resolvido: ficam travados durante o envio.
- ~~"Voltar para a lista" na frota descarta o que foi digitado sem avisar.~~ Resolvido: com alterações não salvas, o site pergunta antes de sair.
- O rótulo "Desativado" usa a classe de estilo dos pedidos.

### Back-end

- ~~Aprovar um pedido com "aprovar também o cliente" desbloqueia um cliente que está BLOQUEADO.~~ Resolvido: um cliente bloqueado continua bloqueado, o pedido não é aprovado e a resposta é 400 com a explicação.
- A regra de situação do cliente fica no próprio `ClienteLocadoraController`, sem service, e o "só dono" de reativar é checado no controller.
- ~~Foto pública de carro desativado, ou de locadora inativa, continua acessível (o logo já dá 404 nesse caso).~~ Resolvido: a foto passa a dar 404.
- ~~Envio de arquivo malformado (sem a parte "arquivo") devolve erro fora do formato `{ "mensagem": "..." }`.~~ Resolvido: responde 400 no formato `{ "mensagem": "Envie um arquivo" }`.
- ~~`ConfiguracoesService` usa `toUpperCase()` sem `Locale.ROOT`.~~ Resolvido: passou a usar `Locale.ROOT`.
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

- ~~O contrato é comparado com o padrão por igualdade exata. Um "\n" a mais no fim, ou CRLF, conta como texto próprio.~~ Resolvido: a comparação ignora CRLF e espaços ou linhas em branco no fim.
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

- ~~Lembrete para pedido aprovado cuja retirada já passou~~ Decidido (dez/2026): o lembrete vale até o dia da retirada; a partir do dia seguinte aparece "Perguntar se ainda quer", com mensagem própria.
- ~~CPF inteiro na lista de pedidos da equipe~~ Decidido (dez/2026): continua mascarado, com o botão "Mostrar CPF" em cada pedido e cada cliente.
- ~~Aviso de documentos no perfil~~ Decidido (dez/2026): só nos modos "aprovar o cliente uma vez" e "misto". No "pedido por pedido", o envio de documentos fica no próprio pedido.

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
- ~~A hora de "agora" fica congelada enquanto a tela está aberta.~~ Resolvido na quarta leva: o painel do dia e a lista são buscados de novo na virada do dia.
- O cálculo de início e fim do dia está escrito em dois lugares.
- Não há teste da atualização a cada 60 segundos.

### Bloqueio do carro

- ~~Um bloqueio no passado continua na lista da tela até recarregar.~~ Resolvido: o bloqueio já terminado sai da lista sozinho.
- ~~Com corpo inválido, outra locadora recebe 400 em vez de 404.~~ Resolvido na quarta leva: o carro é conferido antes do corpo, e outra locadora recebe 404.
- Os testes de integração não cobrem os casos de borda.
- Não há teste de componente da tela de bloqueios.
- As funções `diaSeguinte` e `diaAnterior` são quase iguais.

### QR code

- Não há teste de componente do QR code; só as funções que montam o endereço e o PNG estão testadas.

## Segunda leva de melhorias (dezembro de 2026)

Feito nesta leva:

- ~~Minha conta da equipe~~ Feito: o dono e o atendente trocam a própria senha, com limite de tentativas (5 erros em 15 minutos dão 429).
- ~~Regras claras do aluguel~~ Feito: combustível, quilometragem, franquia e taxa de atraso, na vitrine, na revisão e no contrato.
- ~~Desconto por período longo~~ Feito: a partir de 7 e de 30 diárias, com a faixa gravada no pedido.
- ~~Pagamento, Pix e comprovante~~ Feito: pago ou a combinar, chave Pix e comprovante para imprimir.
- ~~Km, combustível e extras~~ Feito: na retirada e na devolução, com km excedente e atraso calculados.
- ~~Relatório do mês para o dono~~ Feito: faturamento, aluguéis devolvidos e ocupação por carro.

### Decisões do dono para revisar

O Claude escolheu estas, com a delegação do dono. Cada uma pode ser trocada se não servir.

- **Valores padrão das regras:** locadora sem configuração fica com "mesmo nível de combustível", km livre, sem franquia e sem taxa de atraso. As locadoras que já existiam ficaram assim.
- **Desconto só para pedidos novos:** o desconto fica gravado no pedido quando ele é criado. Pedidos que já existiam não mudam de valor, mesmo que a locadora ligue o desconto depois.
- **Combustível sem cobrança automática:** o site só avisa "Combustível abaixo do combinado". Não cobra nada; a equipe decide o que fazer.
- **Limite de km pelas diárias contratadas:** o limite é o limite por dia vezes as diárias do pedido, não as diárias realmente usadas (uma devolução atrasada não aumenta o limite).
- **Carro atrasado no relatório:** o carro que ainda não foi devolvido conta como alugado só até a devolução prevista. Os dias de atraso não entram na ocupação.
- **"Relatório" fora da barra de abas no celular:** sete abas não cabem a 375 px. No celular o acesso é pelo link "Ver o relatório do mês" na tela Locadora (um toque a mais).
- **Editar só a observação de um pedido em análise mantém o preço:** assim o cliente não perde o desconto por mexer na observação. Mudar o carro ou as datas faz um novo cálculo.

As três perguntas ao dono da seção "Pendências das melhorias rápidas" continuam em aberto.

## Pendências da segunda leva

Itens pequenos que as revisões da segunda leva deixaram para depois. Nenhum é grave. Cada um foi conferido no código antes de entrar aqui.

### Minha conta

- ~~Dá para trocar a senha por uma igual à atual.~~ Resolvido: a senha nova igual à atual dá 400, para a equipe e para o cliente.
- O campo da senha nova não limita o tamanho nem avisa dos 72 bytes antes de enviar; o aviso só vem do servidor.
- Uma sessão aberta em outro aparelho no mesmo segundo da troca continua valendo.
- O botão "Minha conta" só com ícone no celular usa `:has()` no CSS, que só funciona em navegador moderno.
- No topo da equipe, a 375 px, o subtítulo da locadora aparece cortado com reticências.

### Regras do aluguel e contrato

- O contrato próprio da locadora não ganha os campos `{regras.*}` sozinho; ela precisa inseri-los, e as cláusulas antigas continuam.
- O contrato não tem o campo `{pedido.desconto}` e o texto não explica o desconto.
- Os dados das regras (`RegrasDoAluguel`) saem direto no JSON da API.
- Pedido com desconto criado entre a V11 e a V12 mostraria "null diárias" na frase do desconto; nenhum pedido assim existe no banco local.
- ~~Não há teste de que as regras e o desconto de uma locadora não aparecem em outra.~~ Resolvido na quarta leva: teste novo em `PedidoClienteIT`.

### Pagamento e Pix

- `PagamentoRequest` (chave Pix) e `PagamentoPedidoRequest` (marcar pago) têm nomes parecidos e fáceis de confundir.
- A chave Pix busca a locadora de cada pedido, uma consulta a mais por pedido na lista do cliente.
- A etiqueta de pagamento usa uma classe de estilo emprestada (`ac-pagamento-etiqueta`) dos avisos dos pedidos.

### Km, combustível e extras

- `PedidoAluguel` importa a classe `Extras` do pacote de regras, o que cria uma dependência circular entre os pacotes.
- ~~Falta um teste de devolução com km quando a retirada não tem km.~~ Resolvido na quarta leva: teste novo em `PedidoLocadoraIT`.

### Desconto e testes

- Falta teste de componente dos totais com desconto, e um teste só da troca de carro.
- Um teste de pedido do cliente usa um padrão de texto guloso (`replaceAll`) para achar o id.

### Relatório

- O seletor de ano mostra só os últimos 5 anos.
- A tela do relatório faz o `Navigate` do atendente depois do `useEffect`; funciona, mas é fora da ordem de leitura.
- Falta teste do item "Relatório" que só aparece na barra lateral e do link na tela Locadora.

## Terceira leva de melhorias (dezembro de 2026)

Feito nesta leva:

- ~~Correções pequenas do back-end e do front-end~~ Feito: os itens riscados acima, das etapas 1 e 2 e da segunda leva.
- ~~Instalar como app~~ Feito: a vitrine de cada locadora e a área da equipe viram app, com botão "Instalar no celular".
- ~~Primeiros passos da locadora nova~~ Feito: cartão com 5 passos no topo de Pedidos, só para o dono.
- ~~Agenda da frota~~ Feito: 14 dias, com pedidos, bloqueios e devoluções atrasadas, para o dono e o atendente.
- ~~Adicionais~~ Feito: cadeirinha, motorista extra, entrega e outros, com preço por dia ou por aluguel.
- ~~Vistoria com fotos~~ Feito: fotos na retirada e na devolução, que o cliente vê e ninguém apaga depois do prazo.
- ~~Manutenção e multas~~ Feito: lembretes por data e km, e multas ligadas ao aluguel certo.
- Migrações novas: V16 (primeiros passos), V17 (adicionais), V18 (fotos de vistoria) e V19 (manutenção e multas).

Ficou de fora o endereço próprio por locadora (item 23 da lista), porque precisa de um domínio comprado pelo dono.

### Decisões do dono para revisar

O Claude escolheu estas, com a delegação do dono. Cada uma pode ser trocada se não servir.

- **Prazo de 48 horas da vistoria:** a foto da retirada pode ser apagada enquanto o carro está retirado. Depois da devolução, a da retirada e a da devolução podem ser apagadas até 48 horas depois de registrada a devolução. Depois disso a equipe não apaga mais nenhuma. As fotos só somem junto com o pedido: na exclusão de conta e na limpeza diária dos 5 anos, que apaga o pedido órfão (o que só tinha ficado pelo contrato), e as fotos vão junto.
- **Desconto não vale para os adicionais:** o total é as diárias, menos o desconto por período, mais os adicionais.
- **Limite de 10 adicionais conta os inativos:** um adicional não se apaga. Quem chegou a 10 precisa reaproveitar um inativo.
- **15 dias e 500 km de antecedência:** um lembrete de manutenção aparece como "vencendo" quando faltam 15 dias ou menos, ou 500 km ou menos.
- **Cliente não vê as multas:** a equipe avisa pelo WhatsApp. Multa com data no futuro é recusada. Multa em horário entre dois aluguéis fica sem pedido ("o carro estava com a locadora").
- **Agenda com 14 dias:** a tela mostra 14 dias por vez, e o dono pode andar de semana em semana.
- **Agenda com pedido em análise:** o pedido ainda em análise aparece tracejado, com o texto "em análise", junto dos aprovados.
- **Entrega no endereço como adicional simples:** é um adicional como os outros, com um valor. O site não pede o endereço da entrega.
- **Foto da retirada enviada com o pedido já devolvido:** segue a janela da devolução, e pode ser apagada até 48 horas depois do registro da devolução. Sem a hora do registro (pedido antigo), fica fixa.
- **Carro com multas não é excluído:** multa de qualquer situação conta como histórico, igual a um pedido. Ao excluir, o carro só é desativado, com o mesmo aviso de quem já teve pedidos. Os lembretes de manutenção vão junto quando o carro é excluído de vez.
- **Contrato próprio sem os adicionais:** o site não recusa um contrato próprio que não cite `{pedido.adicionais}`. A tela Locadora só avisa, quando há adicional ativo, que o total do contrato inclui adicionais que o texto não diz quais são.
- **Cliente que exclui a conta leva as fotos da vistoria:** um pedido devolvido sem contrato assinado é apagado com a conta, e as fotos da vistoria vão junto. As multas desse pedido ficam guardadas, sem o cliente. Segue a regra de que a exclusão apaga tudo menos os contratos completos. Se a locadora precisar guardar a prova de dano, a regra tem de mudar.
- **Km digitado errado:** o km atual do carro é o maior km já anotado num pedido. Um erro de digitação (por exemplo, 999999) deixa os lembretes por km sempre como "vencendo" até o pedido ser corrigido.
- **Nome do app da equipe:** o nome curto, que aparece no ícone do celular, sai "AlugaCar Equ", cortado em 12 letras. Se não agradar, é só trocar o nome curto.

## Pendências da terceira leva

Itens pequenos que as revisões da terceira leva deixaram para depois. Nenhum é grave. Cada um foi conferido no código antes de entrar aqui.

### Correções pequenas

- ~~Um erro de envio malformado que não seja de arquivo vira 400 sem ficar no log.~~ Resolvido na quarta leva: fica no log como "Envio malformado".
- ~~Falta teste de "aprovar também o cliente" com cliente bloqueado quando o pedido não pede a aprovação.~~ Resolvido na quarta leva: teste novo. Na mesma leva, o pedido de cliente bloqueado deixou de ser aprovado em qualquer caso (ver decisões da quarta leva).
- A comparação de alterações do formulário do carro depende da ordem dos campos.
- O texto de confirmação em Clientes repete a mesma informação.

### Instalar como app

- O botão "Instalar no celular" pode perder o aviso do navegador se ele chegar antes da tela estar pronta.
- ~~O servidor libera todo o caminho `/api/app/`, e deveria liberar só o manifesto e os ícones.~~ Resolvido na quarta leva: só o manifesto e os ícones são públicos; o resto de `/api/app/` pede login.
- ~~O ícone é desenhado com uma conexão do banco aberta.~~ Resolvido na quarta leva: os dados da locadora são lidos numa transação curta e o desenho fica fora dela.
- A busca da locadora está escrita em dois lugares.
- ~~O tamanho do ícone aceita zero à esquerda.~~ Resolvido na quarta leva: `icone-0192.png` dá 404.
- ~~O service worker também passa pelas chamadas da API. Convém ter um jeito de desligá-lo se der problema.~~ Resolvido na quarta leva: o service worker não passa mais pelas chamadas `/api/`, e o build com `VITE_SEM_SW=1` desinstala o worker.

### Primeiros passos

- ~~Se a leitura dos passos falha, a tela não avisa.~~ Resolvido na quarta leva: a tela avisa e oferece "Tentar de novo".
- Um teste apaga os dados lendo todas as linhas e filtrando na memória.
- Em bancos de dev novos, o passo 5 já nasce pendente.

### Agenda da frota

- ~~O subtítulo "próximos 14 dias" é fixo, e a legenda não tem "Devolvido" nem "Atrasado".~~ Resolvido na quarta leva: o subtítulo mostra o período (ex.: "10 a 23 de dezembro") e a legenda tem "Devolvido" e "Atrasado".
- ~~O dia de "hoje" fica congelado enquanto a tela está aberta.~~ Resolvido na quarta leva: a agenda acompanha a virada do dia.
- ~~Ao abrir Pedidos pela agenda, a busca e o endereço podem ficar fora de sincronia depois.~~ Resolvido na quarta leva: Pedidos acompanha o `?busca=` do endereço.
- Faltam testes de devolvido cortado à esquerda e de período futuro com carro atrasado.
- ~~Um comentário no código fala em "cache da sessão" e engana.~~ Resolvido: o comentário não existia mais; o trecho ganhou um comentário correto.

### Adicionais

- ~~O botão de ativar e desativar manda o valor como texto, sem passar pelo mesmo ajuste do formulário.~~ Resolvido na quarta leva: o botão monta o corpo pela mesma função do formulário.
- Dois adicionais com o mesmo nome podem aparecer se forem alterados ao mesmo tempo.
- ~~Alterar as datas de um pedido, sem enviar os adicionais, dá "Adicional indisponível" se um deles foi desativado depois.~~ Resolvido na quarta leva: sem a lista de adicionais, o pedido mantém os que já tinha, com o preço gravado.
- ~~Em Meus pedidos, o nome "com desconto" engana quando há adicionais.~~ Resolvido: o rótulo já era "Total"; só a variável enganosa foi renomeada.
- ~~Se a carga dos adicionais falha, a tela mostra o formulário com a lista vazia.~~ Resolvido na quarta leva: a tela avisa e não mostra o formulário enquanto a lista não carrega.
- ~~O teste do limite de 10 no front só confere a constante, e o valor "1.000,00" é recusado.~~ Resolvido na quarta leva: o limite é testado pela função `podeCriarAdicional`, e "1.000,00" é aceito (teste novo).

### Vistoria

- Meus pedidos faz uma consulta de fotos por cartão e mais uma por miniatura.
- ~~Se a lista de fotos falha, a tela não avisa.~~ Resolvido na quarta leva: a tela avisa e oferece "Tentar de novo", no cliente e na equipe.
- ~~A foto da retirada enviada com o pedido já devolvido fica fixa na hora, sem aviso na tela.~~ Resolvido na revisão final da terceira leva: a foto segue a janela de 48 horas da devolução.
- O servidor faz uma consulta a mais ao buscar a foto do cliente.

### Manutenção e multas

- ~~Um valor de multa acima do limite responde "precisa ser maior que zero".~~ Resolvido na quarta leva: a mensagem diz "O valor da multa pode ser no máximo R$ 99.999.999,99.".
- ~~Excluir um carro sem pedidos apaga as multas dele em silêncio.~~ Resolvido na revisão final da terceira leva: o carro com multas é desativado em vez de excluído.
- O "vencendo" é recalculado no front com o dia do computador, em vez de usar o do servidor.
- ~~Um lembrete novo entra fora de ordem na lista até recarregar.~~ Resolvido na quarta leva: o lembrete novo entra na ordem do servidor.
- ~~O aviso da frota é calculado duas vezes.~~ Resolvido na quarta leva: o aviso é calculado uma vez.

## Quarta leva de melhorias (dezembro de 2026)

Itens pequenos das pendências acima, todos riscados com "Resolvido na quarta leva". Em resumo: as telas avisam quando uma lista não carrega e oferecem "Tentar de novo"; agenda, manutenção, seletor de datas e painel do dia acompanham a virada do dia; a página do carro mostra o endereço de retirada; a galeria funciona pelo teclado; o service worker não passa mais pela API e pode ser desligado com `VITE_SEM_SW=1`; só o manifesto e os ícones do app ficam públicos; e entraram os testes que faltavam. Nenhuma migração nova.

### Decisões do dono para revisar

- **Pedido de cliente bloqueado não é aprovado:** o cliente bloqueado já não conseguia pedir. Se ele for bloqueado depois de pedir, a equipe não consegue mais aprovar esse pedido (aparece "Este cliente está bloqueado. Desbloqueie o cadastro antes de aprovar o pedido"), mesmo sem marcar "aprovar também o cliente". Recusar continua permitido.
- **Mudar só as datas mantém os adicionais:** se o pedido muda de datas sem mandar a lista de adicionais, ele fica com os mesmos adicionais e o preço gravado, mesmo que um tenha sido desativado ou mudado de preço depois. Só o carro é cotado de novo.
- **Pontos da galeria até 7 fotos:** com mais fotos, fica só o contador "N de M fotos", porque os pontos não cabem no celular.
- **Limite de login com mais de um servidor:** ficou como está. Só faz diferença quando o sistema rodar em mais de uma instância.

### Pendências da quarta leva

- ~~O cliente não tem tela para mudar as datas de um pedido~~ Resolvido na quinta leva: botão "Mudar datas" em Meus aluguéis, no pedido esperando resposta.
- O "Tentar de novo" não mostra "carregando" nem fica desabilitado durante a nova busca.
- Uma resposta atrasada das configurações da locadora pode sobrescrever uma alteração feita logo antes.
- Quando a lista de adicionais falha, a tela Locadora recebe a lista vazia (o aviso do contrato pode não aparecer).
- `MultaService` cria o formatador de reais a cada erro, e os imports ficaram fora de ordem.
- Não há teste automático do registro "Envio malformado" no log, nem de `useHoje` e das telas (sem jsdom).

## Revisão geral (dezembro de 2026)

Revisão do sistema inteiro: aparência, facilidade de uso e código. Resumo no README, em "✨ Revisão geral".

### Decisões do dono

- **Categoria abre direto:** tocar numa categoria da vitrine abre a lista daquela categoria.
- **Aprovar exige marcar os documentos:** o botão "Aprovar" só libera com todos os documentos que o carro pede marcados como recebidos.
- **Limites padrão:** CPF com dígito verificador; 5 cadastros por hora por IP; no máximo 90 diárias; retirada até 365 dias à frente; no máximo 3 pedidos esperando resposta por cliente.

### Pendências da revisão geral

- Testes do back em PostgreSQL com Testcontainers, quando houver Docker na máquina (hoje rodam em H2).
- Relações do JPA em LAZY, para não carregar dados que a tela não usa.
- Um componente único de busca "da minha locadora" no back, em vez de cada service conferir a locadora do token à sua maneira.
- Dividir o `ContratoService` (geração do PDF, conferência da assinatura e envio).
- Guardar as fotos fora do banco (disco ou armazenamento de arquivos).
- ~~Migrar para `createBrowserRouter` para usar `useBlocker`~~ Resolvido na quinta leva: trocar de aba ou usar o Voltar do navegador com alterações não salvas pergunta "Sair sem salvar as alterações?" (o botão Sair da equipe sai direto).
- ~~O limite de 3 pedidos esperando resposta não é atômico~~ Resolvido na quinta leva: a linha do cliente é travada antes de contar.
- ~~Os documentos marcados para aprovar são conferidos só na tela~~ Resolvido na quinta leva: o servidor recusa a aprovação sem todos os documentos que o carro pede (nada é gravado).
- ~~A vistoria fechada (depois de 48 horas) é escondida só na tela~~ Resolvido na quinta leva: o servidor recusa foto nova depois do prazo.
- Na busca de Pedidos, tocar num filtro antes de 300 ms apaga o texto que ainda não foi aplicado.
- ~~Chips de filtro (38 px) e botões compactos (40 px) estão abaixo dos 44 px~~ Resolvido na quinta leva: todos os controles têm área de toque de 44 px.
- `lock.timeout` dos travamentos não foi testado em PostgreSQL.

## Quinta leva (dezembro de 2026)

### Pendências da quinta leva

- A prévia do novo total em "Mudar datas" usa a cotação pública, que não desconta o próprio pedido: um carro ocupado só aparece ao salvar.
- Com o roteador novo, ao abrir uma tela que ainda não foi carregada a tela anterior fica visível até ela chegar, em vez do "Carregando".
- O botão "Sair" da equipe sai sem perguntar, mesmo com alterações não salvas.

## Cadastro de locadoras e privacidade (dezembro de 2026)

### Decisão do dono

- **Só o administrador da plataforma cadastra locadoras** (painel `/plataforma`); não existe cadastro aberto.

### Pendências

- A política de privacidade precisa da revisão de um advogado antes do primeiro cliente real.
- O endereço da locadora no site (slug) e o e-mail do dono não podem ser alterados pelo painel.
- A busca de dados pelo CNPJ não funciona para o CNPJ com letras: preenche-se à mão.
- Desativar uma locadora com aluguéis em andamento só avisa, não impede.
