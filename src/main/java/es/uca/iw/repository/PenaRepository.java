package es.uca.iw.repository;

import es.uca.iw.domain.Pena;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PenaRepository extends JpaRepository<Pena, Long> {
    Optional<Pena> findByNombreIgnoreCase(String nombre);
    List<Pena> findByNombreContainingIgnoreCaseOrderByNombreAsc(String texto);
}