package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.EdicionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@WithMockUser(username = "rep", roles = "REPRESENTANTE")
class AgrupacionServiceTest {

    @Autowired
    private AgrupacionService agrupacionService;

    @Autowired
    private EdicionRepository edicionRepository;

    @Autowired
    private AgrupacionRepository agrupacionRepository;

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

        // Una vez enviada, el representante ya no puede modificarla ni reenviarla
        assertThrows(IllegalStateException.class, () -> agrupacionService.enviarARevision(id));
        assertThrows(IllegalStateException.class, () -> agrupacionService.agregarParticipante(id,
                new Participante("Eva", "Mora", RolParticipante.COMPONENTE)));
    }

    @Test
    void unRepresentanteSoloGestionaSusAgrupaciones() {
        Edicion edicion = edicionAbierta(2035);
        Agrupacion propia = agrupacionService.guardarAgrupacion(nueva("Propia", edicion));
        Agrupacion ajena = agrupacionRepository.save(nueva("Ajena", edicion));

        assertEquals(List.of(propia), agrupacionService.listarGestionables(edicion));
        assertThrows(IllegalArgumentException.class, () -> agrupacionService.listarParticipantes(ajena));
        assertThrows(IllegalArgumentException.class, () -> agrupacionService.enviarARevision(ajena.getId()));
        assertThrows(IllegalArgumentException.class, () -> agrupacionService.actualizarDatos(ajena.getId(),
                ajena.getVersion(), "Robada", "Cádiz", Categoria.ADULTOS, Modalidad.CUARTETO));
        assertThrows(IllegalStateException.class, () -> agrupacionService.asignarPena(propia.getId(), null));
    }

    @Test
    void fueraDePlazoElRepresentanteNoPuedeInscribirNiModificar() {
        Edicion edicion = edicionAbierta(2036);
        Agrupacion ag = agrupacionService.guardarAgrupacion(nueva("En plazo", edicion));
        edicion.setFechaFinInscripcion(LocalDate.of(2020, 1, 1));

        assertThrows(IllegalStateException.class,
                () -> agrupacionService.guardarAgrupacion(nueva("Tardía", edicion)));
        assertThrows(IllegalStateException.class, () -> agrupacionService.actualizarDatos(ag.getId(),
                ag.getVersion(), "Otro nombre", "Cádiz", Categoria.ADULTOS, Modalidad.CUARTETO));
    }

    @Test
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
    void secretariaPuedeCorregirTrasElCierreSinIncumplirLosLimites() {
        Edicion edicion = edicionAbierta(2037);
        Agrupacion ag = nueva("Cerrada", edicion);
        for (int i = 0; i < Modalidad.CUARTETO.getMinComponentes(); i++) {
            ag.addParticipante(new Participante("Nombre" + i, "Apellido", RolParticipante.COMPONENTE));
        }
        ag.setEstado(EstadoInscripcion.ADMITIDA);
        Agrupacion guardada = agrupacionRepository.saveAndFlush(ag);
        edicion.setEstado(EstadoEdicion.FINALIZADA);

        agrupacionService.actualizarDatos(guardada.getId(), guardada.getVersion(), "Nombre corregido", "Cádiz",
                Categoria.ADULTOS, Modalidad.CUARTETO);

        assertEquals("Nombre corregido", guardada.getNombre());
        assertThrows(IllegalStateException.class, () -> agrupacionService.eliminarParticipante(
                guardada.getId(), guardada.getParticipantes().getFirst()));
    }

    @Test
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
    void secretariaAdmiteODevuelveLasInscripcionesEnviadas() {
        Edicion edicion = edicionAbierta(2038);
        Agrupacion incompleta = enviada("Incompleta", edicion, Modalidad.CUARTETO.getMinComponentes() - 1);
        Agrupacion completa = enviada("Completa", edicion, Modalidad.CUARTETO.getMinComponentes());
        assertEquals(List.of(completa, incompleta), agrupacionService.listarPendientesDeRevision(edicion));

        assertThrows(IllegalStateException.class, () -> agrupacionService.admitirAgrupacion(incompleta.getId()));
        agrupacionService.rechazarAgrupacion(incompleta.getId());
        agrupacionService.admitirAgrupacion(completa.getId());

        assertEquals(EstadoInscripcion.BORRADOR, incompleta.getEstado());
        assertEquals(List.of(completa), agrupacionService.listarAdmitidasPorEdicion(edicion));
        assertThrows(IllegalStateException.class, () -> agrupacionService.rechazarAgrupacion(completa.getId()));
    }

    private Agrupacion enviada(String nombre, Edicion edicion, int componentes) {
        Agrupacion ag = nueva(nombre, edicion);
        for (int i = 0; i < componentes; i++) {
            ag.addParticipante(new Participante("Nombre" + i, "Apellido", RolParticipante.COMPONENTE));
        }
        ag.setEstado(EstadoInscripcion.PENDIENTE_REVISION);
        return agrupacionRepository.saveAndFlush(ag);
    }

    private Edicion edicionAbierta(int anio) {
        Edicion edicion = new Edicion(anio, "COAC " + anio);
        edicion.setEstado(EstadoEdicion.INSCRIPCION_ABIERTA);
        return edicionRepository.save(edicion);
    }

    private Agrupacion nueva(String nombre, Edicion edicion) {
        return new Agrupacion(nombre, "Cádiz", Categoria.ADULTOS, Modalidad.CUARTETO, edicion);
    }
}