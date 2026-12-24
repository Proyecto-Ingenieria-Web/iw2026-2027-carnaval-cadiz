package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.EdicionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class SorteoServiceTest {

    @Autowired
    private SorteoService sorteoService;

    @Autowired
    private EdicionRepository edicionRepository;

    @Autowired
    private AgrupacionRepository agrupacionRepository;

    @Test
    void sorteoAsignaPosicionesUnicasYPermiteAjusteManual() {
        Edicion ed = edicionRepository.save(new Edicion(2031, "COAC Sorteo"));

        for (int i = 1; i <= 3; i++) {
            Agrupacion ag = new Agrupacion("Chirigota " + i, "Cádiz",
                    Categoria.ADULTOS, Modalidad.CHIRIGOTA, ed);
            ag.setEstado(EstadoInscripcion.ADMITIDA);
            agrupacionRepository.save(ag);
        }

        List<Agrupacion> sorteadas = sorteoService.ejecutarSorteo(ed, Categoria.ADULTOS, Modalidad.CHIRIGOTA);
        Set<Integer> posiciones = sorteadas.stream()
                .map(Agrupacion::getOrdenActuacion)
                .collect(Collectors.toSet());

        assertEquals(Set.of(1, 2, 3), posiciones);

        // Mover la primera hacia abajo
        List<Agrupacion> ordenadas = sorteoService.listarAdmitidasPorGrupo(ed, Categoria.ADULTOS, Modalidad.CHIRIGOTA);
        Long idPrimero = ordenadas.get(0).getId();
        Long idSegundo = ordenadas.get(1).getId();

        sorteoService.moverPosicion(ed, Categoria.ADULTOS, Modalidad.CHIRIGOTA, idPrimero, +1);

        List<Agrupacion> trasMover = sorteoService.listarAdmitidasPorGrupo(ed, Categoria.ADULTOS, Modalidad.CHIRIGOTA);
        assertEquals(idSegundo, trasMover.get(0).getId());
        assertEquals(idPrimero, trasMover.get(1).getId());
    }
}