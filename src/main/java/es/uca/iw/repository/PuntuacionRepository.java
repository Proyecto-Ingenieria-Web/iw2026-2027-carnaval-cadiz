package es.uca.iw.repository;

import es.uca.iw.domain.Agrupacion;
import es.uca.iw.domain.Categoria;
import es.uca.iw.domain.Edicion;
import es.uca.iw.domain.Fase;
import es.uca.iw.domain.Puntuacion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PuntuacionRepository extends JpaRepository<Puntuacion, Long> {
    Optional<Puntuacion> findByAgrupacionAndFaseAndJuradoUsername(Agrupacion agrupacion, Fase fase, String juradoUsername);

    @EntityGraph(attributePaths = {"agrupacion", "fase"})
    List<Puntuacion> findByFaseAndJuradoUsername(Fase fase, String juradoUsername);

    @EntityGraph(attributePaths = {"agrupacion", "fase"})
    List<Puntuacion> findByFaseAndPublicadaTrue(Fase fase);

    @EntityGraph(attributePaths = {"agrupacion", "fase"})
    List<Puntuacion> findByFase(Fase fase);

    List<Puntuacion> findByFaseEdicionAndFaseCategoria(Edicion edicion, Categoria categoria);
}