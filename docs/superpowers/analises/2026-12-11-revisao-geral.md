# Revisão geral do AlugaCar (11/12/2026)

Cinco análises independentes: design da vitrine, design da área da equipe, detector automático (Impeccable), código do back e código do front. Este arquivo junta o que elas acharam, com onde está e a correção sugerida. É a base do plano de melhorias.

## Notas

- Vitrine do cliente: 27/40 (boa, com lacunas claras).
- Área da equipe: 24/40 (aceitável; sólida por dentro, ainda não "qualquer um consegue mexer").
- Detector: 1 aviso só (o balanço `--balanco` em `tokens.css:65`, intencional). Sem erro de console, sem estouro lateral a 375px, sem texto abaixo de 12px na vitrine. Não cobriu `/equipe` (exige login).

## Vitrine do cliente — design

| Prioridade | Problema | Onde | Correção |
|---|---|---|---|
| P1 | Página nova abre rolada no meio (o carro aparece sem foto, nome nem preço) | roteamento; não há `scrollTo` na troca de tela | levar ao topo a cada troca de endereço, mantendo a posição ao voltar |
| P1 | Tocar numa categoria no Início não abre nada; só balança | `vitrine/Inicio.jsx:124,130,173-186` | decisão do dono (ver plano) |
| P1 | Telas em branco enquanto carregam (revisão, categoria) | `RevisarPedido.jsx`, `Categoria.jsx:113-115` | esqueletos; passar o carro já carregado pelo `state` da navegação |
| P2 | Revisão longa; botão Enviar longe do total; frase de desconto que não existe | `RevisarPedido.jsx:180-280` | total junto do Enviar (barra fixa), regras recolhidas, frase do desconto só com desconto |
| P2 | Textos de processo em 12px | `.ac-nota`, `.ac-porta-chaves-texto span` | 14px para notas que explicam o processo |
| P2 | "Adicionais disponíveis" parece tocável (ícone +) e não é | `PaginaCarro.jsx:163-175` | ícone neutro |
| P2 | CPF e celular sem máscara nem limite | `DadosDoCliente.jsx:24-41` | máscara e `inputMode` numérico |
| P3 | Voltar de Entrar ignora `volta`; "Entrar" aparece com sessão de equipe; aviso de equipe sem topo; "Hatchs"; endereço da Ajuda sem mapa; lista vazia sem ação; carro ocupado sem "mudar datas"; placeholder da busca cortado; rolagem fantasma na Ajuda; balanço gira em torno de um furo que não existe | vários | ajustes pontuais |

## Área da equipe — design

| Prioridade | Problema | Onde | Correção |
|---|---|---|---|
| P1 | Cartão do pedido aprovado com 5 botões; o próximo passo ("Marcar retirada") fica cinza e o motivo em letra miúda | `PedidosAgente.jsx:584-659`, `ContratoDoPedido.jsx:84-112` | um "próximo passo" por status como botão principal, etapas escritas, o resto em "Mais ações", Cancelar afastado |
| P1 | Aprovar não lembra de conferir os documentos | `PedidosAgente.jsx:77-130`, `DetalhesPedido.jsx` | decisão do dono (ver plano) |
| P1 | Menu do celular sem Agenda e Relatório; Contratos com o ícone de Pedidos; 6 abas apertadas | `utils/equipe.js:7-16`, `LayoutEquipe` | Pedidos, Agenda, Frota, Clientes e "Mais" |
| P2 | Filtro de Clientes só olha a página carregada; sem busca por nome/CPF | `Clientes.jsx:129`, `utils/equipe.js:92` | filtro e busca no servidor |
| P2 | Locadora e Editar carro: paredes de formulário, salvamentos misturados, sem aviso ao sair, carro sem endereço próprio | `ConfiguracaoLocadora.jsx`, `Frota.jsx:31` | seções, barra "Salvar" fixa quando há mudança, aviso ao sair, `/equipe/frota/:id` |
| P2 | Nomes inconsistentes: "Esperando resposta"/"Em análise"; "Nº 01"/"Frota 1"; categoria só por cor na Frota; "Cliente novo" junto de "cliente já aprovado"; vistoria "fechada" oferecendo fotos | vários; `Frota.jsx:179` | padronizar |
| P3 | Bolinha em todo chip; dois controles marcados ao mesmo tempo; botões da agenda quebrando no celular; jargão ("/equipe/entrar", FIPE); "Excluir" com o mesmo peso de "Editar"; cancelamento não diz se o cliente é avisado | vários | ajustes pontuais |

## Código do front

