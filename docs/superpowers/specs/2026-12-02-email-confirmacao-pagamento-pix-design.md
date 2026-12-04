# E-mail de confirmação de pagamento PIX

Data: 2026-12-02
Serviços afetados: `conectaestetica-microservico-pagamento` (pagamento) e `conectaestetica-plataforma` (plataforma)

## Objetivo

Quando um pagamento PIX for aprovado, o aluno recebe um e-mail confirmando o pagamento, com os dados do curso e da turma.

Critérios de sucesso:

- Um e-mail por pagamento aprovado, mesmo que a aprovação seja detectada mais de uma vez (webhook repetido, ou webhook e consulta de status ao mesmo tempo).
- O e-mail sai tanto quando a aprovação chega pelo webhook quanto quando é detectada pela consulta de status do front.
- Uma falha no envio do e-mail não afeta a consulta de status nem o webhook.

## Escopo

Dentro:

- Evento `pagamento.aprovado` publicado pelo pagamento no RabbitMQ.
- Consumo do evento e envio do e-mail pela plataforma, com proteção contra e-mail repetido.
- `notificationUrl` opcional na criação do PIX, para o Mercado Pago chamar o webhook.

Fora:

- E-mail de cancelamento ou expiração.
- Padrão outbox no pagamento (garantir a publicação com o RabbitMQ fora do ar).
- Correção dos testes da plataforma que não compilam (`CursoServiceTest`, `MatriculaServiceTest`).
- Teste de ponta a ponta com o Mercado Pago.
- Variáveis `MAIL_*` e `FRONTEND_URL`, que já faltam em `infra/plataforma/compose.yml` (problema anterior a esta mudança: sem `FRONTEND_URL` a plataforma não sobe por esse compose).
- Prazo de expiração do PIX (hoje 10 min, abaixo do mínimo de 30 min documentado pelo Mercado Pago).

## Decisões

| Decisão | Motivo |
|---|---|
| O JavaMail fica só na plataforma; o pagamento publica um evento | A plataforma já tem o JavaMail configurado e é dona dos dados do e-mail (aluno, curso, turma, endereço). O pagamento só tem `idTurma`, `idUsuario` e `valor`. Evita duplicar credenciais SMTP e acoplar o pagamento às tabelas da plataforma. |
| A mensagem leva só identificadores, valor e data de aprovação | A plataforma busca os dados no momento do envio, então o e-mail sai com os dados atuais da turma. |
| O evento é publicado só na transição para aprovado, decidida pelo `UPDATE` condicional | O banco garante que só uma chamada recebe "1 linha alterada". Resolve webhook repetido e webhook + consulta simultâneos sem lock na aplicação. |
| Consumidor idempotente na plataforma (tabela com `id_pagamento` como chave), gravado depois do envio | Evita e-mail repetido quando o RabbitMQ entrega a mesma mensagem de novo. Gravar depois do envio prefere um e-mail repetido (janela de milissegundos) a um e-mail perdido. |
| Sem outbox | O RabbitMQ roda no mesmo host do MySQL e o fluxo de criação do PIX já depende dele. Custo (tabela com script manual, agendador, confirmações de publicação) maior que o ganho hoje. |

## Fluxo

```mermaid
sequenceDiagram
    participant MP as Mercado Pago
    participant Front
    participant Pag as Pagamento
    participant DB as MySQL
    participant MQ as RabbitMQ
    participant Plat as Plataforma
    participant SMTP as Gmail SMTP

    alt webhook
        MP->>Pag: POST /api/webhook (data.id)
        Pag->>MP: GET payment
    else consulta de status
        Front->>Pag: GET /api/pagamentos/status/{idTurma}/{idUsuario}
        Pag->>MP: GET payment
    end
    Pag->>DB: UPDATE status ... WHERE status não final
    alt 1 linha alterada e status = approved
        Pag->>MQ: pagamento.aprovado
    end
    MQ->>Plat: pagamento.aprovado.queue
    Plat->>DB: já enviado? (confirmacao_pagamento_enviada)
    Plat->>DB: busca usuário e turma (curso, endereço)
    Plat->>SMTP: envia e-mail
    Plat->>DB: grava id_pagamento como enviado
```

## Contrato da mensagem

- Exchange: `pagamentos.exchange` (topic, já existe).
- Routing key: `pagamento.aprovado`.
- Fila (declarada pela plataforma, que consome): `pagamento.aprovado.queue`, durável, com dead-letter para `pagamentos.dlx` e routing key `pagamento.aprovado.dlq`.
- DLQ: `pagamento.aprovado.dlq`, ligada a `pagamentos.dlx` (direct, já existe).
- Corpo (JSON, `Jackson2JsonMessageConverter` nos dois lados, como no `pagamento.criado`):

| Campo | Tipo | Origem |
|---|---|---|
| `idPagamento` | Long | `pagamento.id` |
| `idTurma` | Long | `pagamento.id_turma` |
| `idUsuario` | Long | `pagamento.id_usuario` |
| `valor` | BigDecimal | `pagamento.valor` (valor cobrado) |
| `dataAprovacao` | OffsetDateTime | `date_approved` do Mercado Pago |

