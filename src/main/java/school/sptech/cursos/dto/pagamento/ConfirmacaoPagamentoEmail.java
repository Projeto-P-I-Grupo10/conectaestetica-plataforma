package school.sptech.cursos.dto.pagamento;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

/**
 * Dados do e-mail de confirmação de pagamento. {@code endereco}, {@code dataInicio}
 * e {@code dataEncerramento} podem ser nulos; a linha correspondente é omitida.
 */
public record ConfirmacaoPagamentoEmail(
        String destinatario,
        String nomeAluno,
        String nomeCurso,
        String nomeTurma,
        BigDecimal valor,
        OffsetDateTime dataAprovacao,
        LocalDateTime dataInicio,
        LocalDateTime dataEncerramento,
        String endereco
) {
}
