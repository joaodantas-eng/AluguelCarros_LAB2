# Publicar o AlugaCar

O site e o servidor vão juntos num pacote só (o `Dockerfile`), no mesmo endereço. O banco é um PostgreSQL à parte.
Nada disto foi contratado ainda: criar as contas, pagar e publicar são decisões do dono do projeto.

## 1. Onde hospedar

Preços vistos nos sites oficiais em 22/12/2026, em dólar, sem imposto nem variação do câmbio. Confira antes de contratar.

| Opção | Site (1 GB ou mais) | Banco | Total por mês | Onde fica | Observação |
|---|---|---|---|---|---|
| **Fly.io** (recomendada para começar) | ~US$ 11 | US$ 4 (plano Developer) | **~US$ 15** | São Paulo | cópia automática só do último dia: faça a sua (seção 4) |
| Fly.io, banco maior | ~US$ 11 | US$ 38 + US$ 0,28 por GB (plano Basic) | ~US$ 49 | São Paulo | cópias de 10 dias e suporte |
| Railway | US$ 5 de assinatura, com US$ 5 de uso incluído; memória a US$ 10 por GB | cobrado pelo uso | varia com o uso, ~US$ 10 a 20 (estimativa) | EUA, Europa ou Ásia (não há no Brasil) | |
| Render | US$ 25 (2 GB; o de US$ 7 tem 512 MB, pouco para Java) | US$ 6 a 19 | ~US$ 31 a 44 | EUA, Europa ou Ásia (não há no Brasil) | |
| Supabase (só o banco) | — | US$ 25; no grátis o banco pausa após 1 semana sem uso | some a hospedagem do site | | cópia diária de 7 dias no pago |

**Recomendação: Fly.io com o banco Developer.** É a mais barata das que conferi, e site e banco ficam em São Paulo (mais
rápido, e os dados dos clientes ficam no Brasil). O preço do site é o de 1 GB (US$ 6,70) vezes 1,615, o acréscimo de São
Paulo. Quando houver locadoras pagando, vale passar o banco para o Basic, por causa das cópias e do suporte.

O pacote é comum: serve em qualquer hospedagem que aceite Docker. Só o `fly.toml` é da Fly.

## 2. Variáveis

| Variável | Obrigatória | O que é |
|---|---|---|
| `DATABASE_URL` | sim | endereço do banco (`postgres://usuario:senha@servidor:5432/banco`). A hospedagem costuma criar sozinha. No lugar dela valem as três `SUPABASE_DB_*` |
| `JWT_SECRET` | sim | segredo dos logins: `openssl rand -base64 48`. Trocar desconecta todo mundo |
| `ADMIN_EMAIL`, `ADMIN_SENHA` | para usar o `/plataforma` | sua entrada no painel que cadastra locadoras; senha de 12 a 72 caracteres |
| `CABECALHO_DO_IP` | só na Fly.io (já está no `fly.toml`) | onde a hospedagem informa o IP do visitante |
| `FIPE_TOKEN` | não | aumenta o limite de consultas à FIPE |
| `PORT` | não | a hospedagem define; sem ela, 8080 |

**Nunca** use os perfis `dev` ou `local` no site publicado: eles criam usuários com senha conhecida.

> Em outra hospedagem, confira o IP do visitante: se ela não manda o IP real no fim do `X-Forwarded-For`, todos contam
> como um visitante só, e 20 senhas erradas de qualquer pessoa bloqueiam o login de todo mundo por 15 minutos.

## 3. Passo a passo na Fly.io

Faça na pasta do projeto. Os comandos são da documentação da Fly; este roteiro ainda não foi executado numa conta real.

1. Crie a conta em <https://fly.io> e cadastre o cartão.
2. Instale o programa e entre:
   ```bash
   brew install flyctl
   ```
   ```bash
   fly auth login
   ```
3. Escolha o nome do site e troque o `app` do `fly.toml` por ele. Nos comandos abaixo, troque `alugacar` também:
   ```bash
   fly apps create alugacar
   ```
4. Crie o banco em São Paulo. **Aqui começa a cobrança.** Anote o ID e o endereço que aparecerem (ele tem a senha):
   ```bash
   fly mpg create --name alugacar-banco --region gru --plan dev-256
   ```
5. Ligue o banco ao site (isso cria a `DATABASE_URL`):
   ```bash
   fly mpg attach ID_DO_BANCO -a alugacar
   ```
6. Guarde os segredos. Escolha o e-mail e a senha do painel e anote num gerenciador de senhas:
   ```bash
   fly secrets set --stage -a alugacar JWT_SECRET="$(openssl rand -base64 48)" ADMIN_EMAIL="seu-email" ADMIN_SENHA="sua-senha-longa"
   ```
7. Publique, com uma máquina só. As tabelas são criadas sozinhas:
   ```bash
   fly deploy --ha=false
   ```
8. Confira: `https://alugacar.fly.dev/api/saude` responde `ok`; em `/plataforma`, entre e cadastre a primeira locadora;
   abra a vitrine dela no celular.
9. Domínio próprio (opcional, pago à parte num registrador como o registro.br): `fly certs add www.seudominio.com.br` e
   crie no registrador o registro que o comando mostrar.

**Use uma máquina só.** O limite de tentativas de login fica na memória do servidor; com duas, cada uma contaria separado.

### Atualizar o site

```bash
(cd backend && mvn test) && scripts/testar-no-postgres.sh && (cd frontend && npm test && npm run lint)
```

Com tudo passando, faça uma cópia do banco (seção 4) e rode `fly deploy`. O site fica fora do ar por alguns segundos.

Se a versão nova der problema, `fly releases --image` lista as anteriores e `fly deploy --image ENDERECO_DA_IMAGEM` volta
uma delas. Isso não desfaz mudança no banco: se a versão nova alterou tabelas, restaure também a cópia.

## 4. Cópia de segurança

O arquivo tem CPF, telefone e contratos: guarde em lugar protegido (disco criptografado ou nuvem sua) e não mande por
mensagem. Quem exclui a conta some do banco, mas continua nas cópias antigas até elas saírem; por isso o script mantém só
as 30 últimas.

1. Num terminal, abra o caminho até o banco e deixe aberto:
   ```bash
   fly mpg proxy ID_DO_BANCO
   ```
2. Em outro, faça a cópia (usuário, senha e banco são os do endereço que apareceu na criação):
   ```bash
   DATABASE_URL='postgres://USUARIO:SENHA@localhost:16380/BANCO' scripts/copiar-banco.sh
   ```

Ela vai para `~/copias-alugacar`. **Faça todo dia em que houver movimento**: no plano Developer, a Fly só guarda a cópia do
último dia. O `pg_dump` do computador precisa ser da mesma versão do banco ou mais nova.

### Restaurar

Crie um banco novo e vazio (nunca por cima do atual), abra o `proxy` para ele e rode:

```bash
DATABASE_URL='postgres://USUARIO:SENHA@localhost:16380/BANCO' scripts/restaurar-banco.sh ~/copias-alugacar/ARQUIVO.dump
```

Confira os dados e só então ligue o site ao banco novo. Ensaie isso uma vez antes de ter clientes: cópia que nunca foi
restaurada não é garantia.

## 5. Antes de abrir para clientes de verdade

- [ ] Advogado revisou a política de privacidade e o modelo de contrato.
- [ ] Um contrato assinado de verdade no gov.br foi testado do começo ao fim.
- [ ] A cópia do banco foi feita e restaurada uma vez.
- [ ] O aluguel completo foi testado no celular, no endereço publicado.
