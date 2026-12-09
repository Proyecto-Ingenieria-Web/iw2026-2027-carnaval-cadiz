package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.PenaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AgrupacionService {

    private final AgrupacionRepository agrupacionRepository;
    private final PenaRepository penaRepository;

    public AgrupacionService(AgrupacionRepository agrupacionRepository, PenaRepository penaRepository) {
        this.agrupacionRepository = agrupacionRepository;
        this.penaRepository = penaRepository;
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
}