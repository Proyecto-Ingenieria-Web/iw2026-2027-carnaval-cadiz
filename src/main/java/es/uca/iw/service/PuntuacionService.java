package es.uca.iw.service;

import es.uca.iw.domain.Agrupacion;
import es.uca.iw.domain.Fase;
import es.uca.iw.domain.Puntuacion;
import es.uca.iw.repository.PuntuacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class PuntuacionService {

    private final PuntuacionRepository puntuacionRepository;

    public PuntuacionService(PuntuacionRepository puntuacionRepository) {
        this.puntuacionRepository = puntuacionRepository;
    }

    @Transactional(readOnly = true)
    public Optional<Puntuacion> buscarPorAgrupacionFaseYJurado(Agrupacion agrupacion, Fase fase, String juradoUsername) {
        return puntuacionRepository.findByAgrupacionAndFaseAndJuradoUsername(agrupacion, fase, juradoUsername);
    }

    @Transactional(readOnly = true)
    public List<Puntuacion> listarPorFaseYJurado(Fase fase, String juradoUsername) {
        return puntuacionRepository.findByFaseAndJuradoUsername(fase, juradoUsername);
    }

    @Transactional(readOnly = true)
    public List<Puntuacion> listarPublicadasPorFase(Fase fase) {
        return puntuacionRepository.findByFaseAndPublicadaTrue(fase);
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

        Puntuacion p = puntuacionRepository
                .findByAgrupacionAndFaseAndJuradoUsername(agrupacion, fase, juradoUsername)
                .orElseGet(() -> new Puntuacion(agrupacion, fase, juradoUsername));

        p.setPresentacion(presentacion);
        p.setPasodobles(pasodobles);
        p.setCuples(cuples);
        p.setPopurri(popurri);
        p.setTipo(tipo);
        p.setObservaciones(observaciones != null ? observaciones.trim() : null);
        p.setFechaActualizacion(LocalDateTime.now());

        return puntuacionRepository.save(p);
    }

    private void validarRango(String campo, double valor) {
        if (valor < 0.0 || valor > 100.0) {
            throw new IllegalArgumentException(campo + " debe estar entre 0 y 100.");
        }
    }
}