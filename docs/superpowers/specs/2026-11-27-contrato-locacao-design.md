# Contrato de locação assinado pelo gov.br

Data: 27/11/2026. Projeto: AlugaCar, um site de aluguel de carros para várias locadoras, white-label. O back-end é Spring Boot 4 com Java 25 e PostgreSQL; o front é React 19 com Vite.

## Por quê

Hoje o pedido é aprovado, e o cliente retira o carro sem nenhum contrato registrado no site. Se o carro voltar com problema, ou se o cliente descumprir alguma regra, a locadora não tem um documento assinado para se defender ou cobrar.

As reclamações mais comuns do setor no Reclame Aqui reforçam esse risco: cobrança indevida, cobrança por dano e divergência de valores. Um contrato com valores, datas e regras, assinado pelas duas partes, protege a locadora e também o cliente.

## Objetivo

Depois que a locadora aprova o pedido, o cliente e a locadora assinam pelo gov.br um contrato gerado pelo site. A retirada só é liberada com as duas assinaturas. O contrato fica guardado com segurança no site.

**Sucesso:** uma pessoa leiga consegue, pelo celular, baixar o contrato, assinar no gov.br e anexar o arquivo, com a ajuda de uma tela que explica cada passo. Depois, numa disputa, a locadora encontra o contrato assinado em poucos cliques.

## Decisões do dono do produto (27/11/2026)

1. **Momento:** o contrato começa depois que o pedido é aprovado, em qualquer modo de aprovação.
2. **Assinatura:** pelo assinador gratuito do gov.br, que é uma assinatura eletrônica avançada pela Lei 14.063/2020. O site não assina nada. Ele gera o PDF e recebe de volta os PDFs assinados.
3. **Ordem:** o cliente assina primeiro e anexa. Depois, a locadora baixa essa versão, assina pelo gov.br com a conta da pessoa responsável e anexa a versão final.
4. **Retirada:** só pode ser registrada com as duas assinaturas.
5. **Guarda:** o contrato assinado fica no site, de forma segura. Isso é uma exceção à regra "documentos só pelo WhatsApp". O dono aceitou a exceção porque a locadora precisa do contrato numa disputa. Se não desse para guardar com segurança, a alternativa seria o WhatsApp.
6. **Exclusão de conta:** o contrato assinado continua guardado mesmo quando o cliente exclui a conta. O resto é apagado como hoje.
7. **Texto do contrato:** o site traz um contrato padrão de locação, e o dono ajusta o texto no painel.
8. **Dados que o site não tem:** endereço, número da CNH e RG do cliente são preenchidos por ele na hora de gerar o contrato. Esses dados vão só para dentro do PDF e não ficam salvos no perfil nem em nenhuma tabela.
9. **Cliente que não consegue assinar pelo gov.br:** a equipe pode marcar, só naquele pedido, "Contrato assinado no balcão" (no papel). O site registra quem marcou e quando, e isso também libera a retirada. É a única exceção à assinatura pelo gov.br. (Proposta aceita pelo dono em 27/11/2026: "pode deixar assim".)
10. **Sem prazo automático:** se o contrato não estiver completo até o dia da retirada, o pedido não é cancelado sozinho. Ele fica parado até a locadora decidir.
11. **Busca depois da exclusão de conta:** o nome e o CPF do cliente ficam guardados junto do contrato completo, só para a equipe conseguir buscar por eles numa disputa. A finalidade é a mesma da guarda do contrato.
12. **Só o contrato completo fica guardado:** se o pedido é cancelado ou a conta é excluída antes de o contrato completar, os PDFs incompletos são apagados, porque têm endereço, CNH e RG e não servem como prova. Das versões intermediárias de um contrato completo fica só a impressão digital (hash).

## Como funciona

### Do lado do cliente

Os passos acontecem num cartão do pedido em "Meus aluguéis", ou numa tela própria aberta a partir dele.

1. **Pedido aprovado sem contrato:** aparece "Assinar contrato".
2. **Formulário:** o cliente preenche endereço completo, número da CNH e RG. Toca em "Gerar contrato" e o site devolve o PDF preenchido para baixar.
3. **Instruções:** uma tela explica, em linguagem simples, como assinar no gov.br:
   - abrir o assinador do gov.br;
   - entrar com a conta gov.br, que precisa ser nível prata ou ouro;
   - escolher o PDF baixado;
   - assinar;
   - baixar o arquivo assinado.
   A tela tem o link para o assinador e uma nota para quem não tem conta prata ou ouro: como subir de nível, ou falar com a locadora pelo WhatsApp.
