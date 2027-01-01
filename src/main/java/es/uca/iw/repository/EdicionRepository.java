package es.uca.iw.repository;

import es.uca.iw.domain.Edicion;
import es.uca.iw.domain.EstadoEdicion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EdicionRepository extends JpaRepository<Edicion, Long> {
    Optional<Edicion> findByAnio(Integer anio);
    List<Edicion> findByEstadoOrderByAnioDesc(EstadoEdicion estado);
    List<Edicion> findAllByOrderByAnioDesc();
}