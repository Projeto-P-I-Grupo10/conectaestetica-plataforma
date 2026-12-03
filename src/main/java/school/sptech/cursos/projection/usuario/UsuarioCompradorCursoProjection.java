package school.sptech.cursos.projection.usuario;

import java.time.LocalDateTime;

public interface UsuarioCompradorCursoProjection {
    String getNomeUsuario();
    String getEmailUsuario();
    LocalDateTime getDataCompra();

    Long getCursoId();
    String getCursoNome();
    String getCursoDescricao();
    String getCursoImagem();

    Long getAreaId();
    String getAreaNome();

    Long getProfessorId();
    String getProfessorNome();
    String getProfessorFoto();
    String getProfessorDescricao();
    String getProfessorEmail();
    String getProfessorRedesocial();
}
