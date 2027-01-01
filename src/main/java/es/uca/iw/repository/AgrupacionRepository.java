package es.uca.iw.repository;

import es.uca.iw.domain.*;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AgrupacionRepository extends JpaRepository<Agrupacion, Long> {
    @EntityGraph(attributePaths = {"edicion", "pena", "representante"})
    List<Agrupacion> findByEdicionOrderByNombreAsc(Edicion edicion);

    @EntityGraph(attributePaths = {"edicion", "pena", "representante"})
    List<Agrupacion> findByEdicionAndRepresentanteUsernameIgnoreCaseOrderByNombreAsc(Edicion edicion, String username);

    @EntityGraph(attributePaths = {"edicion", "pena"})
    List<Agrupacion> findByEdicionAndCategoriaAndEstadoOrderByNombreAsc(
            Edicion edicion, Categoria categoria, EstadoInscripcion estado);

    boolean existsByEdicionAndCategoriaAndModalidadAndNombreIgnoreCaseAndIdNot(
            Edicion edicion, Categoria categoria, Modalidad modalidad, String nombre, Long id);

    List<Agrupacion> findByEdicionAndCategoriaAndModalidadOrderByNombreAsc(
            Edicion edicion, Categoria categoria, Modalidad modalidad);
    List<Agrupacion> findByPenaOrderByEdicionAnioDesc(Pena pena);
    List<Agrupacion> findByNombreContainingIgnoreCaseOrderByNombreAsc(String nombre);
}