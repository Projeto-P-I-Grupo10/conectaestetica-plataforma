package school.sptech.cursos.exception;

public class CursoJaCompradoException extends RuntimeException {

    public CursoJaCompradoException() {
        super("Curso já comprado");
    }
}
