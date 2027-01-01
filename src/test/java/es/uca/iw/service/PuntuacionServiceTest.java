package es.uca.iw.service;

import es.uca.iw.domain.Agrupacion;
import es.uca.iw.domain.Fase;
import es.uca.iw.domain.Modalidad;
import es.uca.iw.domain.Puntuacion;
import es.uca.iw.repository.FaseRepository;
import es.uca.iw.repository.PuntuacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PuntuacionServiceTest {

    @Mock
    private PuntuacionRepository puntuacionRepository;

    @Mock
    private FaseRepository faseRepository;

    @Mock
    private FaseService faseService;

    private PuntuacionService puntuacionService;

    @BeforeEach
    void crearServicio() {
        Clock reloj = Clock.fixed(Instant.parse("2027-01-20T20:00:00Z"), ZoneOffset.UTC);
        puntuacionService = new PuntuacionService(puntuacionRepository, faseRepository, faseService, reloj);
    }

    @ParameterizedTest(name = "Nota límite {0} debe ser válida")
    @CsvSource({"0.0", "50.0", "100.0"})
    void aceptaValoresDentroDeRango(double nota) {
        Agrupacion ag = mock(Agrupacion.class);
        Fase fase = mock(Fase.class);
        when(fase.getId()).thenReturn(1L);
        when(faseRepository.findById(1L)).thenReturn(Optional.of(fase));
        when(faseService.listarParticipantes(fase)).thenReturn(List.of(ag));
        when(puntuacionRepository.findByAgrupacionAndFaseAndJuradoUsername(ag, fase, "jurado1"))
                .thenReturn(Optional.empty());
        when(puntuacionRepository.save(any(Puntuacion.class))).thenAnswer(i -> i.getArgument(0));

        Puntuacion guardada = puntuacionService.guardarPuntuacion(
                ag, fase, "jurado1", nota, nota, nota, nota, nota, "ok"
        );

        assertThat(guardada.getPresentacion()).isEqualTo(nota);
        verify(puntuacionRepository).save(any(Puntuacion.class));
    }

    @ParameterizedTest(name = "Nota fuera de rango {0} debe fallar")
    @CsvSource({"-0.1", "100.1"})
    void rechazaValoresFueraDeRango(double notaInvalida) {
        Agrupacion ag = mock(Agrupacion.class);
        Fase fase = mock(Fase.class);

        assertThatThrownBy(() -> puntuacionService.guardarPuntuacion(
                ag, fase, "jurado1", notaInvalida, 50, 50, 50, 50, "mal"
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("debe estar entre 0 y 100");
    }

    @Test
    void calculaClasificacionMediaOrdenadaDescendentemente() {
        Fase fase = mock(Fase.class);
        Agrupacion ag1 = mock(Agrupacion.class);
        Agrupacion ag2 = mock(Agrupacion.class);
        when(ag1.getModalidad()).thenReturn(Modalidad.COMPARSA);
        when(ag2.getModalidad()).thenReturn(Modalidad.COMPARSA);

        Puntuacion p1 = new Puntuacion(ag1, fase, "j1");
        p1.setPresentacion(10); p1.setPasodobles(10); p1.setCuples(10); p1.setPopurri(10); p1.setTipo(10); // 50
        p1.setPublicada(true);

        Puntuacion p2 = new Puntuacion(ag2, fase, "j1");
        p2.setPresentacion(20); p2.setPasodobles(20); p2.setCuples(20); p2.setPopurri(20); p2.setTipo(20); // 100
        p2.setPublicada(true);

        when(puntuacionRepository.findByFaseAndPublicadaTrue(fase)).thenReturn(List.of(p1, p2));

        List<PuntuacionService.FilaClasificacion> ranking =
                puntuacionService.obtenerClasificacionPublicada(fase, Modalidad.COMPARSA);

        assertThat(ranking).hasSize(2);
        assertThat(ranking.get(0).agrupacion()).isEqualTo(ag2);
        assertThat(ranking.get(0).puntuacionMedia()).isEqualTo(100.0);
        assertThat(ranking.get(1).agrupacion()).isEqualTo(ag1);
        assertThat(ranking.get(1).puntuacionMedia()).isEqualTo(50.0);
    }
}