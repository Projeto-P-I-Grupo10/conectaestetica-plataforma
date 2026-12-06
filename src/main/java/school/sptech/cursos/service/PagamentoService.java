package school.sptech.cursos.service;

import org.springframework.stereotype.Service;
import school.sptech.cursos.dto.pagamento.PagamentoCriadoMessage;
import school.sptech.cursos.dto.pagamento.PagamentoRequest;
import school.sptech.cursos.exception.CursoJaCompradoException;
import school.sptech.cursos.messaging.PagamentoPublisher;
import school.sptech.cursos.repository.IPagamentoRepository;

@Service
public class PagamentoService {

    private static final String STATUS_APROVADO = "approved";

    private final PagamentoPublisher pagamentoPublisher;
    private final IPagamentoRepository pagamentoRepository;

    public PagamentoService(PagamentoPublisher pagamentoPublisher,
                            IPagamentoRepository pagamentoRepository) {
        this.pagamentoPublisher = pagamentoPublisher;
        this.pagamentoRepository = pagamentoRepository;
    }

    public void criarPagamento(PagamentoRequest request, Long idUsuario, String email) {
        if (pagamentoRepository.existsByIdUsuarioAndIdTurmaAndStatusIgnoreCase(
                idUsuario, request.getIdTurma(), STATUS_APROVADO)) {
            throw new CursoJaCompradoException();
        }

        PagamentoCriadoMessage mensagem = new PagamentoCriadoMessage(
                request.getIdTurma(),
                idUsuario,
                email,
                request.getMetodoPagamento(),
                request.getStatus(),
                request.getValor()
        );

        pagamentoPublisher.publicarPagamentoCriado(mensagem);
    }
}