| Gravidade | Problema | Onde | Correção |
|---|---|---|---|
| Importante | Nenhum error boundary: qualquer erro de render deixa a tela branca. Gatilho real: foto enviada com sessão vencida vira `null` na lista | `main.jsx:33`; `FotosDoCarro.jsx:58,74,117` | error boundary na raiz e nos dois layouts com "Recarregar"; `if (foto)` |
| Importante | Sair ou entrar com outra conta em outra aba trava esta aba em 401/403 | `services/api.js:105-122` | sessão central ouvindo o evento `storage`; 401/403 levam à entrada |
| Importante | Sessão vencida recarrega a página sem `?volta=` e perde o digitado | `services/api.js:118-121` | navegar para a entrada com `?volta=` (equipe também) |
| Importante | Bundle único de 507 kB: o cliente baixa a área da equipe e o `qrcode` | `App.jsx:1-29` | `lazy()` nas rotas da equipe e do cliente logado |
| Importante | Voltar do navegador sai da edição do carro sem perguntar | `Frota.jsx:31` | rota `/equipe/frota/:id` |
| Importante | Foco se perde ao fechar confirmações e caixas | `Confirmar.jsx`, `Clientes.jsx:28-34`, `SeletorDatas.jsx`, `FotoAmpliada.jsx`, `PedidosAgente.jsx:599-653` | um `<Folha>` único que devolve o foco |
| Menor | `requisicao` devolve `null` na sessão vencida e aparece erro em inglês | `PedidosAgente.jsx:398`, `Frota.jsx:42`, `Clientes.jsx:78`, `Contratos.jsx:35` | erro próprio `SessaoVencida` |
| Menor | Filtro e página de Pedidos não ficam no endereço | `PedidosAgente.jsx:360-363` | `searchParams` |
| Menor | "Agora" congelado em `useDatasDaVitrine` e no Relatório | `vitrine/contexto.js:18`, `Relatorio.jsx:22` | `useHoje` |
| Menor | Dois `Confirmar` diferentes; dois formatos de dinheiro; `paraCampoDataHora` morto | vários | renomear, padronizar, apagar |
| Manutenção | `PedidosAgente.jsx` 762 linhas; `componentes.css` 3.799 linhas; guarda de busca repetida ~55 vezes; folha modal copiada 5 vezes; envio de fotos duplicado; ajudantes de data e dinheiro repetidos; `pages/` mistura equipe e cliente | vários | dividir arquivos, `useCarga`, `<Folha>`, `useEnvioDeFotos`, `utils/dinheiro.js`, pastas por área, CSS por área |

## Código do back

| Gravidade | Problema | Onde | Correção |
|---|---|---|---|
| Crítico | Sem login, um script pode ocupar a frota inteira: cadastro público sem limite, CPF sem dígito verificador, sem período máximo nem limite de pedidos em análise; também permite tomar o CPF de outra pessoa | `VitrineService.java:205-235`, `regras/Cpf.java:10-15`, `RegrasAluguel.java:27-35`, `DisponibilidadeService.java:81-88`, `PedidoClienteService.java:68-74` | dígito verificador, limite de cadastro por IP, período máximo, retirada até um prazo, limite de pedidos em análise por cliente |
| Importante | Valores sem teto estouram `numeric(10,2)` e dão 500 | `RegrasAluguel.java:55-73`, `Extras.java:28-38` | período máximo e conferência do total antes de gravar (400) |
| Importante | Datas mudam 3 horas conforme o fuso da máquina do servidor | `application.properties:21` | fixar o fuso da JVM em America/Sao_Paulo |
| Importante | Logo "bomba" (PNG enorme em pixels) derruba a JVM por rota pública | `GeradorDeIcone.java:81-90,187-193`, `GeradorContratoPdf.java:107-117`, `MidiaService.java:137-144` | recusar imagens acima de ~2000 px no envio, lendo só as dimensões |
| Importante | PDF processado dentro da transação com pool de 5 conexões trava o sistema | `ContratoService.java:117-205` | ler e validar o PDF fora da transação; `lock.timeout` |
| Importante | Carro pode ser retirado duas vezes; a multa cai no cliente errado | `PedidoLocadoraService.registrarRetirada:141-162` | recusar com "O carro ainda não foi devolvido do pedido nº X" |
| Importante | Cliente troca a senha e exclui a conta sem a senha atual | `PerfilRequest.java`, `PerfilClienteService.java:66-100` | exigir senha atual com limite de tentativas |
| Importante | Vitrine pública carrega todo o histórico de devolvidos a cada busca | `VitrineService.java:183,269-271` | filtrar devolvidos antigos na consulta |
| Importante | Fotos guardadas no banco sem reduzir (até 120 MB por pedido) | `MidiaService.java:31-32`, `VistoriaService.java:33` | reduzir no envio (~1600 px) |
| Importante | Testes em H2, não em PostgreSQL | `application-test.properties` | Testcontainers com PostgreSQL (se houver Docker) |
| Menor | Erros fora do formato `{mensagem}` (405, 415, parâmetro faltando); datas extremas na agenda dão 500; N+1 na lista de clientes; caches que nunca limpam; salvar configurações pode apagar o logo novo; qualquer violação no cadastro de atendente vira "e-mail repetido" | `TratadorDeErros.java:136-140`, `AgendaService.java:64-66`, `ClienteLocadoraController.java:48-49`, `CacheExpiravel.java:33`, `ValidadorDeSessao.java:46`, `Locadora`, `EquipeService.java:85-87` | tratar cada um |
| Manutenção | Busca "da minha locadora" repetida em 7 services; `@ManyToOne` EAGER; `ContratoService` com 523 linhas; formatação de reais e paginação repetidas | vários | componente único de busca, LAZY com `@EntityGraph`, dividir `ContratoService`, utilitários |

## O que está bom (manter)

- O preço nunca some: diária, total e número de diárias em todas as telas da vitrine.
- Texto para leigo em todo o sistema ("Você ainda não paga nada", "Sim, marcar retirada").
- Identidade própria da vitrine (etiquetas de categoria, número da frota, porta-chaves).
- Devolução com prévia calculada pelo servidor e segunda confirmação quando há extras.
- Nenhum vazamento entre locadoras encontrado; reserva com trava e `@Version`; datas e dinheiro tratados com cuidado no front.
