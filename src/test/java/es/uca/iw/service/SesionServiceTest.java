package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.EdicionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class SesionServiceTest {

    @Autowired
    private SesionService sesionService;

    @Autowired
    private EdicionRepository edicionRepository;

    @Autowired
    private AgrupacionRepository agrupacionRepository;

    @Test
    void crearSesionYAsignarAgrupacion() {
        Edicion ed = edicionRepository.save(new Edicion(2032, "COAC Sesiones"));
        Agrupacion ag = new Agrupacion("Comparsa Prueba", "Cádiz",
                Categoria.ADULTOS, Modalidad.COMPARSA, ed);
        ag.setEstado(EstadoInscripcion.ADMITIDA);
        ag = agrupacionRepository.save(ag);

        Sesion sesion = sesionService.crearSesion(
                "Preliminares - Sesión 1", LocalDate.of(2027, 1, 20), LocalTime.of(20, 0), ed, null);

        assertNotNull(sesion.getId());

        sesion = sesionService.asignarAgrupacion(sesion.getId(), ag.getId());
        assertEquals(1, sesion.getAgrupaciones().size());

        sesion = sesionService.quitarAgrupacion(sesion.getId(), ag.getId());
        assertTrue(sesion.getAgrupaciones().isEmpty());
    }
}