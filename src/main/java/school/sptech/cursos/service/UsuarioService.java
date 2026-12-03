
package school.sptech.cursos.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import school.sptech.cursos.config.GerenciadorTokenJwt;
import school.sptech.cursos.dto.area.AreaCursoResponse;
import school.sptech.cursos.dto.curso.CursoResponse;
import school.sptech.cursos.dto.historicoEnderecoUsuario.HistoricoEnderecoUsuarioRequest;
import school.sptech.cursos.dto.professor.ProfessorResponse;
import school.sptech.cursos.dto.usuario.UsuarioAtualizarRequest;
import school.sptech.cursos.dto.usuario.UsuarioCompradorCursoResponse;
import school.sptech.cursos.dto.usuario.UsuarioRequest;
import school.sptech.cursos.dto.usuario.UsuarioResponse;
import school.sptech.cursos.dto.usuario.UsuarioToken;
import school.sptech.cursos.entity.HistoricoEnderecoUsuario;
import school.sptech.cursos.entity.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import school.sptech.cursos.projection.usuario.UsuarioCompradorCursoProjection;
import school.sptech.cursos.projection.usuario.UsuarioTurmarCompradasProjection;
import school.sptech.cursos.repository.IUsuarioRepository;
import school.sptech.cursos.enums.UsuarioEnum;

import java.util.ArrayList;
import java.util.List;

@Service
public class UsuarioService {

    private final IUsuarioRepository repository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private GerenciadorTokenJwt gerenciadorTokenJwt;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private EmailService emailService;

    public UsuarioService(IUsuarioRepository repository) {
        this.repository = repository;
    }

    public Page<UsuarioResponse> listar(Pageable pageable) {
        return repository.findAll(pageable)
                .map(this::toResponse);
    }

    private UsuarioResponse toResponse(Usuario usuario) {
        UsuarioResponse response = new UsuarioResponse();
        response.setId(usuario.getId());
        response.setNome(usuario.getNome());
        response.setEmail(usuario.getEmail());
        response.setTelefone(usuario.getTelefone());
        response.setTipoUsuario(usuario.getTipoUsuario());
        return response;
    }

    public UsuarioResponse salvar(UsuarioRequest request) {
        return salvar(request, UsuarioEnum.CLIENTE);
    }

    public UsuarioResponse salvarFuncionario(UsuarioRequest request) {
        return salvar(request, UsuarioEnum.FUNCIONARIO);
    }

    private UsuarioResponse salvar(UsuarioRequest request, UsuarioEnum tipoUsuario) {
        Usuario usuario = new Usuario();

        if (repository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email já cadastrado"
            );
        }