Ordem de deploy: a plataforma precisa subir antes (ou junto) do pagamento, porque é ela que cria a fila. Mensagem publicada antes de a fila existir é descartada pela exchange.

## Pagamento

Arquivos novos:

- `dto/PagamentoAprovadoMessage` (record com os campos do contrato).
- `messaging/PagamentoAprovadoPublisher`: publica na exchange com a routing key `pagamento.aprovado`. Captura `AmqpException`, registra erro no log com o `idPagamento` e não relança.

Alterações:

- `PagamentoService.consultarStatusPagamento`: guarda o retorno de `atualizarStatusSeNaoFinal`. Se for 1 e o status do Mercado Pago for `approved`, publica com `resposta.getDateApproved()`. O caminho "status final já no banco" não publica (a transição já aconteceu).
- `PagamentoService.atulizarStatus(status, id, dataAprovacao)`: troca `findById` + `save` por `findById` (para obter turma, usuário e valor) + `atualizarStatusSeNaoFinal`. Se alterou 1 linha e o status é `APPROVED`, publica. Efeito colateral aceito: o webhook deixa de sobrescrever um status que já é final (ex.: `cancelled` não vira `EXPIRED`). A gravação no cache continua como hoje.
- `WebhookController`: passa `payment.getDateApproved()` na aprovação e `null` nos outros casos.
- `PagamentoService.criarPagamentoPix`: chama `.notificationUrl(...)` no builder só se `mercadopago.notification-url` não estiver vazia.
- `application.properties`:
  - `app.rabbitmq.routingkey.pagamento-aprovado=${RABBITMQ_ROUTINGKEY_PAGAMENTO_APROVADO:pagamento.aprovado}`
  - `mercadopago.notification-url=${MP_NOTIFICATION_URL:}`
  - `spring.rabbitmq.connection-timeout=${RABBITMQ_CONNECTION_TIMEOUT:5s}`, para a publicação não segurar a consulta de status por 60 s (padrão do cliente) se o host do RabbitMQ não responder.
- `infra/pagamento/compose.yml` e `.env.example`: variável `MP_NOTIFICATION_URL` (opcional; `https://<host-publico>/api/webhook`).

Sobre o webhook:

- A URL enviada na criação do pagamento tem prioridade sobre a configurada no painel do Mercado Pago.
- Não foi possível confirmar na documentação o formato exato da notificação nesse caso. O `WebhookController` processa payloads com `data.id` e ignora (responde 200) os que não têm, então um formato extra não quebra nada. Como não haverá teste de ponta a ponta, o formato deve ser conferido na primeira vez que a URL for configurada.
- O controller não valida a assinatura da notificação, mas sempre relê o pagamento no Mercado Pago pelo id. Uma chamada falsa só provoca a releitura de dados reais e não consegue aprovar um pagamento.

## Plataforma

Arquivos novos:

- `dto/pagamento/PagamentoAprovadoMessage` (record com os campos do contrato).
- `messaging/PagamentoAprovadoConsumer`: `@RabbitListener` na fila `pagamento.aprovado.queue`; chama o serviço. Converte "dados não encontrados" em `AmqpRejectAndDontRequeueException`.
- `service/ConfirmacaoPagamentoService`:
  1. Se `id_pagamento` já existe em `confirmacao_pagamento_enviada`, registra no log e retorna.
  2. Busca o usuário por `idUsuario` e a turma por `idTurma` (curso e endereço vêm pela relação). Se algum não existir, lança exceção de dados não encontrados.
  3. Chama `EmailService.enviarConfirmacaoPagamento`.
  4. Grava `id_pagamento` e `enviado_em`.
- `entity/ConfirmacaoPagamentoEnviada` (tabela `confirmacao_pagamento_enviada`: `id_pagamento` BIGINT PK atribuída, `enviado_em` DATETIME) e `repository/IConfirmacaoPagamentoEnviadaRepository`. A tabela é criada pelo `ddl-auto=update` da plataforma. O pagamento usa `ddl-auto=validate`, mas só valida as próprias entidades, então não é afetado.
- Bean `RabbitListenerRetrySettingsCustomizer` (em `config/RabbitMQConfig`) com um predicado que não repete quando a cadeia de causas contém `AmqpRejectAndDontRequeueException` ou `MessageConversionException`.

Alterações:

- `config/RabbitMQConfig`: declara a fila, a DLQ, a dead-letter exchange `pagamentos.dlx` e os bindings do contrato.
- `EmailService`:
  - Novo método `enviarConfirmacaoPagamento`, síncrono (sem `@Async`) e que relança a falha de envio, para o consumidor poder repetir. O consumidor já roda fora da thread da requisição.
  - O envio atual (`enviarEmail`, que engole a exceção) é dividido em um método que monta e envia (relança) e um invólucro que captura, usado pelos e-mails que já existem. O comportamento deles não muda.
