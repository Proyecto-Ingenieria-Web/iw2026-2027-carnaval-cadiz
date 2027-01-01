package es.uca.iw.service;

import es.uca.iw.domain.Agrupacion;
import es.uca.iw.domain.Edicion;
import es.uca.iw.domain.Fase;
import es.uca.iw.domain.Sesion;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.SesionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SesionService {

    private final SesionRepository sesionRepository;
    private final AgrupacionRepository agrupacionRepository;
    private final FaseService faseService;

    public SesionService(SesionRepository sesionRepository,
                         AgrupacionRepository agrupacionRepository,
                         FaseService faseService) {
        this.sesionRepository = sesionRepository;
        this.agrupacionRepository = agrupacionRepository;
        this.faseService = faseService;
    }

    public List<Sesion> listarPorEdicion(Edicion edicion) {
        return sesionRepository.findByEdicionOrderByFechaAscHoraAsc(edicion);
    }

    @Transactional
    public Sesion crearSesion(String nombre, LocalDate fecha, LocalTime hora, Edicion edicion, Fase fase) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la sesión es obligatorio.");
        }
        if (fecha == null || hora == null) {
            throw new IllegalArgumentException("La fecha y la hora son obligatorias.");
        }
        if (edicion == null) {
            throw new IllegalArgumentException("Debes seleccionar una edición.");
        }
        if (fase == null || !edicion.getId().equals(fase.getEdicion().getId())) {
            throw new IllegalArgumentException("Debes seleccionar una fase de la edición.");
        }
        return sesionRepository.save(new Sesion(nombre.trim(), fecha, hora, edicion, fase));
    }

    @Transactional
    public void eliminarSesion(Long sesionId) {
        sesionRepository.deleteById(sesionId);
    }

    @Transactional
    public Sesion asignarAgrupacion(Long sesionId, Long agrupacionId) {
        Sesion sesion = sesionRepository.findById(sesionId)
                .orElseThrow(() -> new IllegalArgumentException("Sesión no encontrada"));
        Agrupacion agrupacion = agrupacionRepository.findById(agrupacionId)
                .orElseThrow(() -> new IllegalArgumentException("Agrupación no encontrada"));

        // Solo actúan las participantes de la fase: admitidas, de su categoría y clasificadas (RN-01)
        if (sesion.getFase() == null || !faseService.listarParticipantes(sesion.getFase()).contains(agrupacion)) {
            throw new IllegalStateException("La agrupación no participa en la fase de esta sesión.");
        }
        if (!sesion.getAgrupaciones().contains(agrupacion)) {
            sesion.getAgrupaciones().add(agrupacion);
        }
        return sesionRepository.save(sesion);
    }

    @Transactional
    public Sesion quitarAgrupacion(Long sesionId, Long agrupacionId) {
        Sesion sesion = sesionRepository.findById(sesionId)
                .orElseThrow(() -> new IllegalArgumentException("Sesión no encontrada"));
        sesion.getAgrupaciones().removeIf(a -> a.getId().equals(agrupacionId));
        return sesionRepository.save(sesion);
    }
}