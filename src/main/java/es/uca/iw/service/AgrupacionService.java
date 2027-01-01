package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.EdicionRepository;
import es.uca.iw.repository.FaseRepository;
import es.uca.iw.repository.ParticipanteRepository;
import es.uca.iw.repository.PenaRepository;
import es.uca.iw.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AgrupacionService {

    private static final Logger LOG = LoggerFactory.getLogger(AgrupacionService.class);
    private static final Long SIN_ID = -1L;

    private final AgrupacionRepository agrupacionRepository;
    private final EdicionRepository edicionRepository;
    private final FaseRepository faseRepository;
    private final PenaRepository penaRepository;
    private final ParticipanteRepository participanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioActual usuarioActual;
    private final Clock reloj;

    public AgrupacionService(AgrupacionRepository agrupacionRepository,
                             EdicionRepository edicionRepository,
                             FaseRepository faseRepository,
                             PenaRepository penaRepository,
                             ParticipanteRepository participanteRepository,
                             UsuarioRepository usuarioRepository,
                             UsuarioActual usuarioActual,
                             Clock reloj) {
        this.agrupacionRepository = agrupacionRepository;
        this.edicionRepository = edicionRepository;
        this.faseRepository = faseRepository;
        this.penaRepository = penaRepository;
        this.participanteRepository = participanteRepository;
        this.usuarioRepository = usuarioRepository;
        this.usuarioActual = usuarioActual;
        this.reloj = reloj;
    }

    /** Secretaría gestiona todas las agrupaciones; un representante, solo las suyas. */
    public List<Agrupacion> listarGestionables(Edicion edicion) {
        if (usuarioActual.tieneRol(RolUsuario.SECRETARIA)) {
            return agrupacionRepository.findByEdicionOrderByNombreAsc(edicion);
        }
        return usuarioActual.username()
                .map(u -> agrupacionRepository
                        .findByEdicionAndRepresentanteUsernameIgnoreCaseOrderByNombreAsc(edicion, u))
                .orElseGet(List::of);
    }

    public List<Pena> listarPenas() {
        return penaRepository.findAll();
    }

    @Transactional
    public Pena guardarPena(Pena pena) {
        if (penaRepository.findByNombreIgnoreCase(pena.getNombre()).isPresent()) {
            throw new IllegalStateException("Ya existe una peña con ese nombre.");
        }
        return penaRepository.save(pena);
    }

    /** La peña es un dato opcional que Secretaría asocia al margen de la inscripción (RN-04). */
    @Transactional
    public void asignarPena(Long agrupacionId, Pena pena) {
        if (!usuarioActual.tieneRol(RolUsuario.SECRETARIA)) {
            throw new IllegalStateException("Solo Secretaría puede asociar una peña.");
        }
        buscar(agrupacionId).setPena(pena);
    }

    /** Da de alta una inscripción en borrador y la asocia al representante que la crea. */
    @Transactional
    public Agrupacion guardarAgrupacion(Agrupacion agrupacion) {
        if (agrupacion.getId() != null) {
            throw new IllegalArgumentException("La agrupación ya está inscrita.");
        }
        // Se recarga la edición: la que muestra la vista puede estar desactualizada
        Edicion edicion = edicionRepository.findById(agrupacion.getEdicion().getId())
                .orElseThrow(() -> new IllegalArgumentException("Edición no encontrada"));
        if (!edicion.esEditablePorRepresentantes(LocalDate.now(reloj))) {
            throw new IllegalStateException("La inscripción no está abierta para esta edición (RN-03).");
        }
        comprobarNombreLibre(edicion, agrupacion.getCategoria(), agrupacion.getModalidad(),
                agrupacion.getNombre(), SIN_ID);
        agrupacion.setEdicion(edicion);
        if (usuarioActual.tieneRol(RolUsuario.REPRESENTANTE)) {
            agrupacion.setRepresentante(usuarioActual.username()
                    .flatMap(usuarioRepository::findByUsernameIgnoreCase)
                    .orElseThrow(() -> new IllegalStateException("Representante no encontrado.")));
        }
        return agrupacionRepository.save(agrupacion);
    }

    @Transactional
    public void actualizarDatos(Long agrupacionId, Long version, String nombre, String localidad,
                                Categoria categoria, Modalidad modalidad) {
        Agrupacion agrupacion = buscarEditable(agrupacionId);
        if (!Objects.equals(version, agrupacion.getVersion())) {
            throw new OptimisticLockingFailureException("La agrupación ha cambiado desde que se abrió.");
        }
        if (agrupacion.getEstado() == EstadoInscripcion.ADMITIDA
                && (agrupacion.getCategoria() != categoria || agrupacion.getModalidad() != modalidad)) {
            throw new IllegalStateException(
                    "No se puede cambiar la categoría ni la modalidad de una agrupación ya admitida.");
        }
        comprobarNombreLibre(agrupacion.getEdicion(), categoria, modalidad, nombre, agrupacionId);
        agrupacion.setNombre(nombre);
        agrupacion.setLocalidad(localidad);
        agrupacion.setCategoria(categoria);
        agrupacion.setModalidad(modalidad);
    }

    /** Listado completo, con datos privados: solo para Secretaría y el representante de la agrupación (RN-05). */
    public List<Participante> listarParticipantes(Agrupacion agrupacion) {
        return participanteRepository.findByAgrupacionOrderByApellidosAscNombreAsc(
                buscarGestionable(agrupacion.getId()));
    }

    /** Ficha pública: sin datos privados y solo de agrupaciones admitidas (RN-05). */
    public List<ComponentePublico> listarComponentesPublicos(Long agrupacionId) {
        Agrupacion agrupacion = buscar(agrupacionId);
        if (agrupacion.getEstado() != EstadoInscripcion.ADMITIDA) {
            throw noEncontrada();
        }
        return participanteRepository.findByAgrupacionOrderByApellidosAscNombreAsc(agrupacion).stream()
                .map(p -> new ComponentePublico(p.getNombre(), p.getApellidos(), p.getRol()))
                .toList();
    }

    @Transactional
    public void agregarParticipante(Long agrupacionId, Participante participante) {
        Agrupacion agrupacion = buscarEditable(agrupacionId);
        agrupacion.addParticipante(participante);
        comprobarLimitesSiAdmitida(agrupacion);
        agrupacionRepository.save(agrupacion);
    }

    @Transactional
    public void eliminarParticipante(Long agrupacionId, Participante participante) {
        Agrupacion agrupacion = buscarEditable(agrupacionId);
        Participante existente = agrupacion.getParticipantes().stream()
                .filter(p -> p.getId().equals(participante.getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("El participante no pertenece a esta agrupación."));
        // orphanRemoval borra el participante al quitarlo de la lista
        agrupacion.getParticipantes().remove(existente);
        comprobarLimitesSiAdmitida(agrupacion);
    }

    @Transactional
    public Agrupacion enviarARevision(Long agrupacionId) {
        Agrupacion agrupacion = buscarEditable(agrupacionId);
        if (agrupacion.getEstado() != EstadoInscripcion.BORRADOR) {
            throw new IllegalStateException("Solo se pueden enviar a revisión agrupaciones en borrador.");
        }
        comprobarLimites(agrupacion);
        agrupacion.setEstado(EstadoInscripcion.PENDIENTE_REVISION);
        return agrupacionRepository.save(agrupacion);
    }

    /** Componentes en escena por id de agrupación, en una sola consulta. Las que no tienen ninguno no aparecen. */
    public Map<Long, Long> contarComponentesEnEscena(List<Agrupacion> agrupaciones) {
        if (agrupaciones.isEmpty()) {
            return Map.of();
        }
        List<RolParticipante> enEscena = Arrays.stream(RolParticipante.values())
                .filter(RolParticipante::isCuentaEnEscena)
                .toList();
        return participanteRepository.contarPorAgrupacion(agrupaciones, enEscena).stream()
                .collect(Collectors.toMap(ParticipanteRepository.Recuento::getAgrupacionId,
                        ParticipanteRepository.Recuento::getTotal));
    }

    public List<Agrupacion> listarPendientesDeRevision(Edicion edicion) {
        return agrupacionRepository.findByEdicionOrderByNombreAsc(edicion).stream()
                .filter(a -> a.getEstado() == EstadoInscripcion.PENDIENTE_REVISION)
                .toList();
    }

    @Transactional
    public Agrupacion admitirAgrupacion(Long agrupacionId) {
        Agrupacion agrupacion = buscar(agrupacionId);

        if (agrupacion.getEstado() != EstadoInscripcion.PENDIENTE_REVISION) {
            throw new IllegalStateException("Solo se pueden admitir agrupaciones pendientes de revisión.");
        }
        if (faseRepository.existsByEdicionAndCategoriaAndCerradaTrue(
                agrupacion.getEdicion(), agrupacion.getCategoria())) {
            throw new IllegalStateException(
                    "No se pueden admitir agrupaciones: ya se ha cerrado alguna fase de su categoría.");
        }
        comprobarLimites(agrupacion);

        agrupacion.setEstado(EstadoInscripcion.ADMITIDA);
        return agrupacionRepository.save(agrupacion);
    }

    @Transactional
    public Agrupacion rechazarAgrupacion(Long agrupacionId) {
        Agrupacion agrupacion = buscar(agrupacionId);

        if (agrupacion.getEstado() != EstadoInscripcion.PENDIENTE_REVISION) {
            throw new IllegalStateException("Solo se pueden rechazar agrupaciones pendientes de revisión.");
        }

        agrupacion.setEstado(EstadoInscripcion.BORRADOR);
        return agrupacionRepository.save(agrupacion);
    }

    public List<Agrupacion> listarAdmitidasPorEdicion(Edicion edicion) {
        return agrupacionRepository.findByEdicionOrderByNombreAsc(edicion).stream()
                .filter(a -> a.getEstado() == EstadoInscripcion.ADMITIDA)
                .toList();
    }

    private Agrupacion buscar(Long agrupacionId) {
        return agrupacionRepository.findById(agrupacionId).orElseThrow(AgrupacionService::noEncontrada);
    }

    /** Una agrupación ajena se trata como inexistente para no revelar su contenido. */
    private Agrupacion buscarGestionable(Long agrupacionId) {
        Agrupacion agrupacion = buscar(agrupacionId);
        if (usuarioActual.tieneRol(RolUsuario.SECRETARIA)) {
            return agrupacion;
        }
        boolean esSuya = agrupacion.getRepresentante() != null && usuarioActual.username()
                .filter(u -> u.equalsIgnoreCase(agrupacion.getRepresentante().getUsername()))
                .isPresent();
        if (!esSuya) {
            LOG.warn("event=acceso_denegado usuario={} agrupacion={}",
                    usuarioActual.username().orElse("anónimo"), agrupacionId);
            throw noEncontrada();
        }
        return agrupacion;
    }

    /**
     * El representante solo modifica borradores dentro de plazo. Después, los cambios los hace
     * Secretaría y quedan registrados en el log (RN-03).
     */
    private Agrupacion buscarEditable(Long agrupacionId) {
        Agrupacion agrupacion = buscarGestionable(agrupacionId);
        boolean enPlazo = agrupacion.getEdicion().esEditablePorRepresentantes(LocalDate.now(reloj));
        boolean borrador = agrupacion.getEstado() == EstadoInscripcion.BORRADOR;
        if (enPlazo && borrador) {
            return agrupacion;
        }
        if (!usuarioActual.tieneRol(RolUsuario.SECRETARIA)) {
            throw new IllegalStateException(enPlazo
                    ? "Solo se pueden modificar inscripciones en borrador. Contacta con Secretaría."
                    : "La edición no permite modificaciones en este estado (RN-03).");
        }
        LOG.info("event=correccion_secretaria usuario={} agrupacion={} estado={} edicion={}",
                usuarioActual.username().orElse(""), agrupacionId, agrupacion.getEstado(),
                agrupacion.getEdicion().getAnio());
        return agrupacion;
    }

    private void comprobarNombreLibre(Edicion edicion, Categoria categoria, Modalidad modalidad,
                                      String nombre, Long idPropio) {
        if (agrupacionRepository.existsByEdicionAndCategoriaAndModalidadAndNombreIgnoreCaseAndIdNot(
                edicion, categoria, modalidad, nombre, idPropio)) {
            throw new IllegalStateException(
                    "Ya existe una agrupación con ese nombre en la misma categoría y modalidad.");
        }
    }

    private void comprobarLimitesSiAdmitida(Agrupacion agrupacion) {
        if (agrupacion.getEstado() == EstadoInscripcion.ADMITIDA && !agrupacion.isHistorica()) {
            comprobarLimites(agrupacion);
        }
    }

    private void comprobarLimites(Agrupacion agrupacion) {
        if (!agrupacion.cumpleLimitesModalidad()) {
            Modalidad m = agrupacion.getModalidad();
            throw new IllegalStateException(
                    "No cumple los límites de " + m.getEtiqueta() + ": tiene " + agrupacion.contarComponentesEnEscena() +
                            " componentes en escena (mínimo " + m.getMinComponentes() +
                            ", máximo " + m.getMaxComponentes() + ").");
        }
    }

    private static IllegalArgumentException noEncontrada() {
        return new IllegalArgumentException("Agrupación no encontrada");
    }

    public record ComponentePublico(String nombre, String apellidos, RolParticipante rol) {
    }
}
