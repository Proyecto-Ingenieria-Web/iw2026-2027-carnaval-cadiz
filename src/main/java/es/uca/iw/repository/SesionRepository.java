package es.uca.iw.repository;

import es.uca.iw.domain.Edicion;
import es.uca.iw.domain.Sesion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SesionRepository extends JpaRepository<Sesion, Long> {
    @EntityGraph(attributePaths = {"edicion", "fase", "agrupaciones", "agrupaciones.pena"})
    List<Sesion> findByEdicionOrderByFechaAscHoraAsc(Edicion edicion);
}