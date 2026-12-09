package es.uca.iw.repository;

import es.uca.iw.domain.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class AgrupacionRepositoryTest {

    @Autowired
    private EdicionRepository edicionRepository;

    @Autowired
    private AgrupacionRepository agrupacionRepository;

    @Test
    void guardarAgrupacionYValidarLimitesModalidad() {
        Edicion edicion = edicionRepository.save(new Edicion(2027, "COAC 2027"));

        Agrupacion cuarteto = new Agrupacion(
                "Los del puente", "Cádiz", Categoria.ADULTOS, Modalidad.CUARTETO, edicion);

        cuarteto.addParticipante(new Participante("Juan", "Pérez", RolParticipante.AUTOR_LETRA_Y_MUSICA));
        cuarteto.addParticipante(new Participante("Ana", "Gómez", RolParticipante.DIRECTOR));
        cuarteto.addParticipante(new Participante("Luis", "Ruiz", RolParticipante.COMPONENTE));
        assertFalse(cuarteto.cumpleLimitesModalidad()); // Solo 2 en escena (mínimo 3)

        cuarteto.addParticipante(new Participante("Marta", "Díaz", RolParticipante.COMPONENTE));
        assertTrue(cuarteto.cumpleLimitesModalidad()); // 3 en escena + 1 autor

        Agrupacion guardada = agrupacionRepository.save(cuarteto);
        assertNotNull(guardada.getId());
        assertEquals(4, guardada.getParticipantes().size());
        assertEquals(3, guardada.contarComponentesEnEscena());
    }
}