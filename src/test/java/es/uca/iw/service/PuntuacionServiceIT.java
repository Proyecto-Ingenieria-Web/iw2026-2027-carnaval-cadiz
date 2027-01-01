package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.EdicionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class PuntuacionServiceIT {

    @Autowired
    private PuntuacionService puntuacionService;
    @Autowired
    private FaseService faseService;
    @Autowired
    private EdicionService edicionService;
    @Autowired
    private EdicionRepository edicionRepository;
    @Autowired
    private AgrupacionRepository agrupacionRepository;

    private Edicion edicion;
    private Agrupacion clasificada;
    private Agrupacion eliminada;

    @BeforeEach
    void prepararConcurso() {
        edicion = edicionRepository.save(new Edicion(2040, "COAC Puntuaciones"));
        clasificada = admitida("Clasificada");
        eliminada = admitida("Eliminada");
    }

    @Test
    void alCerrarLaFaseSoloSePublicanLasEliminadas() {
        edicionService.crearFasesEstandar(edicion.getId());
        List<Fase> fases = edicionService.listarFases(edicion, Categoria.ADULTOS);
        Fase primera = fases.get(0);
        Fase segunda = fases.get(1);
        puntuar(clasificada, primera, 20);
        puntuar(eliminada, primera, 10);
        assertThat(publicadas(primera)).isEmpty();

        faseService.cerrar(primera.getId(), Set.of(clasificada.getId()));

        assertThat(publicadas(primera)).containsExactly(eliminada);
        assertThat(faseService.listarParticipantes(segunda)).containsExactly(clasificada);
        assertThatThrownBy(() -> puntuar(clasificada, primera, 5))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("cerrada");
        assertThatThrownBy(() -> puntuar(eliminada, segunda, 5))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("no participa");
    }

    @Test
    void alCerrarLaFinalSePublicanTodasLasPuntuaciones() {
        Fase semifinal = edicionService.agregarFase(edicion.getId(), new Fase("Semifinal", 1, Categoria.ADULTOS, true));
        Fase laFinal = edicionService.agregarFase(edicion.getId(), new Fase("Final", 2, Categoria.ADULTOS, true));
        puntuar(clasificada, semifinal, 20);
        faseService.cerrar(semifinal.getId(), Set.of(clasificada.getId()));
        puntuar(clasificada, laFinal, 20);

        faseService.cerrar(laFinal.getId(), Set.of());

        assertThat(publicadas(semifinal)).containsExactly(clasificada);
        assertThat(publicadas(laFinal)).containsExactly(clasificada);
    }

    @Test
    void enUnaFaseSinCribaPasanTodasYNoSePublicaNada() {
        Fase pase1 = edicionService.agregarFase(edicion.getId(), new Fase("Semifinales - Pase 1", 1, Categoria.ADULTOS, false));
        Fase pase2 = edicionService.agregarFase(edicion.getId(), new Fase("Semifinales - Pase 2", 2, Categoria.ADULTOS, true));
        puntuar(eliminada, pase1, 10);

        faseService.cerrar(pase1.getId(), Set.of());

        assertThat(faseService.listarParticipantes(pase2)).containsExactlyInAnyOrder(clasificada, eliminada);
        assertThat(publicadas(pase1)).isEmpty();
    }

    @Test
    void noSeCierraUnaFaseSinElegirClasificadasNiFueraDeOrden() {
        edicionService.crearFasesEstandar(edicion.getId());
        List<Fase> fases = edicionService.listarFases(edicion, Categoria.ADULTOS);

        assertThatThrownBy(() -> faseService.cerrar(fases.get(0).getId(), Set.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> faseService.cerrar(fases.get(1).getId(), Set.of(clasificada.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    private Agrupacion admitida(String nombre) {
        Agrupacion agrupacion = new Agrupacion(nombre, "Cádiz", Categoria.ADULTOS, Modalidad.COMPARSA, edicion);
        agrupacion.setEstado(EstadoInscripcion.ADMITIDA);
        return agrupacionRepository.save(agrupacion);
    }

    private void puntuar(Agrupacion agrupacion, Fase fase, double nota) {
        puntuacionService.guardarPuntuacion(agrupacion, fase, "jurado_it", nota, nota, nota, nota, nota, "");
    }

    private List<Agrupacion> publicadas(Fase fase) {
        return puntuacionService.obtenerClasificacionPublicada(fase, null).stream()
                .map(PuntuacionService.FilaClasificacion::agrupacion)
                .toList();
    }
}