- `application.properties`:
  - `app.rabbitmq.queue.pagamento-aprovado`, `app.rabbitmq.routingkey.pagamento-aprovado`, `app.rabbitmq.dlx`, `app.rabbitmq.queue.pagamento-aprovado-dlq`, `app.rabbitmq.routingkey.pagamento-aprovado-dlq`, com os nomes do contrato como padrão.
  - Novas tentativas do listener (propriedades do Spring Boot 4.0.5): `spring.rabbitmq.listener.simple.retry.enabled=true`, `max-retries=2`, `initial-interval=5s`, `multiplier=3`, `max-interval=30s`. Resultado: tentativas em 0 s, 5 s e 20 s; depois disso o recuperador padrão (`RejectAndDontRequeueRecoverer`) manda a mensagem para a DLQ. Sem isso, o padrão do Spring AMQP é devolver a mensagem para a fila sem limite.

## Conteúdo do e-mail

Versão HTML e texto puro, no estilo dos e-mails existentes (cor `#c9a46c`).

- Assunto: `Pagamento confirmado - Conecta Estética`
- Saudação com o nome do aluno.
- Curso (`curso.nome`) e turma (`turma.nome`).
- Valor pago: valor da mensagem, formatado em pt-BR (`R$ 450,00`).
- Aprovado em: `dataAprovacao` convertida para `America/Sao_Paulo`, formato `dd/MM/yyyy 'às' HH:mm`.
- Início e encerramento: `turma.dataInicio` e `turma.dataEncerramento` (LocalDateTime, exibidos como estão, mesmo formato).
- Local: `rua, número - cidade`. A linha é omitida se a turma não tiver endereço.
- Botão "Ver meus cursos" para `${FRONTEND_URL}/perfil`.
- Todos os textos dinâmicos passam por `HtmlUtils.htmlEscape`.

## Falhas

| Onde | Situação | Comportamento |
|---|---|---|
| Pagamento | RabbitMQ indisponível ao publicar | Erro no log com `idPagamento`; consulta de status e webhook respondem normalmente. O e-mail desse pagamento se perde (sem outbox). |
| Plataforma | SMTP ou banco indisponível | 3 tentativas (0 s, 5 s, 20 s); depois, DLQ. |
| Plataforma | Usuário ou turma não existem | Direto para a DLQ, sem novas tentativas. |
| Plataforma | JSON inválido | Direto para a DLQ, sem novas tentativas. |
| Plataforma | Mesma mensagem entregue de novo | Ignorada pela tabela de envios. Exceção: queda entre o aceite do SMTP e a gravação na tabela gera um e-mail repetido (aceito). |

Mensagens na DLQ podem ser vistas e reenviadas manualmente pelo painel do RabbitMQ (porta 15672). Os logs registram só o `idPagamento`, sem nome nem e-mail do aluno.

## Verificação

Testes temporários, apagados ao final. Nenhum teste fica no projeto.

Pagamento (`mvnw test`, H2 + RabbitMQ local na porta 5672; o Mercado Pago é simulado com `Mockito.mockConstruction(PaymentClient.class)`, sem chamada real; uma fila temporária ligada à exchange captura as mensagens):

- Aprovação pela consulta de status publica uma mensagem com os campos corretos.
- Aprovação pelo webhook publica uma mensagem.
- Webhook repetido não publica de novo.
- Webhook e consulta em paralelo publicam uma única mensagem.
- Com o RabbitMQ inacessível, a consulta de status responde normalmente e em tempo limitado.
- `notificationUrl` é enviada quando configurada e omitida quando vazia.

Plataforma (os testes Maven não compilam, então a verificação é feita com uma segunda instância da aplicação em porta livre, iniciada com `-Dmaven.test.skip=true` e as variáveis da run configuration; as mensagens são publicadas pela API do painel do RabbitMQ):

- Mensagem válida: o e-mail chega a um endereço informado pelo usuário, por meio de um aluno de teste temporário; o registro é gravado em `confirmacao_pagamento_enviada`.
- A mesma mensagem de novo: nenhum e-mail novo.
- Usuário inexistente: mensagem na DLQ após uma tentativa só.
- Falha de SMTP (instância com credencial inválida): três tentativas e depois DLQ.
- Limpeza: remove o aluno de teste, os registros de teste e as mensagens de teste da DLQ, e para a instância.

A instância da plataforma já em execução na porta 8080 foi iniciada antes da mudança e não consome a fila nova; precisa ser reiniciada para a funcionalidade valer.

## Entrega

- Nenhuma branch nova e nenhum commit, em nenhum dos repositórios. Tudo fica no diretório de trabalho da branch atual de cada um.
- Plataforma: branch atual `feat/cache`. Este spec e o código ficam sem commit.
- Pagamento: branch atual `feat/cache-status-pagamento`, junto com as alterações do cache, sem commit. Esta funcionalidade depende do `atualizarStatusSeNaoFinal` criado para o cache.
- Infra: `infra/pagamento/compose.yml` e `.env.example` (a pasta não está no git).
