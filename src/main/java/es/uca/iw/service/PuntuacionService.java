package es.uca.iw.service;

import es.uca.iw.domain.Agrupacion;
import es.uca.iw.domain.Modalidad;
import es.uca.iw.domain.Fase;
import es.uca.iw.domain.Puntuacion;
import es.uca.iw.repository.FaseRepository;
import es.uca.iw.repository.PuntuacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class PuntuacionService {

    private final PuntuacionRepository puntuacionRepository;
    private final FaseRepository faseRepository;
    private final FaseService faseService;
    private final Clock reloj;

    public PuntuacionService(PuntuacionRepository puntuacionRepository,
                             FaseRepository faseRepository,
                             FaseService faseService,
                             Clock reloj) {
        this.puntuacionRepository = puntuacionRepository;
        this.faseRepository = faseRepository;
        this.faseService = faseService;
        this.reloj = reloj;
    }

    public Optional<Puntuacion> buscarPorAgrupacionFaseYJurado(Agrupacion agrupacion, Fase fase, String juradoUsername) {
        return puntuacionRepository.findByAgrupacionAndFaseAndJuradoUsername(agrupacion, fase, juradoUsername);
    }

    public List<Puntuacion> listarPorFaseYJurado(Fase fase, String juradoUsername) {
        return puntuacionRepository.findByFaseAndJuradoUsername(fase, juradoUsername);
    }

    @Transactional
    public Puntuacion guardarPuntuacion(Agrupacion agrupacion, Fase fase, String juradoUsername,
                                        double presentacion, double pasodobles, double cuples,
                                        double popurri, double tipo, String observaciones) {
        if (agrupacion == null || fase == null || juradoUsername == null || juradoUsername.isBlank()) {
            throw new IllegalArgumentException("Agrupación, fase y jurado son obligatorios.");
        }
        validarRango("Presentación", presentacion);
        validarRango("Pasodobles", pasodobles);
        validarRango("Cuplés", cuples);
        validarRango("Popurrí", popurri);
        validarRango("Tipo", tipo);

        Fase faseActual = faseRepository.findById(fase.getId())
                .orElseThrow(() -> new IllegalArgumentException("Fase no encontrada"));
        if (faseActual.isCerrada()) {
            throw new IllegalStateException("La fase está cerrada: sus puntuaciones ya no se pueden modificar.");
        }
        if (!faseService.listarParticipantes(faseActual).contains(agrupacion)) {
            throw new IllegalStateException("La agrupación no participa en esta fase.");
        }

        Puntuacion p = puntuacionRepository
                .findByAgrupacionAndFaseAndJuradoUsername(agrupacion, fase, juradoUsername)
                .orElseGet(() -> new Puntuacion(agrupacion, fase, juradoUsername));

        p.setPresentacion(presentacion);
        p.setPasodobles(pasodobles);
        p.setCuples(cuples);
        p.setPopurri(popurri);
        p.setTipo(tipo);
        p.setObservaciones(observaciones != null ? observaciones.trim() : null);
        p.setFechaActualizacion(LocalDateTime.now(reloj));

        return puntuacionRepository.save(p);
    }

    private void validarRango(String campo, double valor) {
        if (valor < 0.0 || valor > 100.0) {
            throw new IllegalArgumentException(campo + " debe estar entre 0 y 100.");
        }
    }

    public List<FilaClasificacion> obtenerClasificacionPublicada(Fase fase, Modalidad modalidad) {
        return puntuacionRepository.findByFaseAndPublicadaTrue(fase).stream()
                .filter(p -> modalidad == null || p.getAgrupacion().getModalidad() == modalidad)
                .collect(Collectors.groupingBy(Puntuacion::getAgrupacion))
                .entrySet().stream()
                .map(entry -> crearFila(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparingDouble(FilaClasificacion::puntuacionMedia).reversed())
                .toList();
    }

    /**
     * Resultado provisional de todas las participantes, incluidas las no puntuadas. Es información
     * reservada: solo lo usa Secretaría para decidir quién pasa de fase.
     */
    public List<FilaClasificacion> obtenerResultadoProvisional(Fase fase) {
        Map<Agrupacion, List<Puntuacion>> notas = puntuacionRepository.findByFase(fase).stream()
                .collect(Collectors.groupingBy(Puntuacion::getAgrupacion));
        return faseService.listarParticipantes(fase).stream()
                .map(a -> crearFila(a, notas.getOrDefault(a, List.of())))
                .sorted(Comparator.comparing((FilaClasificacion f) -> f.agrupacion().getModalidad())
                        .thenComparing(Comparator.comparingDouble(FilaClasificacion::puntuacionMedia).reversed()))
                .toList();
    }

    private FilaClasificacion crearFila(Agrupacion agrupacion, List<Puntuacion> notas) {
        double media = notas.stream().mapToDouble(Puntuacion::getTotal).average().orElse(0.0);
        return new FilaClasificacion(agrupacion, Math.round(media * 100.0) / 100.0, notas.size());
    }

    public record FilaClasificacion(Agrupacion agrupacion, double puntuacionMedia, int numJurados) {
    }
}