        if (repository.existsByTelefone(request.getTelefone())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Telefone já cadastrado"
            );
        }

        String senhaCriptografada = passwordEncoder.encode(request.getSenha());
        usuario.setNome(request.getNome());
        usuario.setEmail(request.getEmail());
        usuario.setSenha(senhaCriptografada);
        usuario.setTelefone(request.getTelefone());
        usuario.setTipoUsuario(tipoUsuario);

        List<HistoricoEnderecoUsuario> lista = new ArrayList<>();

        if (request.getEndereco() != null && !request.getEndereco().isEmpty()) {
            int contador = 0;

            for (HistoricoEnderecoUsuarioRequest endReq : request.getEndereco()) {
                HistoricoEnderecoUsuario end = new HistoricoEnderecoUsuario();
                end.setCep(endReq.getCep());
                end.setNumero(endReq.getNumero());
                end.setUf(endReq.getUf());
                end.setRua(endReq.getRua());
                end.setCidade(endReq.getCidade());
                end.setComplemento(endReq.getComplemento());
                end.setUsuario(usuario);

                if (contador == 0) {
                    end.setEnderecoAtual(true);
                } else {
                    end.setEnderecoAtual(false);
                }

                contador++;
                lista.add(end);
            }
        }

        usuario.setEndereco(lista);

        usuario = repository.save(usuario);

        emailService.enviarBoasVindas(usuario.getEmail(), usuario.getNome());

        UsuarioResponse response = new UsuarioResponse();
        response.setId(usuario.getId());
        response.setNome(usuario.getNome());
        response.setEmail(usuario.getEmail());
        response.setTelefone(usuario.getTelefone());
        response.setTipoUsuario(usuario.getTipoUsuario());

        return response;
    }

    public UsuarioResponse buscarId(Long id) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));

        UsuarioResponse response = new UsuarioResponse();
        response.setId(usuario.getId());
        response.setNome(usuario.getNome());
        response.setEmail(usuario.getEmail());
        response.setTelefone(usuario.getTelefone());
        response.setTipoUsuario(usuario.getTipoUsuario());

        return response;
    }

    public UsuarioResponse buscarPorEmail(String email) {
        Usuario usuario = repository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));

        UsuarioResponse response = new UsuarioResponse();

        response.setId(usuario.getId());
        response.setNome(usuario.getNome());
        response.setEmail(usuario.getEmail());
        response.setTelefone(usuario.getTelefone());
        response.setTipoUsuario(usuario.getTipoUsuario());

        return response;
    }

    public UsuarioToken autenticar(String email, String senha) {
        var credentials = new UsernamePasswordAuthenticationToken(email, senha);
        Authentication authentication = authenticationManager.authenticate(credentials);

        Usuario usuario = repository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Email não cadastrado"));

        String token = gerenciadorTokenJwt.generateToken(authentication);

        UsuarioToken response = new UsuarioToken();
        response.setId(usuario.getId());
        response.setNome(usuario.getNome());
        response.setEmail(usuario.getEmail());
        response.setTelefone(usuario.getTelefone());
        response.setTipoUsuario(usuario.getTipoUsuario());
        response.setToken(token);

        return response;
    }

    public UsuarioResponse atualizar(Long id, UsuarioAtualizarRequest request) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario inválido"));

        if (!usuario.getEmail().equals(request.getEmail()) &&
                repository.existsByEmail(request.getEmail())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email já cadastrado"
            );
        }

        if (!usuario.getTelefone().equals(request.getTelefone()) &&
                repository.existsByTelefone(request.getTelefone())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Telefone já cadastrado"
            );
        }

        usuario.setNome(request.getNome());
        usuario.setEmail(request.getEmail());
        usuario.setTelefone(request.getTelefone());
        usuario.setTipoUsuario(usuario.getTipoUsuario());

        usuario = repository.save(usuario);

        UsuarioResponse response = new UsuarioResponse();
        response.setId(usuario.getId());
        response.setNome(usuario.getNome());
        response.setEmail(usuario.getEmail());
        response.setTelefone(usuario.getTelefone());
        response.setTipoUsuario(usuario.getTipoUsuario());

        return response;
    }

    public void deletarPorID(Long id) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("Usuário não encontrado")
                );

        if (usuario.getTipoUsuario() == UsuarioEnum.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A conta master não pode ser excluída"
            );
        }

        repository.deleteById(id);
    }

    private Usuario buscarCliente(Long id) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("Cliente não encontrado")
                );

        if (usuario.getTipoUsuario() != UsuarioEnum.CLIENTE) {
            throw new EntityNotFoundException("Cliente não encontrado");
        }

        return usuario;
    }

    public UsuarioResponse atualizarCliente(
            Long id,
            UsuarioAtualizarRequest request
    ) {
        buscarCliente(id);
        return atualizar(id, request);
    }

    public void deletarCliente(Long id) {
        buscarCliente(id);
        repository.deleteById(id);
    }

    private Usuario buscarFuncionario(Long id) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("Funcionário não encontrado")
                );

        if (usuario.getTipoUsuario() != UsuarioEnum.FUNCIONARIO) {
            throw new EntityNotFoundException("Funcionário não encontrado");
        }

        return usuario;
    }

    public UsuarioResponse atualizarFuncionario(
            Long id,
            UsuarioAtualizarRequest request
    ) {
        buscarFuncionario(id);
        return atualizar(id, request);
    }

    public void deletarFuncionario(Long id) {
        buscarFuncionario(id);
        repository.deleteById(id);
    }

    public boolean verificarSenhaUsuario(Long id, String senhaDigitada) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        return encoder.matches(senhaDigitada, usuario.getSenha());
    }

    public void atualizarSenhaUsuario(Long id, String novaSenha) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        usuario.setSenha(encoder.encode(novaSenha));

        repository.save(usuario);

        emailService.enviarSenhaAlterada(usuario.getEmail(), usuario.getNome());
    }

    public List<UsuarioTurmarCompradasProjection> turmasCompradasPorUsuario(Long id) {
        return repository.buscarTurmasCompradasPorUsuario(id);
    }

    public List<UsuarioCompradorCursoResponse> usuariosQueCompraramCurso() {
        return repository.buscarUsuariosQueCompraramCurso()
                .stream()
                .map(this::toCompradorCursoResponse)
                .toList();
    }

    private UsuarioCompradorCursoResponse toCompradorCursoResponse(UsuarioCompradorCursoProjection projection) {
        CursoResponse curso = new CursoResponse();
        curso.setId(projection.getCursoId());
        curso.setNome(projection.getCursoNome());
        curso.setDescricao(projection.getCursoDescricao());
        curso.setImagem(projection.getCursoImagem());

        if (projection.getAreaId() != null) {
            AreaCursoResponse area = new AreaCursoResponse();
            area.setId(projection.getAreaId());
            area.setNome(projection.getAreaNome());
            curso.setArea(area);
        }

        if (projection.getProfessorId() != null) {
            ProfessorResponse professor = new ProfessorResponse();
            professor.setId(projection.getProfessorId());
            professor.setNome(projection.getProfessorNome());
            professor.setFoto(projection.getProfessorFoto());
            professor.setDescricao(projection.getProfessorDescricao());
            professor.setEmail(projection.getProfessorEmail());
            professor.setRedesocial(projection.getProfessorRedesocial());
            curso.setProfessor(professor);
        }

        UsuarioCompradorCursoResponse response = new UsuarioCompradorCursoResponse();
        response.setNome(projection.getNomeUsuario());
        response.setEmail(projection.getEmailUsuario());
        response.setDataCompra(projection.getDataCompra());
        response.setCurso(curso);

        return response;
    }

    public Page<UsuarioResponse> listarFuncionarios(Pageable pageable) {
        return repository
                .findByTipoUsuario(UsuarioEnum.FUNCIONARIO, pageable)
                .map(this::toResponse);
    }

    public Page<UsuarioResponse> listarClientes(Pageable pageable) {
        return repository
                .findByTipoUsuario(UsuarioEnum.CLIENTE, pageable)
                .map(this::toResponse);
    }
}