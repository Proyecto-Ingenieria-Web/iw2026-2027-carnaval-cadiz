package es.uca.iw.config;

import es.uca.iw.domain.Agrupacion;
import es.uca.iw.domain.Categoria;
import es.uca.iw.domain.MaterialHistorico;
import es.uca.iw.domain.Modalidad;
import es.uca.iw.domain.TipoMaterial;
import es.uca.iw.service.ArchivoService;
import es.uca.iw.service.FiltroArchivo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Arranca el perfil de producción contra un MySQL real y desechable. El contexto solo se carga si la
 * migración se aplica y el esquema coincide con las entidades. Se omite si no está definida DB_URL.
 */
@SpringBootTest
@ActiveProfiles("prod")
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:mysql:.+")
class EsquemaMySqlIT {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private ArchivoService archivoService;

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registro) {
        registro.add("coac.demo.activo", () -> "true");
        registro.add("coac.clave-inicial", () -> UUID.randomUUID().toString());
    }

    @Test
    void laMigracionCreaElEsquemaYAdmiteLosDatosDeDemostracion() {
        assertThat(jdbc.queryForObject("select count(*) from flyway_schema_history where success = 1", Integer.class))
                .isPositive();
        assertThat(archivoService.buscar(new FiltroArchivo(null, "andrés vega", null, null, null, null),
                PageRequest.of(0, 2))).extracting(Agrupacion::getNombre)
                .containsExactly("La Marea Alta", "Los del Levante");
    }

    @Test
    @Transactional
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
    void guardaUnaLetraDeLongitudMaxima() {
        Long edicion = archivoService.listarEdiciones().getFirst().getId();
        Long agrupacion = archivoService.catalogar(edicion, "Ñandú del Falla", "Cádiz",
                Categoria.ADULTOS, Modalidad.CORO).getId();
        String letra = "ñ".repeat(MaterialHistorico.MAX_TEXTO);

        archivoService.agregarMaterial(agrupacion, TipoMaterial.LETRA, "Popurrí", letra, null);

        assertThat(jdbc.queryForObject("select texto from materiales_historicos where agrupacion_id = ?",
                String.class, agrupacion)).isEqualTo(letra);
    }
}
