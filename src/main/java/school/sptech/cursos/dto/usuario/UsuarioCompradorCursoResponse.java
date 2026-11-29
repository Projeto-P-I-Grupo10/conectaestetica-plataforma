package school.sptech.cursos.dto.usuario;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import school.sptech.cursos.dto.curso.CursoResponse;

import java.time.LocalDateTime;

@JsonPropertyOrder({
        "nome",
        "email",
        "dataCompra",
        "curso"
})
public class UsuarioCompradorCursoResponse {

    private String nome;
    private String email;
    private LocalDateTime dataCompra;
    private CursoResponse curso;

    public UsuarioCompradorCursoResponse() {
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public LocalDateTime getDataCompra() {
        return dataCompra;
    }

    public void setDataCompra(LocalDateTime dataCompra) {
        this.dataCompra = dataCompra;
    }

    public CursoResponse getCurso() {
        return curso;
    }

    public void setCurso(CursoResponse curso) {
        this.curso = curso;
    }
}
