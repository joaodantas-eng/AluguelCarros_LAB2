# Pendências depois da etapa 1

Itens que as revisões da etapa 1 encontraram e deixaram para depois. Nenhum é grave. Estão agrupados por quando convém resolver.

## Decisões do dono do produto

Decididas em 24/11/2026:

- **Atendente e diária:** não bloquear. O atendente continua podendo excluir um carro sem pedidos e cadastrar de novo.
- **Exclusão de conta do cliente:** apagar tudo, inclusive os pedidos encerrados. Fica como está hoje.

Em aberto:

- **Cadastro revela CPF:** a mensagem "Já existe uma conta com este CPF" é útil para o leigo, mas revela que a pessoa é cliente da locadora.

## Antes de produção

- Limite de tentativas de login por IP e por conta (`/api/l/{slug}/login`, `/api/equipe/login`).
- Senha acentuada com mais de 72 bytes dá erro 500. Correção: checar `getBytes(UTF_8).length > 72` antes do BCrypt, em `VitrineService` e `PerfilClienteService`.
- O token continua válido depois de trocar a senha ou de excluir a conta.
- O e-mail da equipe não é guardado em minúsculas. Normalizar no login e no cadastro de equipe.
- As falhas da FIPE, do CEP e do CNPJ não são registradas no log, então não há rastro de cota estourada ou de queda.
- `FIPE_TOKEN` não está documentado num `.env.example`.

## Antes da vitrine nova (etapa 2)

- Muitas consultas por página (N+1): os relacionamentos `@ManyToOne` e o `@ElementCollection` do Automovel carregam tudo de uma vez (EAGER). Isso afeta a lista da vitrine e a lista de pedidos da equipe.
- A FIPE preenche nomes crus, como "GM - Chevrolet" e "ONIX HATCH 1.0 12V Flex 5p Mec.". Simplificar antes de mostrar ao cliente.
- O carro desativado não tem como ser reativado. Além disso, pedidos em análise ou aprovados desse carro ficam travados para o cliente.
- Corrida rara: excluir um carro sem pedidos ao mesmo tempo que alguém faz um pedido nele pode dar erro 500.
- O CEP malformado no login, a ordenação instável com diárias iguais e a FIPE 404 que vira 503 são detalhes de mensagem.

## Qualidade do código (sem efeito para o usuário)

- `AuthController` e `ClienteLocadoraController` têm a lógica no próprio controller, sem service.
- `PedidoResponse.paraEquipe` monta o record duas vezes.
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
  - logado na área errada vai para o login em vez da sua tela.
- A seção "Banco de dados" do README está desatualizada.
- O `index.css` antigo usa a fonte Roboto. A vitrine nova troca para Sora (DESIGN.md).
