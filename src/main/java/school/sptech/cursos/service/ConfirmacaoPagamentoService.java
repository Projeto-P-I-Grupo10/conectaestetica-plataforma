package school.sptech.cursos.service;

import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import school.sptech.cursos.dto.pagamento.ConfirmacaoPagamentoEmail;
import school.sptech.cursos.dto.pagamento.PagamentoAprovadoMessage;
import school.sptech.cursos.entity.ConfirmacaoPagamentoEnviada;
import school.sptech.cursos.entity.EnderecoCurso;
import school.sptech.cursos.entity.Turma;
import school.sptech.cursos.entity.Usuario;
import school.sptech.cursos.repository.IConfirmacaoPagamentoEnviadaRepository;
import school.sptech.cursos.repository.ITurmaRepository;
import school.sptech.cursos.repository.IUsuarioRepository;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Envia o e-mail de confirmação de um pagamento aprovado, uma vez por pagamento.
 */
@Service
public class ConfirmacaoPagamentoService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ConfirmacaoPagamentoService.class);

    private final IConfirmacaoPagamentoEnviadaRepository enviadas;
    private final IUsuarioRepository usuarioRepository;
    private final ITurmaRepository turmaRepository;
    private final EmailService emailService;

    private final Clock relogio;

    public ConfirmacaoPagamentoService(IConfirmacaoPagamentoEnviadaRepository enviadas,
                                       IUsuarioRepository usuarioRepository,
                                       ITurmaRepository turmaRepository,
                                       EmailService emailService,
                                       Clock relogio) {
        this.enviadas = enviadas;
        this.usuarioRepository = usuarioRepository;
        this.turmaRepository = turmaRepository;
        this.emailService = emailService;
        this.relogio = relogio;
    }

    /**
     * @throws IllegalArgumentException mensagem sem os campos obrigatórios
     * @throws EntityNotFoundException  aluno ou turma não existem
     */
    public void processar(PagamentoAprovadoMessage mensagem) {
        validar(mensagem);
        Long idPagamento = mensagem.idPagamento();

        if (enviadas.existsById(idPagamento)) {
            LOGGER.info("[EMAIL] Confirmação do pagamento {} já enviada; mensagem repetida ignorada", idPagamento);
            return;
        }

        Usuario usuario = usuarioRepository.findById(mensagem.idUsuario())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Usuário " + mensagem.idUsuario() + " do pagamento " + idPagamento + " não encontrado"));
        Turma turma = turmaRepository.findById(mensagem.idTurma())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Turma " + mensagem.idTurma() + " do pagamento " + idPagamento + " não encontrada"));

        emailService.enviarConfirmacaoPagamento(new ConfirmacaoPagamentoEmail(
                usuario.getEmail(),
                usuario.getNome(),
                turma.getCurso() != null ? turma.getCurso().getNome() : null,
                turma.getNome(),
                mensagem.valor(),
                mensagem.dataAprovacao(),
                turma.getDataInicio(),
                turma.getDataEncerramento(),
                formatarEndereco(turma.getEndereco())));

        // Gravado depois do envio: se a aplicação cair entre o envio e esta linha, a nova
        // entrega da mensagem reenvia o e-mail (repetido) em vez de deixar o aluno sem ele.
        enviadas.save(new ConfirmacaoPagamentoEnviada(idPagamento, LocalDateTime.now(relogio)));
        LOGGER.info("[EMAIL] Confirmação do pagamento {} registrada", idPagamento);
    }

    private static void validar(PagamentoAprovadoMessage mensagem) {
        if (mensagem == null || mensagem.idPagamento() == null || mensagem.idUsuario() == null
                || mensagem.idTurma() == null || mensagem.valor() == null) {
            throw new IllegalArgumentException("Mensagem pagamento.aprovado sem idPagamento, idUsuario, idTurma ou valor");
        }
    }

    /** "rua, número - cidade"; partes vazias são omitidas. Nulo se não houver endereço. */
    private static String formatarEndereco(EnderecoCurso endereco) {
        if (endereco == null) {
            return null;
        }
        StringBuilder texto = new StringBuilder();
        if (temTexto(endereco.getRua())) {
            texto.append(endereco.getRua().trim());
        }
        if (temTexto(endereco.getNumero())) {
            texto.append(texto.isEmpty() ? "" : ", ").append(endereco.getNumero().trim());
        }
        if (temTexto(endereco.getCidade())) {
            texto.append(texto.isEmpty() ? "" : " - ").append(endereco.getCidade().trim());
        }
        return texto.isEmpty() ? null : texto.toString();
    }

    private static boolean temTexto(String valor) {
        return valor != null && !valor.isBlank();
    }
}
