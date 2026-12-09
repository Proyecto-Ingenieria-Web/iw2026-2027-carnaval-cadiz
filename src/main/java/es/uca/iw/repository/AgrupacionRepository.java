package es.uca.iw.repository;

import es.uca.iw.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AgrupacionRepository extends JpaRepository<Agrupacion, Long> {
    List<Agrupacion> findByEdicionOrderByNombreAsc(Edicion edicion);
    List<Agrupacion> findByEdicionAndCategoriaAndModalidadOrderByNombreAsc(
            Edicion edicion, Categoria categoria, Modalidad modalidad);
    List<Agrupacion> findByPenaOrderByEdicionAnioDesc(Pena pena);
    List<Agrupacion> findByNombreContainingIgnoreCaseOrderByNombreAsc(String nombre);
}