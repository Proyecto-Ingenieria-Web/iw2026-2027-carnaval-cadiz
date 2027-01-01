package es.uca.iw.ui;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.textfield.TextField;
import es.uca.iw.domain.Agrupacion;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;

import static org.assertj.core.api.Assertions.assertThat;

/** Abre las vistas con cada rol sobre los datos de demostración, sin navegador. */
@SpringBootTest
class VistasIT extends SpringBrowserlessTest {

    @Test
    @WithAnonymousUser
    void elPublicoConsultaPortalCalendarioYClasificacion() {
        navigate(PortalPublicoView.class);
        Grid<?> portal = $view(Grid.class).single();
        assertThat(test(portal).size()).isEqualTo(4);
        pulsar(test(portal).getCellComponent(0, 5));
        Grid<?> componentes = $(Grid.class, $(Dialog.class).single()).single();
        assertThat(test(componentes).size()).isGreaterThan(0);

        navigate(CalendarioView.class);
        Grid<?> calendario = $view(Grid.class).single();
        assertThat(test(calendario).getCellText(0, 3)).isEqualTo("Clasificatorias (Adultos)");

        navigate(ClasificacionView.class);
        assertThat($view(Button.class).withText("Cerrar fase y publicar eliminadas").exists()).isFalse();
    }

    @Test
    @WithAnonymousUser
    void elLoginNoMuestraCredenciales() {
        navigate(LoginView.class);
        assertThat($view(Paragraph.class).exists()).isFalse();
    }

    @Test
    @WithMockUser(username = "rep", roles = "REPRESENTANTE")
    void elRepresentanteSoloVeSusAgrupaciones() {
        navigate(AgrupacionesView.class);
        Grid<?> grid = $view(Grid.class).single();
        assertThat(test(grid).size()).isEqualTo(2);
        Component acciones = test(grid).getCellComponent(0, 7);
        $(Button.class, acciones).withText("Participantes").single().click();
        assertThat($(Dialog.class).exists()).isTrue();
    }

    @Test
    @WithMockUser(username = "jurado", roles = "JURADO")
    void elJuradoVeLasAgrupacionesDeLaFase() {
        navigate(JuradoView.class);
        Grid<?> grid = $view(Grid.class).single();
        assertThat(test(grid).size()).isEqualTo(4);
        assertThat(test(grid).getCellText(0, 3)).isEqualTo("Sin puntuar");
    }

    @Test
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
    void secretariaAbreSusVistasYElCierreDeFase() {
        navigate(EdicionesView.class);
        navigate(RevisionInscripcionesView.class);
        navigate(SorteoView.class);
        navigate(AgrupacionesView.class);
        Grid<?> agrupaciones = $view(Grid.class).single();
        assertThat(test(agrupaciones).size()).isEqualTo(5);

        navigate(SesionesView.class);
        $view(Button.class).withText("Nueva sesión").single().click();
        assertThat($(Dialog.class).exists()).isTrue();
        $(Dialog.class).single().close();
        roundTrip();

        navigate(ClasificacionView.class);
        $view(Button.class).withText("Cerrar fase y publicar eliminadas").single().click();
        Grid<?> provisional = $(Grid.class, $(Dialog.class).single()).single();
        assertThat(test(provisional).size()).isEqualTo(4);

        // Sin elegir clasificadas el cierre se rechaza y el diálogo sigue abierto
        $(Button.class).withText("Cerrar fase definitivamente").single().click();
        assertThat($(Dialog.class).exists()).isTrue();
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRADOR")
    void elAdministradorGestionaLasCuentas() {
        navigate(CambiarClaveView.class);
        navigate(UsuariosView.class);
        Grid<?> grid = $view(Grid.class).single();
        assertThat(test(grid).size()).isEqualTo(4);
        $view(Button.class).withText("Nuevo usuario").single().click();
        $(Button.class).withText("Guardar").single().click();
        assertThat($(Dialog.class).exists()).as("los datos no válidos no cierran el diálogo").isTrue();
    }

    @Test
    @WithAnonymousUser
    void elPublicoBuscaEnElArchivoYAbreUnaFicha() {
        navigate(ArchivoHistoricoView.class);
        Grid<?> grid = $view(Grid.class).single();
        assertThat(test(grid).size()).isEqualTo(5);

        TextField persona = $view(TextField.class).withCaption("Autor o componente").single();
        test(persona).setValue("vega");
        assertThat(test(grid).size()).isEqualTo(3);

        Agrupacion primera = (Agrupacion) test(grid).getRow(0);
        navigate(FichaHistoricaView.class, primera.getId());
        assertThat($view(H2.class).single().getText()).isEqualTo(primera.getNombre());
        assertThat($view(Details.class).exists()).isTrue();
    }

    @Test
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
    void secretariaCatalogaElArchivo() {
        navigate(CatalogacionView.class);
        Grid<?> grid = $view(Grid.class).single();
        assertThat(test(grid).size()).isEqualTo(3);
        for (String accion : new String[]{"Premio", "Personas", "Repertorio"}) {
            $(Button.class, test(grid).getCellComponent(0, 4)).withText(accion).single().click();
            Dialog dialogo = $(Dialog.class).single();
            dialogo.close();
            roundTrip();
        }
    }

    private void pulsar(Component boton) {
        ((Button) boton).click();
    }
}
