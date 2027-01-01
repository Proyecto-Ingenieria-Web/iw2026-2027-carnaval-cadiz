package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.EdicionRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * El número de consultas no crece con el de filas. Los tiempos se escriben en el log como medida
 * orientativa, pero no se comprueban: dependen de la máquina.
 */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Transactional
@WithMockUser(username = "secretaria", roles = "SECRETARIA")
class RendimientoConsultasIT {

    private static final Logger LOG = LoggerFactory.getLogger(RendimientoConsultasIT.class);
    private static final int REPETICIONES = 50;

    @Autowired
    private AgrupacionService agrupacionService;
    @Autowired
    private ArchivoService archivoService;
    @Autowired
    private AgrupacionRepository agrupacionRepository;
    @Autowired
    private EdicionRepository edicionRepository;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void laTablaDeInscripcionesUsaDosConsultasConCualquierNumeroDeFilas() {
        Edicion edicion = crearEdicion(2051, EstadoEdicion.INSCRIPCION_ABIERTA, 60);

        long consultas = contarConsultas(() -> {
            List<Agrupacion> filas = agrupacionService.listarGestionables(edicion);
            Map<Long, Long> enEscena = agrupacionService.contarComponentesEnEscena(filas);
            assertThat(filas).hasSize(60)
                    .allSatisfy(a -> assertThat(enEscena.get(a.getId())).as("no cuenta al autor").isEqualTo(2));
        });

        assertThat(consultas).isEqualTo(2);
    }

    @Test
    void elArchivoLeeUnaPaginaConUnaSolaConsulta() {
        Edicion edicion = crearEdicion(1951, EstadoEdicion.FINALIZADA, 2000);
        FiltroArchivo filtro = new FiltroArchivo("grupo 1", "autor", edicion, null, null, null);

        long consultas = contarConsultas(() -> assertThat(archivoService.buscar(filtro, PageRequest.of(0, 50)))
                .hasSize(50).allSatisfy(a -> assertThat(a.getEdicion().getNombre()).isNotBlank()));

        // Una página completa necesita además el total de resultados
        assertThat(consultas).isLessThanOrEqualTo(2);
        medir("busqueda_archivo", () -> archivoService.buscar(filtro, PageRequest.of(0, 50)));
    }

    private Edicion crearEdicion(int anio, EstadoEdicion estado, int agrupaciones) {
        Edicion nueva = new Edicion(anio, "COAC " + anio);
        nueva.setEstado(estado);
        Edicion edicion = edicionRepository.save(nueva);
        List<Agrupacion> lista = new ArrayList<>();
        for (int i = 0; i < agrupaciones; i++) {
            Agrupacion a = new Agrupacion("Grupo " + i, "Cádiz", Categoria.ADULTOS, Modalidad.CORO, edicion);
            a.setEstado(EstadoInscripcion.ADMITIDA);
            a.addParticipante(new Participante("Autor", "Letra " + i, RolParticipante.AUTOR_LETRA));
            a.addParticipante(new Participante("Ana", "Pérez " + i, RolParticipante.COMPONENTE));
            a.addParticipante(new Participante("Luis", "Gil " + i, RolParticipante.DIRECTOR));
            lista.add(a);
        }
        agrupacionRepository.saveAll(lista);
        entityManager.flush();
        entityManager.clear();
        return edicion;
    }

    private long contarConsultas(Runnable accion) {
        Statistics estadisticas = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        estadisticas.clear();
        accion.run();
        return estadisticas.getPrepareStatementCount();
    }

    private void medir(String nombre, Runnable accion) {
        long[] tiempos = new long[REPETICIONES];
        for (int i = 0; i < REPETICIONES; i++) {
            entityManager.clear();
            long inicio = System.nanoTime();
            accion.run();
            tiempos[i] = (System.nanoTime() - inicio) / 1_000;
        }
        Arrays.sort(tiempos);
        LOG.info("event=medida operacion={} repeticiones={} mediana_us={} p95_us={}", nombre, REPETICIONES,
                tiempos[REPETICIONES / 2], tiempos[(int) (REPETICIONES * 0.95)]);
    }
}
