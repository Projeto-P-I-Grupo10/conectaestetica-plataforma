package school.sptech.cursos.messaging;

import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import school.sptech.cursos.dto.pagamento.PagamentoAprovadoMessage;
import school.sptech.cursos.service.ConfirmacaoPagamentoService;

/**
 * Consome pagamento.aprovado (publicado pelo microsserviço de pagamento) e envia o
 * e-mail de confirmação ao aluno.
 *
 * <p>Falhas que podem ser temporárias (SMTP, banco) são relançadas: o listener tenta de
 * novo (configurado em application.properties) e, se continuar falhando, a mensagem vai
 * para a DLQ. Falhas que não se resolvem tentando de novo vão direto para a DLQ.</p>
 */
@Component
public class PagamentoAprovadoConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(PagamentoAprovadoConsumer.class);

    private final ConfirmacaoPagamentoService service;

    public PagamentoAprovadoConsumer(ConfirmacaoPagamentoService service) {
        this.service = service;
    }

    @RabbitListener(queues = "${app.rabbitmq.queue.pagamento-aprovado}")
    public void consumir(PagamentoAprovadoMessage mensagem) {
        Long idPagamento = mensagem != null ? mensagem.idPagamento() : null;
        LOGGER.info("[PAGAMENTO] Evento pagamento.aprovado recebido: idPagamento={}", idPagamento);
        try {
            service.processar(mensagem);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            LOGGER.warn("[PAGAMENTO] pagamento.aprovado enviado para a DLQ sem novas tentativas (idPagamento={}): {}",
                    idPagamento, e.getMessage());
            throw new AmqpRejectAndDontRequeueException(e.getMessage(), e);
        }
    }
}
