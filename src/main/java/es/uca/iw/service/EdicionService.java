package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.EdicionRepository;
import es.uca.iw.repository.FaseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EdicionService {

    private final EdicionRepository edicionRepository;
    private final FaseRepository faseRepository;

    public EdicionService(EdicionRepository edicionRepository, FaseRepository faseRepository) {
        this.edicionRepository = edicionRepository;
        this.faseRepository = faseRepository;
    }

    @Transactional(readOnly = true)
    public List<Edicion> listarTodas() {
        return edicionRepository.findAllByOrderByAnioDesc();
    }

    @Transactional
    public Edicion guardarEdicion(Edicion edicion) {
        return edicionRepository.save(edicion);
    }

    @Transactional
    public void crearFasesEstandar(Long edicionId) {
        Edicion edicion = edicionRepository.findById(edicionId)
                .orElseThrow(() -> new IllegalArgumentException("Edición no encontrada"));

        if (!edicion.getFases().isEmpty()) {
            return;
        }

        // Adultos: 4 fases (RN-01, RN-02)
        edicion.addFase(new Fase("Preliminares", 1, Categoria.ADULTOS, true));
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

    @Transactional(readOnly = true)
    public List<Fase> listarFases(Edicion edicion, Categoria categoria) {
        return faseRepository.findByEdicionAndCategoriaOrderByOrdenAsc(edicion, categoria);
    }

    @Transactional
    public Fase agregarFase(Long edicionId, Fase fase) {
        Edicion edicion = edicionRepository.findById(edicionId)
                .orElseThrow(() -> new IllegalArgumentException("Edición no encontrada"));
        edicion.addFase(fase);
        edicionRepository.save(edicion);
        return fase;
    }
}