package school.sptech.cursos.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import school.sptech.cursos.entity.Usuario;
import school.sptech.cursos.projection.TurmaDetalhesProjection;
import school.sptech.cursos.projection.usuario.UsuarioCompradorCursoProjection;
import school.sptech.cursos.projection.usuario.UsuarioTurmarCompradasProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import school.sptech.cursos.enums.UsuarioEnum;

import java.util.List;
import java.util.Optional;

@Repository
public interface IUsuarioRepository extends JpaRepository<Usuario, Long> {
    boolean existsByEmail(String email);
    boolean existsByTelefone(String telefone);
    Optional<Usuario> findByEmailAndSenha(String email, String senha);
    Optional<Usuario> findByEmail(String email);

    @Query(value = """
        SELECT DISTINCT
         t.id AS turmaId,
         c.id AS cursoId,
         c.nome AS nomeCurso,
         c.imagem AS imagemCurso,
         c.descricao AS descricaoCurso
         FROM pagamento p
        JOIN usuario u ON p.id_usuario = u.id
        JOIN turma t ON p.id_turma = t.id
        JOIN curso c ON t.curso_id = c.id
        WHERE u.id = :id AND p.status = "approved";
    """, nativeQuery = true)
    List<UsuarioTurmarCompradasProjection> buscarTurmasCompradasPorUsuario(@Param("id") Long id);

    @Query(value = """
            SELECT
                u.nome             AS nomeUsuario,
                u.email            AS emailUsuario,
                p.data_pagamento   AS dataCompra,
                c.id               AS cursoId,
                c.nome             AS cursoNome,
                c.descricao        AS cursoDescricao,
                c.imagem           AS cursoImagem,
                a.id               AS areaId,
                a.nome             AS areaNome,
                pr.id              AS professorId,
                pr.nome            AS professorNome,
                pr.foto            AS professorFoto,
                pr.descricao       AS professorDescricao,
                pr.email           AS professorEmail,
                pr.redesocial      AS professorRedesocial
            FROM pagamento p
            JOIN usuario u        ON p.id_usuario = u.id
            JOIN turma t          ON p.id_turma = t.id
            JOIN curso c          ON t.curso_id = c.id
            LEFT JOIN area_curso a ON c.area_id = a.id
            LEFT JOIN professor pr ON c.professor_id = pr.id
            WHERE p.status = 'approved'
            ORDER BY p.data_pagamento DESC
            """, nativeQuery = true)
    List<UsuarioCompradorCursoProjection> buscarUsuariosQueCompraramCurso();

    Page<Usuario> findByTipoUsuario(UsuarioEnum tipoUsuario, Pageable pageable);
}

