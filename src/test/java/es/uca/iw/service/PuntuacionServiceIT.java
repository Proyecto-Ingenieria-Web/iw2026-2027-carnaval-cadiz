package es.uca.iw.service;

import es.uca.iw.domain.Agrupacion;
import es.uca.iw.domain.Fase;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.FaseRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class PuntuacionServiceIT {

    @Autowired
    private PuntuacionService puntuacionService;
    @Autowired
    private FaseRepository faseRepository;
    @Autowired
    private AgrupacionRepository agrupacionRepository;

    @Test
    void soloMuestraPuntuacionesPublicadasEnLaClasificacion() {
        Fase fase = faseRepository.findAll().getFirst();
        Agrupacion ag = agrupacionRepository.findAll().getFirst();

        // Guardamos una puntuación (por defecto publicada = false)
        puntuacionService.guardarPuntuacion(ag, fase, "jurado_it", 20, 20, 20, 20, 20, "Muy buena");

        // RN-09: antes de publicar no debe aparecer en la clasificación
        List<PuntuacionService.FilaClasificacion> antes =
                puntuacionService.obtenerClasificacionPublicada(fase, ag.getModalidad());
        assertThat(antes).noneMatch(f -> f.agrupacion().equals(ag));

        // Tras publicar sí debe aparecer
        int publicadas = puntuacionService.cambiarPublicacionFase(fase, true);
        assertThat(publicadas).isGreaterThanOrEqualTo(1);

        List<PuntuacionService.FilaClasificacion> despues =
                puntuacionService.obtenerClasificacionPublicada(fase, ag.getModalidad());
        assertThat(despues).anyMatch(f -> f.agrupacion().equals(ag) && f.puntuacionMedia() == 100.0);
    }
}