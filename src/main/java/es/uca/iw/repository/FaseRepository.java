package es.uca.iw.repository;

import es.uca.iw.domain.Agrupacion;
import es.uca.iw.domain.Categoria;
import es.uca.iw.domain.Edicion;
import es.uca.iw.domain.Fase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface FaseRepository extends JpaRepository<Fase, Long> {
    List<Fase> findByEdicionAndCategoriaOrderByOrdenAsc(Edicion edicion, Categoria categoria);

    boolean existsByEdicionAndCategoriaAndCerradaTrue(Edicion edicion, Categoria categoria);

    @Query("select a from Fase f join f.clasificadas a left join fetch a.pena where f.id = :faseId order by a.nombre")
    List<Agrupacion> buscarClasificadas(Long faseId);
}