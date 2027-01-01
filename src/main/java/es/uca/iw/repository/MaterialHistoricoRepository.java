package es.uca.iw.repository;

import es.uca.iw.domain.MaterialHistorico;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MaterialHistoricoRepository extends JpaRepository<MaterialHistorico, Long> {
    List<MaterialHistorico> findByAgrupacionIdOrderByTipoAscTituloAsc(Long agrupacionId);
}
