package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.ParticipanteRepository;
import es.uca.iw.repository.PenaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AgrupacionService {

    private final AgrupacionRepository agrupacionRepository;
    private final PenaRepository penaRepository;
    private final ParticipanteRepository participanteRepository;

    public AgrupacionService(AgrupacionRepository agrupacionRepository,
                             PenaRepository penaRepository,
                             ParticipanteRepository participanteRepository) {
        this.agrupacionRepository = agrupacionRepository;
        this.penaRepository = penaRepository;
        this.participanteRepository = participanteRepository;
    }

    @Transactional(readOnly = true)
    public List<Agrupacion> listarPorEdicion(Edicion edicion) {
        return agrupacionRepository.findByEdicionOrderByNombreAsc(edicion);
    }

    @Transactional(readOnly = true)
    public List<Pena> listarPenas() {
        return penaRepository.findAll();
    }

    @Transactional
    public Pena guardarPena(Pena pena) {
        return penaRepository.save(pena);
    }

    @Transactional
    public Agrupacion guardarAgrupacion(Agrupacion agrupacion) {
        if (agrupacion.getEdicion() != null && !agrupacion.getEdicion().esEditablePorRepresentantes()) {
            throw new IllegalStateException("La inscripción no está abierta para esta edición (RN-03).");
        }
        return agrupacionRepository.save(agrupacion);
    }

    @Transactional(readOnly = true)
    public List<Participante> listarParticipantes(Agrupacion agrupacion) {
        return participanteRepository.findByAgrupacionOrderByApellidosAscNombreAsc(agrupacion);
    }

    @Transactional
    public void agregarParticipante(Long agrupacionId, Participante participante) {
        Agrupacion agrupacion = agrupacionRepository.findById(agrupacionId)
                .orElseThrow(() -> new IllegalArgumentException("Agrupación no encontrada"));

        if (!agrupacion.getEdicion().esEditablePorRepresentantes()) {
            throw new IllegalStateException("La edición no permite modificaciones en este estado (RN-03).");
        }
        if (agrupacion.getEstado() == EstadoInscripcion.ADMITIDA) {
            throw new IllegalStateException("No se pueden modificar los participantes de una agrupación ya admitida.");
        }

        agrupacion.addParticipante(participante);
        agrupacionRepository.save(agrupacion);
    }

    @Transactional
    public void eliminarParticipante(Long agrupacionId, Participante participante) {
        Agrupacion agrupacion = agrupacionRepository.findById(agrupacionId)
                .orElseThrow(() -> new IllegalArgumentException("Agrupación no encontrada"));

        if (agrupacion.getEstado() == EstadoInscripcion.ADMITIDA) {
            throw new IllegalStateException("No se pueden eliminar participantes de una agrupación ya admitida.");
        }

        participanteRepository.deleteById(participante.getId());
    }

    @Transactional
    public Agrupacion enviarARevision(Long agrupacionId) {
        Agrupacion agrupacion = agrupacionRepository.findById(agrupacionId)
                .orElseThrow(() -> new IllegalArgumentException("Agrupación no encontrada"));

        if (!agrupacion.cumpleLimitesModalidad()) {
            Modalidad m = agrupacion.getModalidad();
            long actuales = agrupacion.contarComponentesEnEscena();
            throw new IllegalStateException(
                    "No cumple los límites de " + m.getEtiqueta() + ": tiene " + actuales +
                            " componentes en escena (mínimo " + m.getMinComponentes() +
                            ", máximo " + m.getMaxComponentes() + ").");
        }

        agrupacion.setEstado(EstadoInscripcion.PENDIENTE_REVISION);
        return agrupacionRepository.save(agrupacion);
    }

    @Transactional(readOnly = true)
    public long contarComponentesEnEscena(Agrupacion agrupacion) {
        return participanteRepository.findByAgrupacionOrderByApellidosAscNombreAsc(agrupacion).stream()
                .filter(p -> p.getRol().isCuentaEnEscena())
                .count();
    }
    @Transactional(readOnly = true)
    public List<Agrupacion> listarPendientesDeRevision(Edicion edicion) {
        return agrupacionRepository.findByEdicionOrderByNombreAsc(edicion).stream()
                .filter(a -> a.getEstado() == EstadoInscripcion.PENDIENTE_REVISION)
                .toList();
    }

    @Transactional
    public Agrupacion admitirAgrupacion(Long agrupacionId) {
        Agrupacion agrupacion = agrupacionRepository.findById(agrupacionId)
                .orElseThrow(() -> new IllegalArgumentException("Agrupación no encontrada"));

        if (agrupacion.getEstado() != EstadoInscripcion.PENDIENTE_REVISION) {
            throw new IllegalStateException("Solo se pueden admitir agrupaciones pendientes de revisión.");
        }
        if (!agrupacion.cumpleLimitesModalidad()) {
            throw new IllegalStateException("La agrupación no cumple los límites de componentes de su modalidad (RN-06).");
        }

        agrupacion.setEstado(EstadoInscripcion.ADMITIDA);
        return agrupacionRepository.save(agrupacion);
    }

    @Transactional
    public Agrupacion rechazarAgrupacion(Long agrupacionId) {
        Agrupacion agrupacion = agrupacionRepository.findById(agrupacionId)
                .orElseThrow(() -> new IllegalArgumentException("Agrupación no encontrada"));

        if (agrupacion.getEstado() != EstadoInscripcion.PENDIENTE_REVISION) {
            throw new IllegalStateException("Solo se pueden rechazar agrupaciones pendientes de revisión.");
        }

        agrupacion.setEstado(EstadoInscripcion.BORRADOR);
        return agrupacionRepository.save(agrupacion);
    }

    @Transactional(readOnly = true)
    public List<Agrupacion> listarAdmitidasPorEdicion(Edicion edicion) {
        return agrupacionRepository.findByEdicionOrderByNombreAsc(edicion).stream()
                .filter(a -> a.getEstado() == EstadoInscripcion.ADMITIDA)
                .toList();
    }
}