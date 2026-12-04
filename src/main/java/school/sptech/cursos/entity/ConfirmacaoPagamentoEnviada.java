package school.sptech.cursos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Registro de que o e-mail de confirmação de um pagamento já foi enviado.
 * A chave é o id do pagamento: uma nova entrega da mesma mensagem pelo RabbitMQ
 * não gera um segundo e-mail.
 */
@Entity
@Table(name = "confirmacao_pagamento_enviada")
public class ConfirmacaoPagamentoEnviada {

    @Id
    @Column(name = "id_pagamento")
    private Long idPagamento;

    @Column(name = "enviado_em", nullable = false)
    private LocalDateTime enviadoEm;

    protected ConfirmacaoPagamentoEnviada() {
    }

    public ConfirmacaoPagamentoEnviada(Long idPagamento, LocalDateTime enviadoEm) {
        this.idPagamento = idPagamento;
        this.enviadoEm = enviadoEm;
    }

    public Long getIdPagamento() {
        return idPagamento;
    }

    public LocalDateTime getEnviadoEm() {
        return enviadoEm;
    }
}
