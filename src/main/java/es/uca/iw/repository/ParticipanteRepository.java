package es.uca.iw.repository;

import es.uca.iw.domain.Agrupacion;
import es.uca.iw.domain.Participante;
import es.uca.iw.domain.RolParticipante;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ParticipanteRepository extends JpaRepository<Participante, Long> {
    List<Participante> findByAgrupacionOrderByApellidosAscNombreAsc(Agrupacion agrupacion);
    List<Participante> findByAgrupacionAndRol(Agrupacion agrupacion, RolParticipante rol);
    List<Participante> findByApellidosContainingIgnoreCaseOrNombreContainingIgnoreCase(String apellidos, String nombre);
}