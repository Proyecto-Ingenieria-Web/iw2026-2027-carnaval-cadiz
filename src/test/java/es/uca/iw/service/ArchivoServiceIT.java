package es.uca.iw.service;

import es.uca.iw.domain.*;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.EdicionRepository;
import es.uca.iw.repository.PenaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@WithMockUser(username = "secretaria", roles = "SECRETARIA")
class ArchivoServiceIT {

    @Autowired
    private ArchivoService archivoService;
    @Autowired
    private AgrupacionService agrupacionService;
    @Autowired
    private EdicionRepository edicionRepository;
    @Autowired
    private AgrupacionRepository agrupacionRepository;
    @Autowired
    private PenaRepository penaRepository;

    private Edicion antigua;

    @BeforeEach
    void prepararEdicion() {
        antigua = new Edicion(1985, "COAC 1985");
        antigua.setEstado(EstadoEdicion.FINALIZADA);
        antigua = edicionRepository.save(antigua);
    }

    @Test
    void buscaPorCadaCriterio() {
        Agrupacion ag = catalogar("Zeta Prueba");
        ag.setPena(penaRepository.save(new Pena("Peña Omega", "Cádiz")));
        archivoService.asignarPremio(ag.getId(), Premio.ACCESIT);
        agrupacionService.agregarParticipante(ag.getId(),
                new Participante("Berta", "Quirós Lima", RolParticipante.AUTOR_LETRA));

        assertThat(buscar(new FiltroArchivo("zeta", null, null, null, null, null))).containsExactly(ag);
        assertThat(buscar(new FiltroArchivo("omega", null, null, null, null, null))).containsExactly(ag);
        assertThat(buscar(new FiltroArchivo(null, "berta quirós", null, null, null, null))).containsExactly(ag);
        assertThat(buscar(new FiltroArchivo(null, null, antigua, Categoria.ADULTOS, Modalidad.CUARTETO, Premio.ACCESIT)))
                .containsExactly(ag);
        assertThat(buscar(new FiltroArchivo(null, null, antigua, null, Modalidad.CORO, null))).isEmpty();
        assertThat(buscar(new FiltroArchivo("%", null, null, null, null, null))).as("comodín literal").isEmpty();
    }

    @Test
    void paginaLosResultados() {
        for (int i = 1; i <= 5; i++) {
            catalogar("Agrupación " + i);
        }
        FiltroArchivo filtro = new FiltroArchivo(null, null, antigua, null, null, null);

        assertThat(archivoService.contar(filtro)).isEqualTo(5);
        assertThat(archivoService.buscar(filtro, PageRequest.of(1, 2)))
                .extracting(Agrupacion::getNombre).containsExactly("Agrupación 3", "Agrupación 4");
    }

    @Test
    void noMuestraEdicionesSinFinalizarNiInscripcionesNoAdmitidas() {
        Agrupacion borrador = agrupacionRepository.save(
                new Agrupacion("Borrador", "Cádiz", Categoria.ADULTOS, Modalidad.CORO, antigua));
        Agrupacion admitida = catalogar("Admitida");
        antigua.setEstado(EstadoEdicion.EN_CURSO);

        assertThat(archivoService.buscarFicha(borrador.getId())).isEmpty();
        assertThat(archivoService.buscarFicha(admitida.getId())).isEmpty();
        assertThat(buscar(new FiltroArchivo("admitida", null, null, null, null, null))).isEmpty();
        assertThatThrownBy(() -> catalogar("Otra")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void laFichaReunePersonasYRepertorio() {
        Agrupacion ag = catalogar("Con ficha");
        agrupacionService.agregarParticipante(ag.getId(),
                new Participante("Berta", "Quirós Lima", RolParticipante.AUTOR_LETRA));
        archivoService.agregarMaterial(ag.getId(), TipoMaterial.LETRA, "Cuplé", "Texto de prueba", "");
        archivoService.agregarMaterial(ag.getId(), TipoMaterial.VIDEO, "Final", null, "https://example.org/video");

        ArchivoService.FichaHistorica ficha = archivoService.buscarFicha(ag.getId()).orElseThrow();

        assertThat(ficha.personas()).extracting(AgrupacionService.ComponentePublico::apellidos)
                .containsExactly("Quirós Lima");
        assertThat(ficha.materiales()).hasSize(2);
        archivoService.eliminarMaterial(ficha.materiales().getFirst().getId());
        assertThat(archivoService.listarMateriales(ag.getId())).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"javascript:alert(1)", "data:text/html,hola", "ftp://example.org", "no es una url", "https://"})
    void rechazaEnlacesNoSeguros(String enlace) {
        Agrupacion ag = catalogar("Con enlace");

        assertThatThrownBy(() -> archivoService.agregarMaterial(ag.getId(), TipoMaterial.VIDEO, "Vídeo", null, enlace))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("http");
    }

    @Test
    void elMaterialNecesitaTextoOEnlace() {
        Agrupacion ag = catalogar("Sin contenido");

        assertThatThrownBy(() -> archivoService.agregarMaterial(ag.getId(), TipoMaterial.LETRA, "Vacía", " ", null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @WithAnonymousUser
    void soloSecretariaCataloga() {
        assertThatThrownBy(() -> catalogar("Intrusa")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> archivoService.listarCatalogables(antigua)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> archivoService.eliminarMaterial(1L)).isInstanceOf(IllegalStateException.class);
    }

    private Agrupacion catalogar(String nombre) {
        return archivoService.catalogar(antigua.getId(), nombre, "Cádiz", Categoria.ADULTOS, Modalidad.CUARTETO);
    }

    private List<Agrupacion> buscar(FiltroArchivo filtro) {
        return archivoService.buscar(filtro, PageRequest.of(0, 50));
    }
}
