package es.uca.iw.repository;

import es.uca.iw.domain.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class EdicionRepositoryTest {

    @Autowired
    private EdicionRepository edicionRepository;

    @Autowired
    private FaseRepository faseRepository;

    @Autowired
    private PenaRepository penaRepository;

    @Test
    void guardarEdicionConFasesYPena() {
        Edicion coac2027 = new Edicion(2027, "COAC 2027");
        coac2027.setEstado(EstadoEdicion.INSCRIPCION_ABIERTA);

        coac2027.addFase(new Fase("Clasificatorias", 1, Categoria.ADULTOS, true));
        coac2027.addFase(new Fase("Final", 2, Categoria.ADULTOS, true));
        coac2027.addFase(new Fase("Semifinales", 1, Categoria.INFANTILES, true));
        coac2027.addFase(new Fase("Final", 2, Categoria.INFANTILES, true));

        Edicion guardada = edicionRepository.save(coac2027);
        assertNotNull(guardada.getId());

        List<Fase> fasesAdultos = faseRepository.findByEdicionAndCategoriaOrderByOrdenAsc(guardada, Categoria.ADULTOS);
        assertEquals(2, fasesAdultos.size());
        assertEquals("Clasificatorias", fasesAdultos.get(0).getNombre());

        Pena pena = penaRepository.save(new Pena("Peña La Estrella", "Cádiz"));
        assertTrue(penaRepository.findByNombreIgnoreCase("peña la estrella").isPresent());
        assertNotNull(pena.getId());
    }
}