4. **Envio:** o cliente toca em "Enviar contrato assinado" e escolhe o PDF.
   - Se o PDF não tem assinatura, aparece "Este contrato ainda não foi assinado".
   - Se é outro documento, que não é o contrato deste pedido, aparece uma mensagem clara.
5. **Esperando a locadora:** o cartão mostra "Contrato assinado por você. Falta a assinatura da locadora."
6. **Contrato completo:** o cartão mostra "Contrato assinado" e o botão "Baixar contrato".

### Do lado da equipe

- **Na lista de pedidos:** cada pedido aprovado mostra a situação do contrato, com uma destas etiquetas:
  - "Aguardando o cliente";
  - "Assinado pelo cliente — falta a locadora";
  - "Contrato completo";
  - "Assinado no balcão".
- **Assinado no balcão:** o botão "Marcar como assinado no balcão", com confirmação, serve para quando o cliente não consegue usar o gov.br. O site registra quem marcou e quando.
- **Buscar contrato:** a equipe acha um contrato completo pelo número do pedido, pelo nome ou CPF do cliente, ou pela placa, mesmo depois que o cliente excluiu a conta.
- **Assinado pelo cliente:** a equipe baixa o PDF, assina no gov.br e anexa a versão final em "Enviar contrato com nossa assinatura".
- **Na retirada:** "Registrar retirada" fica bloqueado enquanto o contrato não está completo nem marcado como assinado no balcão, com o motivo visível. O back-end também recusa a retirada nesse caso.
- **Validação oficial:** a tela tem o link para o validador do governo (validar.iti.gov.br), para quem quiser conferir.

### No painel do dono (tela Configuração da locadora)

- **Seção "Contrato":** mostra o contrato padrão para editar, numa área de texto.
  - O texto tem campos automáticos entre chaves, por exemplo `{cliente.nome}`, `{carro.placa}` e `{pedido.total}`.
  - Ao lado do texto, aparece a lista dos campos disponíveis.
- **Prévia:** mostra o contrato preenchido com dados de exemplo.
- **"Voltar ao contrato padrão".**
- **Aviso fixo:** "Este é um modelo de partida. Peça a um advogado para revisar antes de usar."

## O contrato padrão

O site entrega um modelo de contrato de locação de veículo para pessoa física, em português claro, com as cláusulas habituais:

- partes;
- objeto (o carro);
- prazo e horários;
- preço, diárias e forma de pagamento combinada com a locadora;
- caução;
- uso do veículo e condutores;
- combustível e conservação;
- multas e infrações no período;
- avarias, sinistro e franquia;
- atraso na devolução;
- cancelamento;
- proteção de dados;
- foro.

As regras de aluguel que o dono já escreve no painel (`regrasAluguel`) entram como um anexo ou uma cláusula do contrato.

**Campos que o site preenche:**

- **Locadora:** nome, CNPJ e endereço.
- **Carro:** marca, modelo, ano, cor, placa e número da frota.
- **Pedido:** número, retirada, devolução, diárias, valor da diária, total, caução e itens incluídos.
- **Cliente:** nome e CPF, que vêm do sistema; endereço, CNH e RG, que vêm do formulário.
- **Data de geração.**

Um campo sem valor (por exemplo, carro sem caução) sai num texto neutro, como "não se aplica", nunca em branco ou com as chaves.

## Segurança e guarda

- **Onde fica:** os PDFs ficam no banco, como bytea, no mesmo padrão das fotos.
  - Nunca há rota pública. Só baixam o cliente dono do pedido e a equipe da locadora do pedido, os dois papéis.
  - A resposta do download não pode ser guardada em cache compartilhado (`Cache-Control: private, no-store`).
- **Impressão digital:** cada PDF recebido tem o SHA-256 gravado. O hash aparece para a equipe junto do contrato.
- **Imutável:** depois de completo, o contrato não pode ser substituído nem apagado pelo cliente nem pela equipe.
  - Antes de completar, o cliente pode reenviar a versão dele enquanto a locadora não assinou.
