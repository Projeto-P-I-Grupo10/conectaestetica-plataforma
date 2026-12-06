package school.sptech.cursos.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import school.sptech.cursos.dto.pagamento.PagamentoRequest;
import school.sptech.cursos.dto.usuario.UsuarioResponse;
import school.sptech.cursos.service.PagamentoService;
import school.sptech.cursos.service.UsuarioService;

@RestController
@RequestMapping("/pagamentos")
@CrossOrigin(origins = "*")
public class PagamentoController {

    private final PagamentoService service;
    private final UsuarioService usuarioService;

    public PagamentoController(PagamentoService service, UsuarioService usuarioService) {
        this.service = service;
        this.usuarioService = usuarioService;
    }

    /**
     * Recebe os dados de pagamento do frontend e publica o evento
     * {@code pagamento.criado} no RabbitMQ. O processamento é assíncrono,
     * por isso responde {@code 202 Accepted}.
     */
    @PostMapping
    public ResponseEntity<Void> criarPagamento(@RequestBody @Valid PagamentoRequest request,
                                               Authentication authentication) {
        UsuarioResponse usuario = usuarioService.buscarPorEmail(authentication.getName());
        if (!usuario.getId().equals(request.getIdUsuario())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        service.criarPagamento(request, usuario.getId(), usuario.getEmail());
        return ResponseEntity.status(HttpStatus.ACCEPTED).build();
    }
}
