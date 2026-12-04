package school.sptech.cursos.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import school.sptech.cursos.entity.ConfirmacaoPagamentoEnviada;

@Repository
public interface IConfirmacaoPagamentoEnviadaRepository extends JpaRepository<ConfirmacaoPagamentoEnviada, Long> {
}
