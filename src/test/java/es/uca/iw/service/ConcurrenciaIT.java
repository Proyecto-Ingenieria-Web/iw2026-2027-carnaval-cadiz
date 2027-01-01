package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.EdicionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Dos personas modifican la misma agrupación. Sin {@code @Transactional}, porque cada modificación
 * necesita confirmar su propia transacción; los datos se borran al terminar.
 */
@SpringBootTest
@WithMockUser(username = "secretaria", roles = "SECRETARIA")
class ConcurrenciaIT {

    @Autowired
    private AgrupacionService agrupacionService;
    @Autowired
    private AgrupacionRepository agrupacionRepository;
    @Autowired
    private EdicionRepository edicionRepository;
    @Autowired
    private PlatformTransactionManager gestorTransacciones;

    private Edicion edicion;
    private Agrupacion agrupacion;

    @BeforeEach
    void preparar() {
        edicion = new Edicion(2050, "COAC Concurrencia");
        edicion.setEstado(EstadoEdicion.INSCRIPCION_ABIERTA);
        edicion = edicionRepository.save(edicion);
        agrupacion = agrupacionRepository.save(
                new Agrupacion("Original", "Cádiz", Categoria.ADULTOS, Modalidad.CORO, edicion));
    }

    @AfterEach
    void limpiar() {
        agrupacionRepository.deleteById(agrupacion.getId());
        edicionRepository.deleteById(edicion.getId());
    }

    @Test
    void quienGuardaConDatosAntiguosNoPisaElCambioAnterior() {
        Long versionQueVenAmbos = agrupacion.getVersion();
        renombrar(versionQueVenAmbos, "Primer cambio");

        assertThatThrownBy(() -> renombrar(versionQueVenAmbos, "Segundo cambio"))
                .isInstanceOf(OptimisticLockingFailureException.class);
        assertThat(nombreGuardado()).isEqualTo("Primer cambio");
    }

    @Test
    void siDosTransaccionesSeSolapanSoloSeConfirmaLaPrimera() {
        TransactionTemplate lenta = new TransactionTemplate(gestorTransacciones);
        TransactionTemplate rapida = new TransactionTemplate(gestorTransacciones);
        rapida.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        assertThatThrownBy(() -> lenta.executeWithoutResult(a -> {
            Agrupacion leidaAntes = agrupacionRepository.findById(agrupacion.getId()).orElseThrow();
            rapida.executeWithoutResult(b ->
                    agrupacionRepository.findById(agrupacion.getId()).orElseThrow().setNombre("Rápida"));
            leidaAntes.setNombre("Lenta");
        })).isInstanceOf(OptimisticLockingFailureException.class);
        assertThat(nombreGuardado()).isEqualTo("Rápida");
    }

    private void renombrar(Long version, String nombre) {
        agrupacionService.actualizarDatos(agrupacion.getId(), version, nombre, "Cádiz",
                Categoria.ADULTOS, Modalidad.CORO);
    }

    private String nombreGuardado() {
        return agrupacionRepository.findById(agrupacion.getId()).orElseThrow().getNombre();
    }
}
