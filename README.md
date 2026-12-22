
# 🚗 AlugaCar — Sistema de Aluguel de Carros

> [!NOTE]
> Sistema web para gestão de aluguéis de automóveis: **clientes** fazem, modificam, consultam e cancelam pedidos pela internet, e **agentes** (empresas e bancos) avaliam esses pedidos do ponto de vista financeiro e executam os contratos.

Laboratório 02 da disciplina **Desenvolvimento e Integração de Aplicações Web (DIAW)** — Engenharia de Software, PUC Minas.

## 🚧 Status do Projeto

![Status](https://img.shields.io/badge/status-concluído-brightgreen)
![Versão](https://img.shields.io/badge/versão-1.0.0-blue)
![Java](https://img.shields.io/badge/Java-25-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0-6DB33F?logo=springboot&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-3.9-C71A36?logo=apachemaven&logoColor=white)
![React](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black)
![Vite](https://img.shields.io/badge/Vite-8-646CFF?logo=vite&logoColor=white)
![Supabase](https://img.shields.io/badge/Supabase-PostgreSQL-3FCF8E?logo=supabase&logoColor=white)

---

## 📚 Índice
- [Sobre o Projeto](#-sobre-o-projeto)
- [Funcionalidades Principais](#-funcionalidades-principais)
- [Tecnologias Utilizadas](#-tecnologias-utilizadas)
- [Arquitetura](#-arquitetura)
- [Modelagem (UML)](#-modelagem-uml)
- [Instalação e Execução](#-instalação-e-execução)
- [Rotas da API](#-rotas-da-api)
- [Estrutura de Pastas](#-estrutura-de-pastas)
- [Demonstração](#-demonstração)
- [Testes](#-testes)
- [Documentações utilizadas](#-documentações-utilizadas)
- [Autor](#-autor)
- [Agradecimentos](#-agradecimentos)
- [Licença](#-licença)

---

## 📝 Sobre o Projeto

O objetivo é apoiar a gestão de aluguéis de automóveis, permitindo efetuar, cancelar e modificar pedidos pela internet.

- O sistema só pode ser usado após **cadastro prévio e autenticação** (login com usuário e senha).
- **Clientes** (usuários individuais) introduzem, modificam, consultam e cancelam pedidos de aluguel.
- **Agentes** (empresas e bancos) modificam e avaliam pedidos. Pedidos com **parecer positivo** ficam disponíveis para a **execução do contrato**.
- Do cliente são guardados RG, CPF, nome, endereço, profissão e até **3 rendimentos** (entidade empregadora + valor).
- Do automóvel são guardados matrícula, ano, marca, modelo e placa. Dependendo do contrato, o carro fica registrado como propriedade do **cliente**, da **empresa** ou do **banco**.
- O aluguel pode estar associado a um **contrato de crédito** concedido por um banco agente.

O sistema é dividido em dois subsistemas: **gestão de pedidos e contratos** (back-end Spring Boot) e **construção dinâmica das páginas web** (front-end React).

---

## ✨ Funcionalidades Principais

- 🔐 **Autenticação:** login obrigatório com usuário e senha (senhas criptografadas com BCrypt). Cliente e agente têm menus e permissões diferentes.
- 👤 **CRUD de cliente:** cadastro, consulta, edição e exclusão da conta, com até 3 rendimentos.
- 📝 **Pedidos (cliente):** criar pedido escolhendo carro e período, acompanhar o status, modificar e cancelar (enquanto estiver em análise).
- 🏦 **Avaliação (agente):** ver todos os pedidos com filtro por status, dar parecer financeiro (aprovar/reprovar) e modificar pedidos.
- 📄 **Contratos:** executar o contrato de pedidos aprovados, definindo o proprietário do carro. Bancos podem associar um **contrato de crédito** (valor e parcelas).
- 🚘 **Automóveis:** os carros disponíveis são criados automaticamente ao iniciar o sistema e aparecem para o cliente escolher no pedido.

> [!NOTE]
> **Sobre a tela de automóveis:** chegamos a desenvolver uma tela para os agentes cadastrarem, editarem e excluírem automóveis, mas por causa do prazo de entrega do trabalho decidimos retirá-la da versão final do front-end, para manter o escopo enxuto e focado no que o enunciado pede. As rotas desse cadastro continuam no back-end (`/api/agente/automoveis`) e podem ser usadas por uma tela futura.
- 👥 **Clientes:** agentes consultam os clientes e a renda total de cada um.

### 🆕 Telas da etapa 2 (visual novo)

**Vitrine do cliente** (`/l/{slug}`), no visual de chaveiros:
- início com as categorias e os carros em destaque, lista por categoria e página do carro com galeria de fotos;
- revisão do pedido (com cadastro na hora), pedido enviado, ajuda da locadora, entrar, cadastro, meus pedidos e perfil.

**Área da equipe** (`/equipe`, entrada em `/equipe/entrar`):
- **Pedidos:** avaliar, registrar retirada e devolução, cancelar;
- **Clientes:** aprovar ou bloquear;
- **Frota:** cadastrar carro, enviar até 8 fotos (a primeira é a capa), reordenar, excluir e reativar (reativar é só do dono). Carro sem pedidos nem multas é excluído de vez; carro que já teve pedidos ou multas (de qualquer situação) só é desativado e sai da vitrine. A equipe continua vendo as fotos do carro desativado;
- **Locadora:** nome, contato, endereço, intervalo entre aluguéis, regras do aluguel, logo e cor.

**Modo de aprovação** (escolhido na tela Locadora, enum `ModoAprovacao`):
- `POR_PEDIDO` ("Pedido por pedido"): a equipe aprova cada pedido;
- `POR_CLIENTE` ("Aprovar o cliente uma vez"): depois de aprovado, os pedidos do cliente já saem aprovados;
- `MISTO` ("Misto"): como o anterior, mas carros marcados com "Precisa de aprovação própria" pedem aprovação toda vez.

**Cor da locadora:** uma destas seis (enum `CorLocadora`): Azul (padrão), Vermelho, Petróleo, Verde, Roxo e Grafite.

**Fotos e logo:** só JPEG, PNG ou WebP (conferidos pelos bytes do arquivo). Foto de carro até 5 MB, até 8 por carro; logo até 1 MB. O site nunca guarda documento pessoal.

### 🚀 Melhorias rápidas (preparo para produção)

**Segurança:**
- **Limite de tentativas de login:** em 15 minutos, 5 falhas na mesma conta (CPF + locadora, ou e-mail da equipe) ou 20 falhas vindas do mesmo IP bloqueiam por 15 minutos (o limite do IP é maior porque um IP pode ser de muita gente: o Wi-Fi do balcão, a internet do celular). A tentativa seguinte recebe 429 com "Muitas tentativas. Espere 15 minutos e tente de novo.". O login certo zera o contador da conta. Os contadores ficam em memória, numa instância só.
- **Sessão se encerra na troca de senha:** trocar a senha pelo perfil, gerar senha provisória ou desativar um atendente invalida os tokens emitidos antes (401). O token novo, emitido na própria troca pelo perfil, continua valendo. Na senha provisória e na desativação, até o token emitido no mesmo segundo deixa de valer, e o atendente desativado é recusado em qualquer token.
- **E-mail da equipe em minúsculas** e senha acentuada com mais de 72 bytes recusada com mensagem (antes dava erro 500).

**Equipe e senhas:**
- **Equipe** (só o dono): cadastrar atendente (nome, e-mail e senha inicial), desativar, reativar e gerar senha provisória para atendente que esqueceu a senha (as sessões dele se encerram). O dono não pode ser desativado.
- **Esqueci minha senha:** a tela de entrar do cliente abre o WhatsApp da locadora. A equipe gera uma **senha provisória** em Clientes (8 caracteres, aparece uma única vez, nunca vai para o log) e manda pelo WhatsApp.

**Dia a dia da equipe:**
- **Painel do dia** em Pedidos: retiradas hoje, devoluções hoje e pedidos esperando resposta; cada número filtra a lista.
- **Aviso de pedido novo:** o menu "Pedidos" mostra quantos estão em análise (atualiza a cada 60 s) e o título da aba ganha o prefixo "(N) ".
- **Lembrete de retirada:** pedido aprovado com retirada em até 2 dias ganha o botão "Lembrar pelo WhatsApp". Se o dia passar e o carro não for retirado, o botão vira "Perguntar se ainda quer".
- **Bloqueio do carro por datas** (dono e atendente), com motivo, por exemplo "Revisão". O carro bloqueado não aparece como livre nem aceita pedido nessas datas; um bloqueio não pode cobrir pedido em análise, aprovado ou retirado.
- **QR code da vitrine** na tela Locadora (só o dono), com o botão "Baixar QR code (PNG)", gerado no navegador.

**Vitrine e área do cliente:**
- A aba do navegador mostra o nome e o logo da locadora (na equipe, "{locadora} · Equipe").
- Meus pedidos separa "Próximos" e "Anteriores".

### 🧩 Segunda leva de melhorias

**Minha conta (equipe):** o dono e o atendente têm a tela `/equipe/conta`, que abre pelo botão "Minha conta" no topo, ao lado de "Sair" (no celular, só o ícone). Ali a pessoa troca a própria senha informando a senha atual e a nova (6 a 72 bytes). A troca encerra as outras sessões e devolve um token novo, então quem trocou continua logado. A senha atual tem o mesmo limite de tentativas do login: 5 erros em 15 minutos bloqueiam por 15 minutos e a tentativa seguinte recebe 429 com "Muitas tentativas. Espere 15 minutos e tente de novo.". A senha atual certa zera o contador.

**Regras claras do aluguel** (tela Locadora, seção "Regras do aluguel"). Cada locadora configura:
- **Combustível na devolução:** `MESMO_NIVEL` (padrão), `TANQUE_CHEIO` ou `SEM_REGRA`;
- **Quilometragem:** livre (padrão) ou com limite por dia (de 50 a 2000 km) e valor por km excedente (R$);
- **Franquia do seguro** (R$) e **taxa por hora de atraso** (R$), as duas opcionais.

As regras aparecem na página do carro e na revisão do pedido, numa caixa "Regras do aluguel" com frases simples ("Devolva com o mesmo nível de combustível", "Quilometragem livre", "Até 200 km por dia; acima disso, R$ 0,80 por km", "Franquia do seguro: R$ 2.000,00", "Atraso: R$ 25,00 por hora"). Uma regra sem valor não aparece. Elas entram no contrato pelos campos `{regras.combustivel}`, `{regras.km}`, `{regras.franquia}` e `{regras.atraso}` (o contrato padrão ganhou uma cláusula com eles; o contrato próprio da locadora só os usa se ela os inserir). As regras ficam **gravadas no pedido** quando ele é criado: se a locadora mudar a regra depois, o pedido já feito continua com a regra combinada. Pedido antigo, sem regras gravadas, não mostra a seção. Locadoras que já existiam ficam no padrão: mesmo nível de combustível, km livre, sem franquia nem taxa.

**Desconto por período longo** (tela Locadora, "Desconto para aluguel longo"): percentual de 0 a 50% a partir de 7 diárias e a partir de 30 diárias, os dois opcionais. Vale o maior desconto aplicável, e a faixa que deu o desconto (7 ou 30) fica gravada no pedido. O cálculo é um só (`RegrasAluguel.valorTotal`) e a vitrine, a revisão, o pedido e o comprovante mostram a linha "Desconto de 10% (7 diárias ou mais): −R$ 90,30". O desconto vale só para pedidos novos: os que já existiam não mudam de valor. Alterar um pedido em análise só na observação mantém o preço gravado; mudar o carro ou as datas faz um novo cálculo.

**Pagamento, Pix e comprovante:**
- O pedido tem a situação de pagamento `A_COMBINAR` (padrão) ou `PAGO`, com a data em `pagoEm`. A equipe marca "Marcar como pago" ou "Desfazer pagamento" no cartão do pedido, com confirmação. Só dá para marcar como pago um pedido aprovado, retirado ou devolvido; desfazer vale em qualquer situação. O site **não processa pagamento**: só registra.
- A locadora cadastra a chave Pix (até 120 caracteres) na tela Locadora. Com chave cadastrada, e o pedido aprovado e ainda não pago, o cliente vê "Pague pelo Pix" com a chave e o botão "Copiar chave". A chave não vai para a resposta da equipe.
- O cliente abre o **comprovante** do pedido em `/l/{slug}/pedido/{id}/comprovante` (link no cartão de Meus aluguéis), com a locadora, o número, o carro, as datas, as diárias, o desconto, o total, a caução, as regras daquele momento e a situação. O botão "Imprimir ou salvar em PDF" usa a impressão do navegador (folha A4 com margem).

**Km, combustível e extras:**
- Ao registrar a **retirada**, a equipe pode informar o km do painel e o nível de combustível (`VAZIO`, `UM_QUARTO`, `METADE`, `TRES_QUARTOS` ou `CHEIO`). Ao registrar a **devolução**, informa os mesmos dois dados, além da data e hora reais. Tudo é opcional: sem corpo, a retirada funciona como antes. O km da devolução não pode ser menor que o da retirada.
- **Km excedente:** com limite de km, o site calcula km rodado menos (limite por dia × diárias contratadas), nunca negativo, e o valor extra. Sem km nos dois momentos, não há cálculo.
- **Atraso:** com taxa de atraso, o site calcula as horas entre a devolução prevista e a real, arredondadas para cima, e o valor extra.
- **Combustível:** com regra de combustível, aparece "Combustível abaixo do combinado" quando o nível da devolução é menor que o exigido. **Não há cobrança automática de combustível.**
- Os extras usam as regras **gravadas no pedido**, ficam gravados nele e entram no resumo da devolução ("Km excedente: 120 km = R$ 96,00", "Atraso: 3 h = R$ 75,00"), com o total dos extras e o total geral.

**Relatório do mês** (só o dono, `/equipe/relatorio`): escolha de mês e ano e, para a locadora, o **faturamento** (soma do total mais os extras dos pedidos devolvidos com devolução real naquele mês), o **número de aluguéis devolvidos** e a **ocupação por carro ativo** (dias alugados no mês ÷ dias do mês, em %, da maior para a menor). Contam os pedidos aprovados, retirados e devolvidos que cruzam o mês; um carro ainda não devolvido conta só até a devolução prevista. São 3 consultas, sem importar o tamanho da frota. No computador, o "Relatório" fica na barra lateral; no **celular** o acesso é pelo link "Ver o relatório do mês" na tela **Locadora**, porque 7 abas não cabem na barra a 375 px.

### 🧰 Terceira leva de melhorias

**Correções pequenas:** aprovar um pedido "e o cliente" não desbloqueia mais um cliente bloqueado (dá 400 e o pedido continua em análise); foto de carro desativado ou de locadora inativa dá 404; envio de arquivo sem a parte `arquivo` responde 400 no formato `{ "mensagem": ... }`; senha nova igual à atual é recusada; o contrato próprio igual ao padrão é reconhecido mesmo com fim de linha diferente. No front: o clique duplo no envio do pedido e do cadastro é barrado, o telefone com 55 ganha o "+", o cliente bloqueado mostra "Desbloquear", "Trocar senha" não grava campos editados, as fotos do carro travam durante o envio, "Voltar para a lista" pergunta antes de descartar, bloqueios já terminados saem da lista e o aviso de sucesso de Pedidos some ao trocar o filtro.

**Instalar como app:** cada locadora vira um app com o nome e o logo dela (manifesto e ícones 192 e 512 gerados pelo servidor), e a equipe tem o app "AlugaCar Equipe". O botão "Instalar no celular" fica na tela Ajuda da vitrine e na tela Locadora; no iPhone aparece a explicação de "Adicionar à Tela de Início". Há um service worker mínimo, que não guarda nada em cache e só vale no build de produção.

**Primeiros passos da locadora nova** (só o dono): um cartão no topo de Pedidos com 5 passos (logo, WhatsApp, primeiro carro, fotos e revisão das configurações), com barra de progresso. Some quando os 5 estão feitos, e o dono pode escondê-lo.

**Agenda da frota** (`/equipe/agenda`, dono e atendente): 14 dias a partir de hoje, com "Semana anterior", "Próxima semana" e "Hoje". No computador é uma grade com uma linha por carro; no celular, uma lista por carro. Mostra pedidos (aprovado e retirado cheios, em análise tracejado), bloqueios e a devolução atrasada, que vai até hoje com a etiqueta "Atrasado". Tocar num pedido abre Pedidos já buscando o número. São 3 consultas, sem importar o tamanho da frota. No celular, o acesso é pelo link "Ver a agenda da frota" na tela Frota.

**Adicionais** (seção "Adicionais" na tela Locadora, só o dono): até 10 por locadora, com nome, valor, cobrança por dia ou por aluguel e situação ativo ou inativo. O cliente marca os que quer na revisão do pedido. O total é a soma das diárias, menos o desconto, mais os adicionais: **o desconto por período não vale para os adicionais**. Os adicionais escolhidos ficam gravados no pedido, então mudar o adicional depois não muda pedidos antigos. Aparecem no cartão da equipe, em Meus aluguéis, no comprovante e no contrato (campo `{pedido.adicionais}`). A página do carro na vitrine mostra os disponíveis.

**Vistoria com fotos** (botão "Vistoria" no pedido retirado ou devolvido): até 12 fotos por momento ("Na retirada" e "Na devolução"), com até 5 MB, em JPEG, PNG ou WebP. Fotos da devolução só com o pedido devolvido. A foto da retirada pode ser apagada enquanto o carro está retirado; depois da devolução, a da retirada e a da devolução podem ser apagadas até 48 horas depois do registro da devolução (pedido devolvido sem a hora do registro já tem a vistoria fixa). Depois disso as fotos ficam fixas: a equipe não apaga mais. O cliente vê as fotos em Meus aluguéis, só para leitura. As fotos não são públicas: precisam do login e seguem o pedido. Somem junto quando o pedido é apagado: na exclusão de conta e na limpeza diária dos 5 anos, que apaga o pedido que só tinha ficado por causa do contrato.

**Manutenção e multas** (na página do carro, em Frota): lembretes de troca de óleo, revisão, licenciamento, seguro ou outro, por data e/ou km, com o aviso "vencendo" quando faltam 15 dias ou 500 km. As multas são registradas com data e hora, descrição e valor, e o site acha sozinho o aluguel daquele momento, com o botão "Avisar pelo WhatsApp". O cliente não vê as multas no site. O painel de Pedidos mostra "lembretes vencendo" e "multas pendentes", e a lista da Frota marca cada carro com as etiquetas "Manutenção vencendo" e "Multa pendente". Carro com multa não é excluído, só desativado (a multa é histórico, como um pedido).

### 🧹 Quarta leva de melhorias

**Avisos de carga:** fotos da vistoria, primeiros passos, adicionais e configurações da locadora avisam "Não foi possível carregar ..." com o botão "Tentar de novo", em vez de mostrar uma lista vazia.

**Telas abertas de um dia para o outro:** a agenda, a manutenção, o seletor de datas da vitrine e o painel do dia passam para o dia novo sem recarregar. A agenda mostra o período por extenso (ex.: "10 a 23 de dezembro") e a legenda tem "Devolvido" e "Atrasado".

**Vitrine:** a página do carro mostra "Retirada e devolução" com o endereço da locadora e o link "Ver no mapa". A galeria troca a foto com ← → e tem pontos "Foto N de M" (até 7 fotos), e volta para a primeira foto ao trocar de carro.

**Servidor e app:** só o manifesto e os ícones do app da equipe são públicos; ícone com zero à esquerda dá 404; o ícone é desenhado fora da transação do banco; o service worker não passa pelas chamadas `/api/`. Multa acima de R$ 99.999.999,99 tem mensagem própria, e bloqueio em carro de outra locadora dá 404.

**Pedidos:** pedido de cliente bloqueado não é aprovado, mesmo sem "aprovar também o cliente" (recusar continua valendo). Na API, mudar só as datas de um pedido (sem mandar a lista de adicionais) mantém os adicionais dele com o preço gravado; ainda não há tela para isso.

### ✨ Revisão geral

**Vitrine:** tocar numa categoria abre a lista dela; a página do carro abre no topo e o voltar mantém a posição; esqueletos enquanto carrega. Na revisão do pedido, uma barra fixa mostra "Enviar pedido · R$ X" e diz o que falta para enviar; CPF e celular são formatados ao digitar (colar com "+55" também funciona); a senha tem "Mostrar"; e o que foi preenchido continua lá ao voltar do WhatsApp (a senha nunca é guardada).

**Equipe:** no celular, o menu de baixo tem Pedidos, Agenda, Frota, Clientes e "Mais". Pedidos e Clientes buscam por nome ou CPF (em Pedidos, até 6 números é o número do pedido), e o filtro fica no endereço. Cada pedido mostra um só botão principal com o próximo passo e as etapas escritas ("feito" / "ainda não"). Para aprovar, a equipe marca cada documento recebido pelo WhatsApp, com o botão "Pedir documentos pelo WhatsApp". O carro tem endereço próprio (`/equipe/frota/:id`). A tela Locadora tem seções que abrem e fecham, a barra "Salvar alterações" só aparece com mudança, e sair da página com algo não salvo avisa.

**Segurança e estabilidade:** CPF com dígito verificador, 5 cadastros por hora por IP, no máximo 90 diárias, retirada até 365 dias à frente e 3 pedidos esperando resposta por cliente. Trocar a senha e excluir a conta pedem a senha atual. Retirada não deixa o carro sair duas vezes. Fotos grandes são reduzidas no servidor (1600 px) e imagens gigantes são recusadas. O PDF do contrato é gerado fora da transação do banco. Duas pessoas salvando a locadora ao mesmo tempo recebem um aviso, em vez de uma apagar a outra. Erros da API sempre vêm como `{mensagem}`.

**Front:** um erro numa tela mostra "Algo deu errado nesta tela." em vez de página em branco; a sessão vencida leva ao login e volta para a mesma página; as telas carregam sob demanda (o pacote inicial caiu de 511 para 324 kB) e o CSS foi dividido por área.

### 🖐️ Quinta leva

**Regras no servidor:** aprovar um pedido exige todos os documentos que o carro pede marcados como recebidos (o servidor confere; nada é guardado). A vistoria recusa foto depois das 48 horas da devolução registrada. Dois pedidos do mesmo cliente ao mesmo tempo não passam do limite de 3 esperando resposta.

**Alterações não salvas:** na edição do carro e na tela Locadora, trocar de aba, usar o Voltar do navegador ou fechar a página pergunta "Sair sem salvar as alterações?".

**Mudar datas:** em Meus aluguéis, o pedido esperando resposta tem o botão "Mudar datas", que mostra o novo total antes de salvar.

**Toque no celular:** botões, chips e links têm área de toque de pelo menos 44 px.

### 🏢 Cadastro de locadoras e privacidade

**Painel da plataforma** (`/plataforma`): só o administrador do AlugaCar entra, com e-mail e senha da configuração do servidor (`ADMIN_EMAIL` e `ADMIN_SENHA`), nunca do banco. Ele:

- cadastra a locadora com o dono dela. O CNPJ preenche nome e endereço; o CNPJ com letras é aceito, mas sem essa busca;
- entrega ao dono o endereço do site e a senha provisória, que aparece uma vez só, com um botão para mandar pelo WhatsApp;
- desativa e reativa uma locadora. Desativada, a vitrine sai do ar e a equipe e os clientes saem na hora; nada é apagado;
- gera uma senha nova para o dono que esqueceu a dele.

O administrador não acessa pedidos, clientes nem contratos das locadoras. Trocar `ADMIN_SENHA` e reiniciar o servidor encerra as sessões abertas do painel.

**Política de privacidade** (`/l/{slug}/privacidade`): o que o site guarda, para quê, por quanto tempo e os direitos do cliente pela LGPD, com o nome e o contato da locadora. O link fica na Ajuda, no cadastro e em Meu perfil. O texto descreve o que o sistema faz; quem for usar o site de verdade deve pedir a revisão de um advogado. Se o sistema passar a guardar outro dado, atualize `frontend/src/vitrine/Privacidade.jsx`.

### 📑 Contrato de locação (etapa 3)

O contrato é assinado pelo **gov.br**, sem custo para a locadora. O site gera o PDF e confere o que volta assinado.

Fluxo, quando a locadora exige contrato (opção "Exigir contrato", ligada por padrão):

1. O pedido é **aprovado**.
2. O cliente informa endereço, CNH (11 dígitos) e RG. O site gera o PDF com o código do contrato. Esses três dados **só existem dentro do PDF**: não vão para tabela nem para log.
3. O cliente baixa o PDF, assina em https://assinador.iti.br com a conta gov.br e envia o arquivo.
4. A locadora baixa a versão do cliente, assina e envia a versão final.
5. Com as duas assinaturas, o contrato fica **completo** e o cliente pode baixá-lo. Sem contrato completo, a equipe **não consegue marcar a retirada**.
6. Se a assinatura for no papel, a equipe usa **"assinado no balcão"** e a retirada é liberada do mesmo jeito.

Situações do contrato: `AGUARDANDO_CLIENTE`, `ASSINADO_CLIENTE`, `COMPLETO` e `ASSINADO_BALCAO`.

Regras:
- **Tamanho:** o arquivo enviado pode ter no máximo **10 MB**. Mensagem: "O contrato pode ter no máximo 10 MB".
- **Tipo:** só PDF, conferido pelos bytes iniciais (`%PDF-`), nunca pelo nome.
- **Conferência:** o site guarda o SHA-256 do arquivo gerado. O arquivo enviado tem de ser o mesmo contrato, só com a assinatura a mais. Se o gov.br regravar o arquivo, a conferência é feita pelo código do contrato impresso no PDF, e isso fica registrado.
- **Download:** nunca por rota pública. O cliente só baixa os pedidos dele e a equipe só os da locadora dela. A resposta sai como `application/pdf` com `Cache-Control: private, no-store`.
- **Texto do contrato:** a locadora pode usar o contrato padrão ou escrever o próprio, na tela Locadora. O texto usa campos como `{cliente.nome}` e `{pedido.total}`; campo desconhecido é recusado.
- **Guarda de 5 anos:** o contrato assinado fica guardado por 5 anos, contados do dia da devolução real, da devolução prevista ou do cancelamento. Contrato que ficou pela metade é apagado quando o pedido é cancelado.
- **Exclusão de conta:** se o cliente excluir a conta, os pedidos com contrato assinado ficam, sem o cliente, até o fim dos 5 anos. A locadora acha esses contratos pela busca. Os outros pedidos são apagados.
- **Limpeza:** todo dia às 3h30 (horário de Brasília) o site apaga os contratos que passaram dos 5 anos e os pedidos que só ficaram por causa deles.

Fluxo de status do pedido:

```
EM_ANALISE ──(agente aprova)──> APROVADO ──(agente executa contrato)──> CONTRATADO
     │
     ├──(agente reprova)──> REPROVADO
     └──(cliente cancela)──> CANCELADO
```

---

## 🛠️ Tecnologias Utilizadas

### 💻 Front-end
- **Biblioteca:** React 19
- **Rotas:** React Router
- **Build Tool:** Vite
- **Estilização:** CSS puro, com o visual novo da etapa 2 (sistema em [`DESIGN.md`](DESIGN.md)): fonte Sora, carros como chaveiros e a cor da marca trocável por locadora
- **Ícones:** SVG no estilo [Lucide](https://lucide.dev/) (componente `Icone.jsx`)
- **Comunicação com a API:** `fetch` (arquivo `src/services/api.js`)

### 🖥️ Back-end
- **Linguagem:** Java (JDK 25)
- **Framework:** Spring Boot 4.0.x (Spring MVC, Spring Data JPA, Spring Security, Bean Validation)
- **Build e dependências:** Apache Maven
- **Banco de dados:** PostgreSQL (hoje local; o Supabase fica para quando o produto for vendido)
- **ORM:** Hibernate (JPA)
- **Autenticação:** Spring Security com HTTP Basic + BCrypt

---

## 🏗️ Arquitetura

O projeto segue a arquitetura **MVC** em camadas:

| Camada | Onde fica | Responsabilidade |
|---|---|---|
| **View** | `frontend/src` (React) | Telas que o usuário vê; chamam a API |
| **Controller** | `backend/.../controller` | Recebe as requisições HTTP e devolve JSON |
| **Service** | `backend/.../service` | Regras de negócio (quem pode fazer o quê) |
| **Repository** | `backend/.../repository` | Acesso ao banco com Spring Data JPA |
| **Model** | `backend/.../model` | Entidades que viram tabelas no PostgreSQL |

Pacotes de apoio: `dto` (dados de entrada/saída da API, sem expor a senha), `exception` (erros tratados e devolvidos como `{ "mensagem": "..." }`) e `config` (segurança e dados iniciais).

**Autenticação:** a tela de login envia `login:senha` em Base64 para `GET /api/auth/me`. Se estiver certo, o front guarda essas credenciais e as manda no cabeçalho `Authorization: Basic ...` em todas as próximas requisições. O Spring Security confere a senha e libera as rotas de acordo com o perfil (`/api/cliente/**` só para CLIENTE e `/api/agente/**` só para AGENTE).

**Integração front ↔ back:** o Vite redireciona tudo que começa com `/api` para `http://127.0.0.1:8080`, ou para a porta de `API_PORT` (proxy em `vite.config.js`), então não há problema de CORS no desenvolvimento.

---

## 📐 Modelagem (UML)

Todas as versões dos diagramas estão em [`docs/diagramas`](docs/diagramas), junto com a explicação do que mudou entre elas. As [histórias de usuário](docs/historias-de-usuario.md) estão em `docs/`.

| Casos de uso (v2) | Classes (v2) | Pacotes (v2) |
|:---:|:---:|:---:|
| <img src="docs/diagramas/v2/casos-de-uso.png" width="260"> | <img src="docs/diagramas/v2/classes.png" width="260"> | <img src="docs/diagramas/v2/pacotes.png" width="260"> |

---

## 🔧 Instalação e Execução

### Pré-requisitos
- **JDK 25** (ex.: Eclipse Temurin 25)
- **Apache Maven 3.9+**
- **Node.js** 20.19+ ou 22.12+ (com npm)
- **PostgreSQL** (local, ver "Banco local" abaixo). Uma conta no **Supabase** só será necessária quando o produto for vendido

### 🔑 Variáveis de Ambiente (back-end)

Copie `backend/.env.example` para `backend/.env` (ele está no `.gitignore`) e preencha. Os nomes das variáveis:

| Variável | Para que serve |
|---|---|
| `JWT_SECRET` | segredo do token de login (gere com `openssl rand -base64 48`); vale em qualquer banco |
| `SUPABASE_DB_URL` | endereço JDBC do banco no Supabase (só quando usar o Supabase) |
| `SUPABASE_DB_USER` | usuário do banco no Supabase |
| `SUPABASE_DB_PASSWORD` | senha do banco no Supabase |
| `ADMIN_EMAIL` | e-mail de quem entra no painel `/plataforma`; vazio = painel desligado |
| `ADMIN_SENHA` | senha do painel, de 12 a 72 caracteres; vazia = painel desligado |
| `FIPE_TOKEN` | token da API da FIPE (nomes e códigos dos carros); opcional, sem ele a consulta tem limite menor |

> [!IMPORTANT]
> O arquivo `.env` está no `.gitignore` e **não** deve ir para o GitHub.

### 🗄️ Banco de dados
Hoje o projeto usa o **PostgreSQL local**, com o perfil `local` (veja "Banco local" abaixo). O **Supabase** fica para quando o produto for vendido; nesse caso basta preencher as variáveis `SUPABASE_DB_*` e subir sem o perfil `local`.

As tabelas são criadas pelas migrações do Flyway em `backend/src/main/resources/db/migration` (V1 a V19, incluindo a V8.1). Os dados de exemplo (V900, em `db/dev`) só entram no perfil `dev`. Não é preciso criar tabelas à mão.

### 🧪 Dados de exemplo (perfil dev)

Para ver o sistema com dados, suba o back-end com o perfil `dev`:

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Isso carrega a **Locadora Estrela** (fictícia), com 8 carros. Para usar o banco local, junte o perfil `local`: `-Dspring-boot.run.profiles=dev,local`. Endereço da vitrine: slug `estrela`.

| Perfil | Login | Senha |
|---|---|---|
| Dono | `dono@estrela.test` | `123456` |
| Atendente | `atendente@estrela.test` | `123456` |
| Cliente | CPF `12345678900` | `123456` |
| Administrador (`/plataforma`) | `admin@alugacar.test` | `admin-de-teste` |

Esses dados existem **apenas no perfil dev**; no perfil padrão (produção) nada disso é criado.

#### Banco local (sem Supabase, o que usamos hoje)

Para rodar tudo na própria máquina, com PostgreSQL instalado pelo Homebrew:

```bash
brew install postgresql@17
brew services start postgresql@17
/opt/homebrew/opt/postgresql@17/bin/createdb alugacar
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev,local
```

O perfil `local` usa `jdbc:postgresql://localhost:5432/alugacar` com o usuário do sistema. O `backend/.env` ainda precisa ter `JWT_SECRET`.

### 🚀 Publicar

O `Dockerfile` junta site e servidor num pacote só. O passo a passo, a comparação de hospedagens e a cópia de segurança do banco estão em [docs/publicar.md](docs/publicar.md).

### ⚡ Como executar

**Terminal 1 — back-end**
```bash
cd backend
mvn spring-boot:run
```
API em `http://localhost:8080`.

**Terminal 2 — front-end**
```bash
cd frontend
npm install
npm run dev
```
Aplicação em `http://localhost:5173`.

Se o service worker der problema, faça o build com `VITE_SEM_SW=1 npm run build`: o site deixa de registrá-lo e desinstala o que já estava no navegador. Sem ele, o navegador deixa de oferecer a instalação como app.

**Se a porta 8080 estiver ocupada** (por outro projeto, por exemplo), suba o back-end em outra porta e diga ao proxy do Vite qual é, com a variável `API_PORT` (padrão 8080):

```bash
# Terminal 1
cd backend
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081

# Terminal 2
cd frontend
API_PORT=8081 npm run dev
```

O proxy do Vite usa `xfwd: true`, que manda o IP de quem usa o navegador no `X-Forwarded-For`. O back-end só confia nesse cabeçalho quando a conexão vem de loopback ou de rede privada (`server.forward-headers-strategy=native`); sem isso o limite de login por IP veria sempre o IP do proxy. **Em produção**, o proxy na frente do back-end também precisa mandar o `X-Forwarded-For`.

---

## 🔌 Rotas da API

| Método | Rota | Quem acessa | Descrição |
|---|---|---|---|
| POST | `/api/auth/cadastro` | público | Cadastro de cliente |
| GET | `/api/auth/me` | logado | Dados do usuário logado (usado no login) |
| GET / PUT / DELETE | `/api/cliente/perfil` | cliente | Consultar, alterar e excluir a própria conta |
| GET / POST | `/api/cliente/pedidos` | cliente | Listar e criar pedidos; o POST aceita `adicionais: [ids]` (os adicionais ativos da locadora) |
| PUT | `/api/cliente/pedidos/{id}` | cliente | Modificar pedido; aceita `adicionais: [ids]` (sem o campo, mantém os que já estão) |
| PATCH | `/api/cliente/pedidos/{id}/cancelar` | cliente | Cancelar pedido |
| GET | `/api/automoveis` | logado | Listar automóveis |
| POST | `/api/plataforma/login` | público | Entrada do administrador da plataforma; devolve o token |
| GET / POST | `/api/plataforma/locadoras` | administrador | Listar as locadoras; cadastrar uma com o dono (a resposta traz a senha provisória, uma vez só) |
| PATCH | `/api/plataforma/locadoras/{id}/ativo` | administrador | Desativar ou reativar a locadora |
| POST | `/api/plataforma/locadoras/{id}/senha-do-dono` | administrador | Gerar senha provisória para o dono |
| GET | `/api/plataforma/cnpj/{cnpj}` | administrador | Dados da empresa pelo CNPJ (BrasilAPI) |
| GET | `/api/l/{slug}/automoveis/{id}` | público | Detalhe do carro na vitrine, com as fotos e os `adicionais` ativos da locadora |
| GET | `/api/l/{slug}/fotos/{fotoId}` | público | Foto de um carro da locadora (404 se não for dela, se o carro estiver desativado ou a locadora inativa) |
| GET | `/api/l/{slug}/logo` | público | Logo da locadora |
| GET | `/api/locadora/automoveis?page=&size=` | equipe | Listar a frota; cada carro traz as fotos, `lembretesVencendo` e `multasPendentes` |
| DELETE | `/api/locadora/automoveis/{id}` | equipe | Excluir o carro (204); com pedidos ou multas só desativa e devolve o carro (200) |
| GET | `/api/locadora/automoveis/{id}/fotos/{fotoId}` | equipe | Bytes da foto para as telas da equipe, também de carro desativado (cache privado; 404 se não for do carro ou da locadora) |
| POST | `/api/locadora/automoveis/{id}/fotos` | equipe | Enviar foto do carro (campo `arquivo`) |
| PUT | `/api/locadora/automoveis/{id}/fotos/ordem` | equipe | Reordenar as fotos (a primeira é a capa) |
| DELETE | `/api/locadora/automoveis/{id}/fotos/{fotoId}` | equipe | Apagar uma foto |
| POST | `/api/locadora/automoveis/{id}/reativar` | dono | Reativar carro desativado |
| GET / PUT | `/api/locadora/configuracoes` | equipe | Ler e salvar as configurações (cor, modo de aprovação, regras do aluguel, desconto por período e chave Pix) |
| GET | `/api/locadora/configuracoes/cores` | equipe | As cores que a locadora pode escolher |
| PUT / DELETE | `/api/locadora/configuracoes/logo` | equipe | Enviar, trocar ou remover o logo (campo `arquivo`) |
| PATCH | `/api/locadora/clientes/{id}/situacao` | equipe | Aprovar ou bloquear cliente |
| POST / PUT / DELETE | `/api/agente/automoveis[/{id}]` | agente | Manter automóveis (sem tela no front-end, ver observação acima) |
| GET | `/api/agente/clientes` | agente | Listar clientes |
| GET | `/api/agente/pedidos` | agente | Listar todos os pedidos |
| PUT | `/api/agente/pedidos/{id}` | agente | Modificar pedido |
| PATCH | `/api/agente/pedidos/{id}/avaliacao` | agente | Aprovar/reprovar com parecer |
| POST | `/api/agente/pedidos/{id}/contrato` | agente | Executar contrato (e crédito, se banco) |
| POST | `/api/cliente/pedidos/{id}/contrato` | cliente | Gerar o PDF do contrato (corpo: `endereco`, `cnh`, `rg`) |
| POST | `/api/cliente/pedidos/{id}/contrato/assinado` | cliente | Enviar o PDF assinado (campo `arquivo`, até 10 MB) |
| GET | `/api/cliente/pedidos/{id}/contrato` | cliente | Baixar o contrato completo (404 se ainda não estiver completo) |
| GET | `/api/locadora/pedidos/{id}/contrato?versao=cliente\|final` | equipe | Baixar a versão do cliente (para assinar) ou a final |
| POST | `/api/locadora/pedidos/{id}/contrato/assinado` | equipe | Enviar o PDF assinado pela locadora (campo `arquivo`, até 10 MB) |
| PATCH | `/api/locadora/pedidos/{id}/contrato/balcao` | equipe | Marcar o contrato como assinado no balcão |
| GET | `/api/locadora/contratos?busca=&page=` | equipe | Buscar contratos assinados (nº do pedido, CPF, nome ou placa), 20 por página |
| GET | `/api/locadora/configuracoes/contrato/padrao` | equipe | Texto do contrato padrão |
| POST | `/api/l/{slug}/login` | público | Login do cliente; 429 depois de 5 falhas na conta ou 20 no IP (ver limite de login) |
| POST | `/api/equipe/login` | público | Login da equipe; mesmo limite |
| GET | `/api/locadora/equipe` | dono | Listar a equipe da locadora |
| POST | `/api/locadora/equipe` | dono | Cadastrar atendente (`nome`, `email`, `senha`) |
| PATCH | `/api/locadora/equipe/{id}/ativo` | dono | Desativar ou reativar atendente (corpo: `ativo`); o dono não pode ser desativado |
| POST | `/api/locadora/equipe/{id}/senha-provisoria` | dono | Gerar a senha provisória de um atendente (a senha sai só nesta resposta; para o próprio dono dá 400) |
| POST | `/api/locadora/clientes/{id}/senha-provisoria` | equipe | Gerar a senha provisória do cliente (a senha sai só nesta resposta) |
| GET | `/api/locadora/pedidos/resumo-do-dia` | equipe | Números do painel do dia (retiradas, devoluções, pedidos esperando resposta, lembretes de manutenção vencendo e multas pendentes) |
| GET | `/api/locadora/pedidos?status=&dia=retirada\|devolucao&numero=&page=` | equipe | Listar pedidos (`numero` busca um pedido só); `status` é uma lista separada por vírgula e `dia` (só os de hoje) vale no lugar dele |
| GET | `/api/locadora/automoveis/{id}/bloqueios` | equipe | Listar os bloqueios do carro |
| POST | `/api/locadora/automoveis/{id}/bloqueios` | equipe | Bloquear o carro entre duas datas (`inicio`, `fim`, `motivo`) |
| DELETE | `/api/locadora/automoveis/{id}/bloqueios/{bloqueioId}` | equipe | Remover um bloqueio |
| GET | `/api/locadora/conta` | equipe | Dados de quem está logado (Minha conta) |
| PUT | `/api/locadora/conta/senha` | equipe | Trocar a própria senha (`senhaAtual`, `senhaNova`); devolve um token novo; 429 depois de 5 senhas atuais erradas em 15 min |
| PATCH | `/api/locadora/pedidos/{id}/retirada` | equipe | Registrar a retirada; corpo opcional com `km` e `combustivel` |
| PATCH | `/api/locadora/pedidos/{id}/devolucao` | equipe | Registrar a devolução (`devolucaoReal`; `km` e `combustivel` opcionais); calcula os extras |
| PATCH | `/api/locadora/pedidos/{id}/pagamento` | equipe | Marcar o pedido como pago ou desfazer (corpo: `pago`); 400 se o pedido não está aprovado, retirado nem devolvido |
| GET | `/api/locadora/relatorio?ano=&mes=` | dono | Relatório do mês: faturamento, aluguéis devolvidos e ocupação por carro |
| GET | `/api/l/{slug}/manifest.webmanifest` | público | Manifesto do app da locadora |
| GET | `/api/l/{slug}/icone-{tamanho}.png` | público | Ícone do app da locadora (192 ou 512) |
| GET | `/api/app/equipe.webmanifest` | público | Manifesto do app da equipe |
| GET | `/api/app/icone-{tamanho}.png` | público | Ícone do app da equipe (192 ou 512) |
| GET | `/api/locadora/primeiros-passos` | dono | Os 5 passos da locadora nova e quantos estão feitos |
| PUT | `/api/locadora/primeiros-passos/oculto` | dono | Esconder o cartão de primeiros passos |
| GET | `/api/locadora/agenda?inicio=&dias=` | equipe | Agenda da frota; `dias` de 7 a 31, fora disso dá 400 |
| GET / POST / PUT | `/api/locadora/adicionais[/{id}]` | dono | Listar, criar e alterar adicionais (não se apaga, só se desativa) |
| GET / POST | `/api/locadora/pedidos/{id}/vistoria` | equipe | Listar e enviar fotos de vistoria (campos `arquivo` e `momento`) |
| GET / DELETE | `/api/locadora/pedidos/{id}/vistoria/{fotoId}` | equipe | Ver ou apagar uma foto de vistoria (400 depois do prazo: 48 horas depois do registro da devolução) |
| GET | `/api/cliente/pedidos/{id}/vistoria[/{fotoId}]` | cliente | Ver as fotos da vistoria do próprio pedido |
| GET / POST | `/api/locadora/automoveis/{id}/manutencao` | equipe | Listar e criar lembretes de manutenção |
| PATCH | `/api/locadora/automoveis/{id}/manutencao/{lembreteId}/concluir` | equipe | Concluir um lembrete |
| DELETE | `/api/locadora/automoveis/{id}/manutencao/{lembreteId}` | equipe | Apagar um lembrete |
| GET / POST | `/api/locadora/automoveis/{id}/multas` | equipe | Listar e registrar multas (data no futuro dá 400) |
| PATCH | `/api/locadora/automoveis/{id}/multas/{multaId}` | equipe | Mudar a situação da multa |

---

## 📂 Estrutura de Pastas

```
.
├── README.md
├── .gitignore
├── docs/
│   ├── historias-de-usuario.md
│   ├── images/                    # prints da aplicação
│   └── diagramas/
│       ├── README.md              # o que mudou entre as versões
│       ├── v1/                    # modelagem inicial (.png)
│       └── v2/                    # modelagem revisada (.png)
├── backend/                       # Spring Boot (Maven)
│   ├── pom.xml
│   ├── .env.example
│   └── src/main/
│       ├── resources/application.properties
│       └── java/br/pucminas/aluguelcarros/
│           ├── AluguelCarrosApplication.java
│           ├── config/            # SecurityConfig, DadosIniciais
│           ├── controller/        # rotas da API
│           ├── dto/               # objetos de entrada e saída
│           ├── exception/         # erros e TratadorDeErros
│           ├── model/             # entidades JPA
│           ├── repository/        # Spring Data JPA
│           └── service/           # regras de negócio
└── frontend/                      # React + Vite
    ├── package.json
    ├── vite.config.js             # proxy /api -> localhost:8080
    └── src/
        ├── App.jsx                # rotas das páginas
        ├── main.jsx
        ├── index.css
        ├── components/            # Navbar, Rodape, CabecalhoPagina, DetalhesPedido, FormCliente, FormPedido, StatusBadge, Mensagem, Icone, RotaProtegida
        ├── pages/                 # Login, Cadastro, Perfil, MeusPedidos, PedidosAgente, Clientes
        ├── services/api.js        # chamadas ao back-end
        └── utils/formatar.js      # moeda (R$) e datas
```

---

## 🎥 Demonstração

| Login | Cadastro de cliente |
|:---:|:---:|
| <img src="docs/images/login.png" width="400"> | <img src="docs/images/cadastro.png" width="400"> |

| Pedidos do cliente | Meu perfil (CRUD) |
|:---:|:---:|
| <img src="docs/images/pedidos-cliente.png" width="400"> | <img src="docs/images/perfil.png" width="400"> |

| Pedidos do agente | Banco executando contrato com crédito |
|:---:|:---:|
| <img src="docs/images/pedidos-agente.png" width="400"> | <img src="docs/images/executar-contrato.png" width="400"> |

| Clientes (agente) |
|:---:|
| <img src="docs/images/clientes.png" width="400"> |

---:|:---:|
| <img src="docs/images/login.png" width="400"> | <img src="docs/images/cadastro.png" width="400"> |

| Pedidos do cliente | Meu perfil (CRUD) |
|:---:|:---:|
| <img src="docs/images/pedidos-cliente.png" width="400"> | <img src="docs/images/perfil.png" width="400"> |

| Banco executando contrato com crédito | Pedido contratado |
|:---:|:---:|
| <img src="docs/images/executar-contrato.png" width="400"> | <img src="docs/images/pedidos-agente.png" width="400"> |

---

## 🧪 Testes

Testes automáticos: `mvn test` em `backend/` (banco H2, em memória) e `npm test` em `frontend/`. Para rodar os do servidor no PostgreSQL, o banco do site publicado: `createdb alugacar_teste` uma vez e depois `scripts/testar-no-postgres.sh`.

Roteiro de teste manual (fluxo completo):

1. Abrir `http://localhost:5173` → deve ir para o login (rotas protegidas).
2. **Cadastre-se** como cliente com 1 a 3 rendimentos → fazer login.
3. Em **Meus pedidos**, criar um pedido → status **Em análise**.
4. Modificar e depois criar outro pedido e cancelá-lo → status **Cancelado**.
5. Sair e entrar como `banco` / `123456` → **Avaliar** o pedido com um parecer → **Aprovado**.
6. **Executar contrato** informando proprietário, valor do crédito e parcelas → **Contratado**.
7. Entrar de novo como cliente → ver o status **Contratado** com os dados do contrato e do crédito.
8. Entrar como `locadora` → ao executar contrato não aparecem os campos de crédito (só bancos concedem crédito; a API também bloqueia).

---

## 🔗 Documentações utilizadas
- [Spring Boot](https://docs.spring.io/spring-boot/index.html)
- [Spring Security](https://docs.spring.io/spring-security/reference/index.html)
- [Spring Data JPA](https://docs.spring.io/spring-data/jpa/reference/index.html)
- [Supabase](https://supabase.com/docs)
- [React](https://react.dev/)
- [React Router](https://reactrouter.com/)
- [Vite](https://vite.dev/)
- [PlantUML](https://plantuml.com/)

---

---

## 🤖 Uso de Inteligência Artificial

A inteligência artificial foi utilizada como ferramenta de apoio durante o desenvolvimento do projeto, principalmente para:

- **Geração de ícones:** auxílio na criação de alguns ícones utilizados na interface.
- **Documentação:** auxílio na elaboração e organização deste README.
- **Correção de bugs:** apoio na identificação e correção de alguns bugs e comportamentos inesperados durante o desenvolvimento.

A IA foi utilizada como recurso complementar, com revisão e validação das alterações realizadas pela equipe.

---

## 👥 Autor

| Nome | GitHub | LinkedIn | E-mail |
|---|---|---|---|
| João Pedro Silva Dantas | [joaodantas-eng](https://github.com/joaodantas-eng) | [joaopedrosdantas](https://www.linkedin.com/in/joaopedrosdantas/) | joaopedrosilvadantas3@gmail.com |

---

## 🙏 Agradecimentos
- **[Engenharia de Software PUC Minas](https://www.instagram.com/engsoftwarepucminas/)** — pelo suporte institucional.
- **Prof. João Paulo Carneiro Aramuni** — pela orientação na disciplina e pelo template de README.

---

## 📄 Licença

Este projeto é distribuído sob a **[Licença MIT](https://github.com/joaopauloaramuni/laboratorio-de-desenvolvimento-de-software/blob/main/LICENSE)**.
