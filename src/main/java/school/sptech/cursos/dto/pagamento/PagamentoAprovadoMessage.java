package school.sptech.cursos.dto.pagamento;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Evento pagamento.aprovado publicado pelo microsserviço de pagamento quando um PIX
 * é aprovado. Consumido para enviar o e-mail de confirmação ao aluno.
 */
public record PagamentoAprovadoMessage(
        Long idPagamento,
        Long idTurma,
        Long idUsuario,
        BigDecimal valor,
        OffsetDateTime dataAprovacao
) {
}
