package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.FaseRepository;
import es.uca.iw.repository.PuntuacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Avance del concurso: quién participa en cada fase y qué ocurre al cerrarla. */
@Service
@Transactional(readOnly = true)
public class FaseService {

    private final FaseRepository faseRepository;
    private final AgrupacionRepository agrupacionRepository;
    private final PuntuacionRepository puntuacionRepository;

    public FaseService(FaseRepository faseRepository,
                       AgrupacionRepository agrupacionRepository,
                       PuntuacionRepository puntuacionRepository) {
        this.faseRepository = faseRepository;
        this.agrupacionRepository = agrupacionRepository;
        this.puntuacionRepository = puntuacionRepository;
    }

    /**
     * En la primera fase participan todas las admitidas de la categoría; en las demás, las clasificadas
     * de la fase anterior (ninguna mientras esta siga abierta).
     */
    public List<Agrupacion> listarParticipantes(Fase fase) {
        Fase actual = buscar(fase.getId());
        return anterior(actual)
                .map(previa -> faseRepository.buscarClasificadas(previa.getId()))
                .orElseGet(() -> agrupacionRepository.findByEdicionAndCategoriaAndEstadoOrderByNombreAsc(
                        actual.getEdicion(), actual.getCategoria(), EstadoInscripcion.ADMITIDA));
    }

    public boolean esUltima(Fase fase) {
        return siguiente(buscar(fase.getId())).isEmpty();
    }

    /**
     * Cierra la fase: las notas dejan de ser modificables y se publican solo las de las agrupaciones
     * eliminadas. Al cerrar la última fase se publican todas las de la categoría (RN-09).
     *
     * @param clasificadasIds agrupaciones que pasan de fase; se ignora en la última y en las fases sin criba
     */
    @Transactional
    public void cerrar(Long faseId, Set<Long> clasificadasIds) {
        Fase fase = buscar(faseId);
        if (anterior(fase).filter(f -> !f.isCerrada()).isPresent()) {
            throw new IllegalStateException("Antes hay que cerrar la fase anterior.");
        }
        List<Agrupacion> participantes = listarParticipantes(fase);
        if (participantes.isEmpty()) {
            throw new IllegalStateException("La fase no tiene agrupaciones participantes.");
        }

        fase.cerrar(determinarClasificadas(fase, participantes, clasificadasIds));

        puntuacionRepository.findByFaseEdicionAndFaseCategoria(fase.getEdicion(), fase.getCategoria()).stream()
                .filter(p -> !fase.getClasificadas().contains(p.getAgrupacion()))
                .forEach(p -> p.setPublicada(true));
    }

    private Set<Agrupacion> determinarClasificadas(Fase fase, List<Agrupacion> participantes, Set<Long> ids) {
        if (siguiente(fase).isEmpty()) {
            return Set.of();
        }
        if (!fase.isConCriba()) {
            return new HashSet<>(participantes);
        }
        Set<Agrupacion> clasificadas = participantes.stream()
                .filter(a -> ids.contains(a.getId()))
                .collect(Collectors.toSet());
        if (clasificadas.isEmpty()) {
            throw new IllegalStateException("Selecciona al menos una agrupación clasificada.");
        }
        if (clasificadas.size() != ids.size()) {
            throw new IllegalStateException("Alguna agrupación seleccionada no participa en esta fase.");
        }
        return clasificadas;
    }

    private Fase buscar(Long faseId) {
        return faseRepository.findById(faseId)
                .orElseThrow(() -> new IllegalArgumentException("Fase no encontrada"));
    }

    private Optional<Fase> anterior(Fase fase) {
        return fasesDeLaCategoria(fase).stream()
                .filter(f -> f.getOrden() < fase.getOrden())
                .reduce((primera, segunda) -> segunda);
    }

    private Optional<Fase> siguiente(Fase fase) {
        return fasesDeLaCategoria(fase).stream()
                .filter(f -> f.getOrden() > fase.getOrden())
                .findFirst();
    }

    private List<Fase> fasesDeLaCategoria(Fase fase) {
        return faseRepository.findByEdicionAndCategoriaOrderByOrdenAsc(fase.getEdicion(), fase.getCategoria());
    }
}
