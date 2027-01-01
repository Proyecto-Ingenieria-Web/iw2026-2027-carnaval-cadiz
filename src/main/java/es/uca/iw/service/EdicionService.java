package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.EdicionRepository;
import es.uca.iw.repository.FaseRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class EdicionService {

    private final EdicionRepository edicionRepository;
    private final FaseRepository faseRepository;

    public EdicionService(EdicionRepository edicionRepository, FaseRepository faseRepository) {
        this.edicionRepository = edicionRepository;
        this.faseRepository = faseRepository;
    }

    public List<Edicion> listarTodas() {
        return edicionRepository.findAllByOrderByAnioDesc();
    }

    @Transactional
    public Edicion guardarEdicion(Edicion edicion) {
        if (edicionRepository.findByAnio(edicion.getAnio()).filter(e -> !e.equals(edicion)).isPresent()) {
            throw new IllegalStateException("Ya existe una edición para el año " + edicion.getAnio() + ".");
        }
        validarPlazo(edicion.getFechaInicioInscripcion(), edicion.getFechaFinInscripcion());
        return edicionRepository.save(edicion);
    }

    @Transactional
    public void actualizarEdicion(Long edicionId, Long version, String nombre, EstadoEdicion estado,
                                  LocalDate inicioInscripcion, LocalDate finInscripcion) {
        Edicion edicion = edicionRepository.findById(edicionId)
                .orElseThrow(() -> new IllegalArgumentException("Edición no encontrada"));
        if (!Objects.equals(version, edicion.getVersion())) {
            throw new OptimisticLockingFailureException("La edición ha cambiado desde que se abrió.");
        }
        validarPlazo(inicioInscripcion, finInscripcion);
        edicion.setNombre(nombre);
        edicion.setEstado(estado);
        edicion.setFechaInicioInscripcion(inicioInscripcion);
        edicion.setFechaFinInscripcion(finInscripcion);
    }

    private void validarPlazo(LocalDate inicio, LocalDate fin) {
        if (inicio != null && fin != null && fin.isBefore(inicio)) {
            throw new IllegalStateException("El fin de la inscripción no puede ser anterior al inicio.");
        }
    }

    @Transactional
    public void crearFasesEstandar(Long edicionId) {
        Edicion edicion = edicionRepository.findById(edicionId)
                .orElseThrow(() -> new IllegalArgumentException("Edición no encontrada"));

        if (!edicion.getFases().isEmpty()) {
            return;
        }

        // Adultos: 4 fases (RN-01, RN-02)
        edicion.addFase(new Fase("Clasificatorias", 1, Categoria.ADULTOS, true));
        edicion.addFase(new Fase("Cuartos de Final", 2, Categoria.ADULTOS, true));
        edicion.addFase(new Fase("Semifinales", 3, Categoria.ADULTOS, true));
        edicion.addFase(new Fase("Gran Final", 4, Categoria.ADULTOS, true));

        // Juveniles e Infantiles: 2 fases
        edicion.addFase(new Fase("Semifinales", 1, Categoria.JUVENILES, true));
        edicion.addFase(new Fase("Final", 2, Categoria.JUVENILES, true));
        edicion.addFase(new Fase("Semifinales", 1, Categoria.INFANTILES, true));
        edicion.addFase(new Fase("Final", 2, Categoria.INFANTILES, true));

        edicionRepository.save(edicion);
    }

    public List<Fase> listarFases(Edicion edicion, Categoria categoria) {
        return faseRepository.findByEdicionAndCategoriaOrderByOrdenAsc(edicion, categoria);
    }

    @Transactional
    public Fase agregarFase(Long edicionId, Fase fase) {
        Edicion edicion = edicionRepository.findById(edicionId)
                .orElseThrow(() -> new IllegalArgumentException("Edición no encontrada"));
        List<Fase> existentes = listarFases(edicion, fase.getCategoria());
        if (existentes.stream().anyMatch(f -> f.getOrden().equals(fase.getOrden()))) {
            throw new IllegalStateException("Ya existe una fase con ese orden en la categoría.");
        }
        if (existentes.stream().anyMatch(Fase::isCerrada)) {
            throw new IllegalStateException("No se pueden añadir fases: ya hay alguna cerrada en la categoría.");
        }
        edicion.addFase(fase);
        return faseRepository.save(fase);
    }
}