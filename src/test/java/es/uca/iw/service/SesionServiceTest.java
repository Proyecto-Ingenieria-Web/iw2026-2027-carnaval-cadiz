package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.EdicionRepository;
import es.uca.iw.repository.FaseRepository;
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

    @Autowired
    private EdicionService edicionService;

    @Autowired
    private FaseRepository faseRepository;

    @Test
    void crearSesionYAsignarAgrupacion() {
        Edicion ed = edicionRepository.save(new Edicion(2032, "COAC Sesiones"));
        edicionService.crearFasesEstandar(ed.getId());
        Fase fase = primeraFase(ed, Categoria.ADULTOS);
        Agrupacion ag = new Agrupacion("Comparsa Prueba", "Cádiz",
                Categoria.ADULTOS, Modalidad.COMPARSA, ed);
        ag.setEstado(EstadoInscripcion.ADMITIDA);
        ag = agrupacionRepository.save(ag);

        Sesion sesion = sesionService.crearSesion(
                "Clasificatorias - Sesión 1", LocalDate.of(2027, 1, 20), LocalTime.of(20, 0), ed, fase);

        assertNotNull(sesion.getId());

        sesion = sesionService.asignarAgrupacion(sesion.getId(), ag.getId());
        assertEquals(1, sesion.getAgrupaciones().size());

        sesion = sesionService.quitarAgrupacion(sesion.getId(), ag.getId());
        assertTrue(sesion.getAgrupaciones().isEmpty());
    }

    @Test
    void noMezclaCategoriasNiAdmiteBorradoresEnUnaSesion() {
        Edicion ed = edicionRepository.save(new Edicion(2033, "COAC Categorías"));
        edicionService.crearFasesEstandar(ed.getId());
        Sesion sesion = sesionService.crearSesion("Semifinal infantil", LocalDate.of(2033, 1, 20),
                LocalTime.of(18, 0), ed, primeraFase(ed, Categoria.INFANTILES));

        Agrupacion adulta = new Agrupacion("Adulta", "Cádiz", Categoria.ADULTOS, Modalidad.COMPARSA, ed);
        adulta.setEstado(EstadoInscripcion.ADMITIDA);
        Long idAdulta = agrupacionRepository.save(adulta).getId();
        Long idBorrador = agrupacionRepository.save(
                new Agrupacion("Borrador", "Cádiz", Categoria.INFANTILES, Modalidad.COMPARSA, ed)).getId();

        assertThrows(IllegalStateException.class, () -> sesionService.asignarAgrupacion(sesion.getId(), idAdulta));
        assertThrows(IllegalStateException.class, () -> sesionService.asignarAgrupacion(sesion.getId(), idBorrador));
    }

    @Test
    void laSesionExigeUnaFaseDeSuEdicion() {
        Edicion ed = edicionRepository.save(new Edicion(2034, "COAC Fases"));
        Fase ajena = faseRepository.findAll().getFirst();

        assertThrows(IllegalArgumentException.class, () -> sesionService.crearSesion(
                "Sin fase", LocalDate.of(2034, 1, 20), LocalTime.of(20, 0), ed, null));
        assertThrows(IllegalArgumentException.class, () -> sesionService.crearSesion(
                "Fase ajena", LocalDate.of(2034, 1, 20), LocalTime.of(20, 0), ed, ajena));
    }

    private Fase primeraFase(Edicion edicion, Categoria categoria) {
        return edicionService.listarFases(edicion, categoria).getFirst();
    }
}