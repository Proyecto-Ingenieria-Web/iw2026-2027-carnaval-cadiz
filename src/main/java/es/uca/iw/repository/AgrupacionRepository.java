package es.uca.iw.repository;

import es.uca.iw.domain.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.List;

public interface AgrupacionRepository extends JpaRepository<Agrupacion, Long>, JpaSpecificationExecutor<Agrupacion> {
    @Override
    @EntityGraph(attributePaths = {"edicion", "pena"})
    Page<Agrupacion> findAll(Specification<Agrupacion> especificacion, Pageable pagina);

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