package es.uca.iw.repository;

import es.uca.iw.domain.Agrupacion;
import es.uca.iw.domain.Participante;
import es.uca.iw.domain.RolParticipante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.Collection;
import java.util.List;

public interface ParticipanteRepository extends JpaRepository<Participante, Long> {
    List<Participante> findByAgrupacionOrderByApellidosAscNombreAsc(Agrupacion agrupacion);
    List<Participante> findByAgrupacionAndRol(Agrupacion agrupacion, RolParticipante rol);
    List<Participante> findByApellidosContainingIgnoreCaseOrNombreContainingIgnoreCase(String apellidos, String nombre);

    @Query("""
            select p.agrupacion.id as agrupacionId, count(p) as total
            from Participante p
            where p.agrupacion in :agrupaciones and p.rol in :roles
            group by p.agrupacion.id
            """)
    List<Recuento> contarPorAgrupacion(Collection<Agrupacion> agrupaciones, Collection<RolParticipante> roles);

    interface Recuento {
        Long getAgrupacionId();
        long getTotal();
    }
}