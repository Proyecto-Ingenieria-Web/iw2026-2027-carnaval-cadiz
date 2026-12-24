package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.EdicionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class AgrupacionServiceTest {

    @Autowired
    private AgrupacionService agrupacionService;

    @Autowired
    private EdicionRepository edicionRepository;

    @Test
    void enviarARevisionValidaLimitesModalidad() {
        Edicion edicion = new Edicion(2030, "COAC Test");
        edicion.setEstado(EstadoEdicion.INSCRIPCION_ABIERTA);
        edicion = edicionRepository.save(edicion);

        Agrupacion cuarteto = new Agrupacion("Los de Prueba", "Cádiz",
                Categoria.ADULTOS, Modalidad.CUARTETO, edicion);
        cuarteto = agrupacionService.guardarAgrupacion(cuarteto);

        // Con 2 componentes debe fallar (Cuarteto exige mínimo 3 en escena)
        agrupacionService.agregarParticipante(cuarteto.getId(),
                new Participante("Ana", "Pérez", RolParticipante.COMPONENTE));
        agrupacionService.agregarParticipante(cuarteto.getId(),
                new Participante("Luis", "García", RolParticipante.COMPONENTE));

        Long id = cuarteto.getId();
        assertThrows(IllegalStateException.class, () -> agrupacionService.enviarARevision(id));

        // Un autor no cuenta en escena, debe seguir fallando
        agrupacionService.agregarParticipante(cuarteto.getId(),
                new Participante("Marta", "López", RolParticipante.AUTOR_LETRA));
        assertThrows(IllegalStateException.class, () -> agrupacionService.enviarARevision(id));

        // Con el 3.er componente en escena sí debe pasar a PENDIENTE_REVISION
        agrupacionService.agregarParticipante(cuarteto.getId(),
                new Participante("Carlos", "Ruiz", RolParticipante.COMPONENTE));
        Agrupacion enviada = agrupacionService.enviarARevision(id);

        assertEquals(EstadoInscripcion.PENDIENTE_REVISION, enviada.getEstado());
    }
}