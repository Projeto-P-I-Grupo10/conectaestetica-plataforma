package school.sptech.cursos.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import school.sptech.cursos.dto.avaliacaoCurso.AvaliacaoCursoRequest;
import school.sptech.cursos.dto.avaliacaoCurso.AvaliacaoCursoResponse;
import school.sptech.cursos.entity.AvaliacaoCurso;
import school.sptech.cursos.entity.Curso;
import school.sptech.cursos.entity.Usuario;
import school.sptech.cursos.repository.IAvaliacaoCurso;
import school.sptech.cursos.repository.ICursoRepository;
import school.sptech.cursos.repository.IUsuarioRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AvaliacaoCursoService {

    private final ICursoRepository cursoRepository;
    private final IUsuarioRepository usuarioRepository;
    private final IAvaliacaoCurso avaliacaoCursoRepository;

    private final Clock relogio;

    public AvaliacaoCursoService(
            ICursoRepository cursoRepository,
            IUsuarioRepository usuarioRepository,
            IAvaliacaoCurso avaliacaoCursoRepository,
            Clock relogio
    ) {
        this.cursoRepository = cursoRepository;
        this.usuarioRepository = usuarioRepository;
        this.avaliacaoCursoRepository = avaliacaoCursoRepository;
        this.relogio = relogio;
    }


    public List<AvaliacaoCursoResponse> listarAvaliacoesDoCurso(Long idCurso) {
        List<AvaliacaoCurso> avaliacoesCurso = avaliacaoCursoRepository.findByCursoId(idCurso);
        List<AvaliacaoCursoResponse> listaResponse = new ArrayList<>();
        for (AvaliacaoCurso avaliacaoCurso : avaliacoesCurso) {
            AvaliacaoCursoResponse response = new AvaliacaoCursoResponse(avaliacaoCurso);

            listaResponse.add(response);
        }
        return listaResponse;
    }

    public AvaliacaoCursoResponse criarAvaliacao(AvaliacaoCursoRequest request) {

        Curso curso = cursoRepository.findById(request.getCursoId())
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Curso não encontrado com id: "
                                        + request.getCursoId()
                        ));

        Usuario usuario = usuarioRepository.findById(request.getUsuarioId())
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Usuário não encontrado com id: "
                                        + request.getUsuarioId()
                        ));

        boolean jaExiste =
                avaliacaoCursoRepository.existsByCursoIdAndUsuarioId(
                        request.getCursoId(),
                        request.getUsuarioId()
                );

        if (jaExiste) {
            throw new IllegalArgumentException(
                    "Usuário já avaliou este curso"
            );
        }

        AvaliacaoCurso avaliacao = new AvaliacaoCurso();

        avaliacao.setCurso(curso);
        avaliacao.setUsuario(usuario);
        avaliacao.setAvaliacao(request.getAvaliacao());
        avaliacao.setComentario(request.getComentario());
        LocalDateTime agora = LocalDateTime.now(relogio);
        avaliacao.setCriadoEm(agora);
        avaliacao.setModificadoEm(agora);
        avaliacao = avaliacaoCursoRepository.save(avaliacao);
        return new AvaliacaoCursoResponse(avaliacao);
    }

    public AvaliacaoCursoResponse atualizarAvaliacao(
            Long id,
            AvaliacaoCursoRequest request
    ) {

        AvaliacaoCurso avaliacao = avaliacaoCursoRepository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Avaliação não encontrada com id: " + id
                        ));

        Curso curso = cursoRepository.findById(request.getCursoId())
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Curso não encontrado com id: "
                                        + request.getCursoId()
                        ));

        Usuario usuario = usuarioRepository.findById(request.getUsuarioId())
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Usuário não encontrado com id: "
                                        + request.getUsuarioId()
                        ));

        avaliacao.setCurso(curso);
        avaliacao.setUsuario(usuario);
        avaliacao.setAvaliacao(request.getAvaliacao());
        avaliacao.setComentario(request.getComentario());
        avaliacao.setModificadoEm(LocalDateTime.now(relogio));
        avaliacao = avaliacaoCursoRepository.save(avaliacao);
        return new AvaliacaoCursoResponse(avaliacao);
    }

    public void deletarAvaliacao(Long id) {

        if (!avaliacaoCursoRepository.existsById(id)) {
            throw new EntityNotFoundException(
                    "Avaliação não encontrada com id: " + id
            );
        }

        avaliacaoCursoRepository.deleteById(id);
    }
}