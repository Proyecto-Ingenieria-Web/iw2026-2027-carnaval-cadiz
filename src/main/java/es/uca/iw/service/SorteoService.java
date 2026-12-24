package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.AgrupacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

@Service
public class SorteoService {

    private final AgrupacionRepository agrupacionRepository;

    public SorteoService(AgrupacionRepository agrupacionRepository) {
        this.agrupacionRepository = agrupacionRepository;
    }

    @Transactional(readOnly = true)
    public List<Agrupacion> listarAdmitidasPorGrupo(Edicion edicion, Categoria categoria, Modalidad modalidad) {
        return agrupacionRepository.findByEdicionOrderByNombreAsc(edicion).stream()
                .filter(a -> a.getEstado() == EstadoInscripcion.ADMITIDA)
                .filter(a -> a.getCategoria() == categoria)
                .filter(a -> a.getModalidad() == modalidad)
                .sorted(Comparator.comparing(Agrupacion::getOrdenActuacion,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Agrupacion::getNombre))
                .toList();
    }

    @Transactional
    public List<Agrupacion> ejecutarSorteo(Edicion edicion, Categoria categoria, Modalidad modalidad) {
        List<Agrupacion> grupo = new ArrayList<>(listarAdmitidasPorGrupo(edicion, categoria, modalidad));
        if (grupo.isEmpty()) {
            throw new IllegalStateException("No hay agrupaciones admitidas para sortear en este grupo.");
        }

        Collections.shuffle(grupo);
        for (int i = 0; i < grupo.size(); i++) {
            grupo.get(i).setOrdenActuacion(i + 1);
        }
        return agrupacionRepository.saveAll(grupo);
    }

    @Transactional
    public void moverPosicion(Edicion edicion, Categoria categoria, Modalidad modalidad, Long agrupacionId, int direccion) {
        // direccion: -1 para subir, +1 para bajar
        List<Agrupacion> lista = new ArrayList<>(listarAdmitidasPorGrupo(edicion, categoria, modalidad));
        int idx = -1;
        for (int i = 0; i < lista.size(); i++) {
            if (lista.get(i).getId().equals(agrupacionId)) {
                idx = i;
                break;
            }
        }
        if (idx == -1) {
            return;
        }
        int nuevoIdx = idx + direccion;
        if (nuevoIdx < 0 || nuevoIdx >= lista.size()) {
            return;
        }

        // Si aún no había orden asignado, normalizamos primero
        for (int i = 0; i < lista.size(); i++) {
            if (lista.get(i).getOrdenActuacion() == null) {
                lista.get(i).setOrdenActuacion(i + 1);
            }
        }

        Agrupacion actual = lista.get(idx);
        Agrupacion vecina = lista.get(nuevoIdx);
        Integer temp = actual.getOrdenActuacion();
        actual.setOrdenActuacion(vecina.getOrdenActuacion());
        vecina.setOrdenActuacion(temp);

        agrupacionRepository.save(actual);
        agrupacionRepository.save(vecina);
    }
}