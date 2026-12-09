package es.uca.iw.repository;

import es.uca.iw.domain.Categoria;
import es.uca.iw.domain.Edicion;
import es.uca.iw.domain.Fase;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FaseRepository extends JpaRepository<Fase, Long> {
    List<Fase> findByEdicionAndCategoriaOrderByOrdenAsc(Edicion edicion, Categoria categoria);
}