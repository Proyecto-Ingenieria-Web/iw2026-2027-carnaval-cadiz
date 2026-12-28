package es.uca.iw.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.spring.security.AuthenticationContext;
import es.uca.iw.domain.*;
import es.uca.iw.service.EdicionService;
import es.uca.iw.service.PuntuacionService;

import java.util.List;

@Route(value = "clasificacion", layout = MainLayout.class)
@PageTitle("Clasificación Oficial | COAC")
@AnonymousAllowed
public class ClasificacionView extends VerticalLayout {

    private final EdicionService edicionService;
    private final PuntuacionService puntuacionService;
    private final boolean esSecretaria;

    private final ComboBox<Edicion> selectorEdicion = new ComboBox<>("Edición");
    private final ComboBox<Categoria> selectorCategoria = new ComboBox<>("Categoría", Categoria.values());
    private final ComboBox<Modalidad> selectorModalidad = new ComboBox<>("Modalidad", Modalidad.values());
    private final ComboBox<Fase> selectorFase = new ComboBox<>("Fase");
    private final Grid<PuntuacionService.FilaClasificacion> grid = new Grid<>(PuntuacionService.FilaClasificacion.class, false);
    private final Paragraph infoEstado = new Paragraph();

    public ClasificacionView(EdicionService edicionService,
                             PuntuacionService puntuacionService,
                             AuthenticationContext authenticationContext) {
        this.edicionService = edicionService;
        this.puntuacionService = puntuacionService;
        this.esSecretaria = authenticationContext.hasRole("SECRETARIA");

        setSizeFull();
        add(new H2("Clasificación Oficial"));
        add(new Paragraph("Solo se muestran las puntuaciones publicadas oficialmente por Secretaría (RN-09)."));

        configurarFiltros();
        if (esSecretaria) {
            configurarBotonesSecretaria();
        }
        add(infoEstado);
        configurarGrid();
        add(grid);

        cargarFases();
        refrescarGrid();
    }

    private void configurarFiltros() {
        List<Edicion> ediciones = edicionService.listarTodas();
        selectorEdicion.setItems(ediciones);
        selectorEdicion.setItemLabelGenerator(Edicion::getNombre);
        if (!ediciones.isEmpty()) {
            selectorEdicion.setValue(ediciones.getFirst());
        }

        selectorCategoria.setItemLabelGenerator(Categoria::getEtiqueta);
        selectorCategoria.setValue(Categoria.ADULTOS);

        selectorModalidad.setItemLabelGenerator(Modalidad::getEtiqueta);
        selectorModalidad.setClearButtonVisible(true);

        selectorFase.setItemLabelGenerator(Fase::getNombre);

        selectorEdicion.addValueChangeListener(e -> { cargarFases(); refrescarGrid(); });
        selectorCategoria.addValueChangeListener(e -> { cargarFases(); refrescarGrid(); });
        selectorModalidad.addValueChangeListener(e -> refrescarGrid());
        selectorFase.addValueChangeListener(e -> refrescarGrid());

        HorizontalLayout barra = new HorizontalLayout(selectorEdicion, selectorCategoria, selectorModalidad, selectorFase);
        barra.setDefaultVerticalComponentAlignment(Alignment.BASELINE);
        add(barra);
    }

    private void configurarBotonesSecretaria() {
        Button publicar = new Button("Publicar puntuaciones de la fase", VaadinIcon.EYE.create(), e -> {
            Fase fase = selectorFase.getValue();
            if (fase == null) return;
            int actualizadas = puntuacionService.cambiarPublicacionFase(fase, true);
            refrescarGrid();
            Notification.show("Se han publicado " + actualizadas + " puntuaciones de " + fase.getNombre())
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        });
        publicar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button ocultar = new Button("Ocultar fase", VaadinIcon.EYE_SLASH.create(), e -> {
            Fase fase = selectorFase.getValue();
            if (fase == null) return;
            int actualizadas = puntuacionService.cambiarPublicacionFase(fase, false);
            refrescarGrid();
            Notification.show("Se han ocultado " + actualizadas + " puntuaciones de " + fase.getNombre())
                    .addThemeVariants(NotificationVariant.LUMO_CONTRAST);
        });

        add(new HorizontalLayout(publicar, ocultar));
    }

    private void cargarFases() {
        if (selectorEdicion.getValue() == null || selectorCategoria.getValue() == null) {
            selectorFase.clear();
            selectorFase.setItems();
            return;
        }
        List<Fase> fases = edicionService.listarFases(selectorEdicion.getValue(), selectorCategoria.getValue());
        selectorFase.setItems(fases);
        if (!fases.isEmpty()) {
            selectorFase.setValue(fases.getFirst());
        }
    }

    private void configurarGrid() {
        grid.addColumn(f -> f.agrupacion().getNombre()).setHeader("Agrupación");
        grid.addColumn(f -> f.agrupacion().getModalidad().getEtiqueta()).setHeader("Modalidad");
        grid.addColumn(f -> f.agrupacion().getLocalidad()).setHeader("Localidad");
        grid.addColumn(PuntuacionService.FilaClasificacion::numJurados).setHeader("Jurados").setWidth("90px").setFlexGrow(0);
        grid.addColumn(f -> String.format("%.2f pts", f.puntuacionMedia())).setHeader("Puntuación media");
    }

    private void refrescarGrid() {
        Fase fase = selectorFase.getValue();
        if (fase == null) {
            grid.setItems();
            infoEstado.setText("Selecciona una fase para consultar la clasificación.");
            return;
        }
        List<PuntuacionService.FilaClasificacion> ranking =
                puntuacionService.obtenerClasificacionPublicada(fase, selectorModalidad.getValue());
        grid.setItems(ranking);

        if (ranking.isEmpty()) {
            infoEstado.setText("No hay puntuaciones publicadas todavía para " + fase.getNombre() + ".");
        } else {
            infoEstado.setText("Mostrando " + ranking.size() + " agrupaciones con puntuación publicada en " + fase.getNombre() + ".");
        }
    }
}