- **Histórico:** de cada versão (gerada, assinada pelo cliente, final) ficam a data, a hora, quem enviou e a impressão digital. Só o PDF final fica guardado até os 5 anos. Os PDFs intermediários são apagados quando o contrato completa (decisão 12).
- **Prazo de guarda:** 5 anos depois da devolução do carro, ou do cancelamento. Depois disso o contrato é apagado automaticamente. (Escolha do Claude: é o prazo do CDC para reclamações e cobranças; a LGPD pede um prazo definido.)
- **Exclusão de conta do cliente:** os contratos assinados e os pedidos a que eles pertencem ficam, para a locadora achar. O resto da conta é apagado como hoje.
  - Login, celular e perfil são apagados. A situação do cliente não aparece mais na equipe.
  - O nome e o CPF ficam copiados junto do contrato completo, para busca (decisão 11). `pedidos_aluguel.cliente_id` precisa aceitar vazio nesses pedidos.
  - Os contratos incompletos da conta são apagados.
  - O pedido guardado não deve mais permitir login nem ações do cliente.
- **Dados do formulário:** endereço, CNH e RG não são gravados em nenhuma tabela. Eles existem só dentro dos PDFs.
- **Envio:** a mesma checagem de tipo por magic bytes usada nas fotos, aceitando só PDF.
  - Limite de tamanho de 10 MB (escolha do Claude), conferido no front e no back, com mensagem clara.
- **Isolamento:** uma locadora nunca vê contrato de outra. Isso tem teste, como já existe para pedidos e fotos.

## Conferências na hora do envio

- **Tem assinatura:** o PDF precisa ter ao menos uma assinatura digital (dicionário `/Sig` com `ByteRange`). A versão final precisa ter ao menos duas.
- **É o contrato deste pedido:** o arquivo assinado precisa conter o PDF que o site gerou. O assinador do gov.br assina por atualização incremental, então o arquivo original fica preservado dentro do assinado.
  - O builder confirma esse comportamento com um PDF assinado de verdade.
  - Se confirmar: a revisão assinada mais antiga precisa ter o mesmo hash do PDF gerado, ou o arquivo assinado precisa começar com os bytes do PDF gerado.
  - Se não confirmar: conferir pelo menos o número do pedido e um código do contrato impressos no texto, e registrar a limitação.
- **Não valida oficialmente:** o site não valida a cadeia de certificados do ICP-Brasil nem do gov.br. Para isso existe o validador oficial, com link na tela.

## Fora de escopo

- O site não assina por ninguém e não integra com a API do gov.br. O cliente e a locadora usam o assinador do gov.br por fora.
- Não há outras formas de assinatura além do gov.br e da exceção "assinado no balcão" (nada de certificado A1/A3 no site nem "Li e aceito").
- O contrato não é editado por pedido. O texto é por locadora e o preenchimento é automático.
- Não há vistoria com fotos, pagamento nem cobrança. São ideias separadas da lista de melhorias.

## Anti-objetivos (fracasso mesmo que funcione)

- Contrato acessível por link público, ou por outra locadora.
- Endereço, CNH ou RG guardados fora do PDF.
- Um contrato completo que alguém consiga trocar ou apagar.
- Um cliente leigo travado sem saber o que fazer na etapa do gov.br.
- A retirada registrada sem as duas assinaturas.

## Casos que precisam funcionar

- O cliente gera o contrato duas vezes, por exemplo com um erro no endereço. Vale o último gerado. O PDF assinado precisa bater com ele.
- A locadora edita o texto do contrato depois que um cliente já gerou o dele. O contrato daquele pedido não muda. Cada PDF gerado é uma foto do texto daquele momento.
- O pedido é cancelado antes de completar o contrato. O contrato fica parado, sem ações, e entra na regra dos 5 anos.
- O carro é desativado (os pedidos são cancelados) com o contrato em andamento. O efeito é o mesmo do cancelamento.
- O cliente manda o PDF gerado sem assinar, ou um PDF de outro pedido. A mensagem diz claramente o que houve.
- O cliente exclui a conta com um contrato completo. O contrato continua acessível para a equipe da locadora.

## Decisões deixadas para quem constrói

- **Biblioteca de PDF:** a sugestão é Apache PDFBox, que gera o PDF e lê as assinaturas. Pode ser outra, desde que a assinatura incremental do gov.br não seja quebrada.
- **Visual do PDF:** simples e legível, com o logo da locadora no topo quando houver. O texto vem do modelo da locadora.
- **Banco:** os nomes das tabelas e a migração (V6) ficam com quem constrói. Mantenha DEFAULT nas colunas novas, porque o seed V900 roda fora de ordem.
- **Contrato opcional:** a locadora pode desligar "Exigir contrato pelo site", e aí nada muda no fluxo de hoje. O padrão é ligado. (Escolha do Claude: algumas locadoras assinam no papel no balcão.)
- **Limpeza dos 5 anos:** uma rotina agendada (`@Scheduled`) diária é suficiente.
