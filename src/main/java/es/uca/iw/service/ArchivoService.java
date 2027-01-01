package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.EdicionRepository;
import es.uca.iw.repository.MaterialHistoricoRepository;
import es.uca.iw.repository.ParticipanteRepository;
import es.uca.iw.service.AgrupacionService.ComponentePublico;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Archivo histórico: consulta pública de las ediciones finalizadas y catalogación por Secretaría (RN-10). */
@Service
@Transactional(readOnly = true)
public class ArchivoService {

    private static final Logger LOG = LoggerFactory.getLogger(ArchivoService.class);
    private static final Sort ORDEN = Sort.by(Sort.Order.desc("edicion.anio"), Sort.Order.asc("nombre"),
            Sort.Order.asc("id"));

    private final AgrupacionRepository agrupacionRepository;
    private final EdicionRepository edicionRepository;
    private final ParticipanteRepository participanteRepository;
    private final MaterialHistoricoRepository materialRepository;
    private final UsuarioActual usuarioActual;

    public ArchivoService(AgrupacionRepository agrupacionRepository,
                          EdicionRepository edicionRepository,
                          ParticipanteRepository participanteRepository,
                          MaterialHistoricoRepository materialRepository,
                          UsuarioActual usuarioActual) {
        this.agrupacionRepository = agrupacionRepository;
        this.edicionRepository = edicionRepository;
        this.participanteRepository = participanteRepository;
        this.materialRepository = materialRepository;
        this.usuarioActual = usuarioActual;
    }

    public List<Edicion> listarEdiciones() {
        return edicionRepository.findByEstadoOrderByAnioDesc(EstadoEdicion.FINALIZADA);
    }

    public List<Agrupacion> buscar(FiltroArchivo filtro, Pageable pagina) {
        Pageable ordenada = PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(), ORDEN);
        return agrupacionRepository.findAll(filtro.especificacion(), ordenada).getContent();
    }

    public long contar(FiltroArchivo filtro) {
        return agrupacionRepository.count(filtro.especificacion());
    }

    /** Ficha pública; vacía si la agrupación no existe o su edición no ha finalizado. */
    public Optional<FichaHistorica> buscarFicha(Long agrupacionId) {
        return agrupacionRepository.findById(agrupacionId).filter(ArchivoService::estaArchivada).map(a -> {
            List<ComponentePublico> personas = participanteRepository
                    .findByAgrupacionOrderByApellidosAscNombreAsc(a).stream()
                    .map(p -> new ComponentePublico(p.getNombre(), p.getApellidos(), p.getRol()))
                    .toList();
            return new FichaHistorica(a.getNombre(), a.getEdicion().getNombre(), a.getLocalidad(),
                    a.getCategoria(), a.getModalidad(), a.getPremio(),
                    a.getPena() != null ? a.getPena().getNombre() : null,
                    personas, materialRepository.findByAgrupacionIdOrderByTipoAscTituloAsc(agrupacionId));
        });
    }

    /** Agrupaciones de una edición finalizada que Secretaría puede catalogar. */
    public List<Agrupacion> listarCatalogables(Edicion edicion) {
        exigirSecretaria();
        return agrupacionRepository.findByEdicionOrderByNombreAsc(edicion).stream()
                .filter(ArchivoService::estaArchivada)
                .toList();
    }

    public List<MaterialHistorico> listarMateriales(Long agrupacionId) {
        exigirSecretaria();
        return materialRepository.findByAgrupacionIdOrderByTipoAscTituloAsc(agrupacionId);
    }

    /** Incorpora una agrupación de una edición antigua, que no pasó por la inscripción. */
    @Transactional
    public Agrupacion catalogar(Long edicionId, String nombre, String localidad,
                                Categoria categoria, Modalidad modalidad) {
        exigirSecretaria();
        Edicion edicion = edicionRepository.findById(edicionId)
                .filter(e -> e.getEstado() == EstadoEdicion.FINALIZADA)
                .orElseThrow(() -> new IllegalStateException("Solo se cataloga en ediciones finalizadas."));
        if (nombre == null || nombre.isBlank() || localidad == null || localidad.isBlank()
                || categoria == null || modalidad == null) {
            throw new IllegalStateException("Nombre, localidad, categoría y modalidad son obligatorios.");
        }
        if (agrupacionRepository.existsByEdicionAndCategoriaAndModalidadAndNombreIgnoreCaseAndIdNot(
                edicion, categoria, modalidad, nombre.trim(), -1L)) {
            throw new IllegalStateException("Esa agrupación ya está en el archivo de la edición.");
        }
        Agrupacion agrupacion = new Agrupacion(nombre.trim(), localidad.trim(), categoria, modalidad, edicion);
        agrupacion.setEstado(EstadoInscripcion.ADMITIDA);
        agrupacion.setHistorica(true);
        Agrupacion guardada = agrupacionRepository.save(agrupacion);
        registrar("archivo_agrupacion", guardada.getId());
        return guardada;
    }

    @Transactional
    public void asignarPremio(Long agrupacionId, Premio premio) {
        buscarCatalogable(agrupacionId).setPremio(premio);
        registrar("archivo_premio", agrupacionId);
    }

    @Transactional
    public void agregarMaterial(Long agrupacionId, TipoMaterial tipo, String titulo, String texto, String enlace) {
        materialRepository.save(new MaterialHistorico(buscarCatalogable(agrupacionId), tipo, titulo, texto, enlace));
        registrar("archivo_material_agregado", agrupacionId);
    }

    @Transactional
    public void eliminarMaterial(Long materialId) {
        exigirSecretaria();
        materialRepository.findById(materialId).ifPresent(m -> {
            materialRepository.delete(m);
            registrar("archivo_material_eliminado", m.getAgrupacion().getId());
        });
    }

    private Agrupacion buscarCatalogable(Long agrupacionId) {
        exigirSecretaria();
        return agrupacionRepository.findById(agrupacionId)
                .filter(ArchivoService::estaArchivada)
                .orElseThrow(() -> new IllegalStateException("La agrupación no está en el archivo histórico."));
    }

    private static boolean estaArchivada(Agrupacion agrupacion) {
        return agrupacion.getEstado() == EstadoInscripcion.ADMITIDA
                && agrupacion.getEdicion().getEstado() == EstadoEdicion.FINALIZADA;
    }

    private void exigirSecretaria() {
        if (!usuarioActual.tieneRol(RolUsuario.SECRETARIA)) {
            LOG.warn("event=acceso_denegado usuario={} recurso=archivo", usuarioActual.username().orElse("anónimo"));
            throw new IllegalStateException("Solo Secretaría puede catalogar el archivo histórico.");
        }
    }

    private void registrar(String evento, Long agrupacionId) {
        LOG.info("event={} usuario={} agrupacion={}", evento, usuarioActual.username().orElse(""), agrupacionId);
    }

    public record FichaHistorica(String nombre, String edicion, String localidad, Categoria categoria,
                                 Modalidad modalidad, Premio premio, String pena,
                                 List<ComponentePublico> personas, List<MaterialHistorico> materiales) {
    }
}
