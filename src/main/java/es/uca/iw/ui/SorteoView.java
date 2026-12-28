package es.uca.iw.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import es.uca.iw.domain.*;
import es.uca.iw.service.EdicionService;
import es.uca.iw.service.SorteoService;
import jakarta.annotation.security.RolesAllowed;

import java.util.List;

@Route(value = "sorteo", layout = MainLayout.class)
@PageTitle("Sorteo del Orden de Actuación | COAC")
@RolesAllowed("SECRETARIA")
public class SorteoView extends VerticalLayout {

    private final SorteoService sorteoService;
    private final EdicionService edicionService;
    private final ComboBox<Edicion> selectorEdicion = new ComboBox<>("Edición");
    private final ComboBox<Categoria> selectorCategoria = new ComboBox<>("Categoría", Categoria.values());
    private final ComboBox<Modalidad> selectorModalidad = new ComboBox<>("Modalidad", Modalidad.values());
    private final Grid<Agrupacion> grid = new Grid<>(Agrupacion.class, false);

    public SorteoView(SorteoService sorteoService, EdicionService edicionService) {
        this.sorteoService = sorteoService;
        this.edicionService = edicionService;
        setSizeFull();

        add(new H2("Sorteo del Orden de Actuación (Secretaría)"));
        configurarControles();
        configurarGrid();
        add(grid);
        refrescarGrid();
    }

    private void configurarControles() {
        List<Edicion> ediciones = edicionService.listarTodas();
        selectorEdicion.setItems(ediciones);
        selectorEdicion.setItemLabelGenerator(Edicion::getNombre);
        selectorEdicion.setPlaceholder("Selecciona edición");
        if (!ediciones.isEmpty()) {
            selectorEdicion.setValue(ediciones.getFirst());
        }

        selectorCategoria.setItemLabelGenerator(Categoria::getEtiqueta);
        selectorCategoria.setValue(Categoria.ADULTOS);

        selectorModalidad.setItemLabelGenerator(Modalidad::getEtiqueta);
        selectorModalidad.setValue(Modalidad.CHIRIGOTA);

        selectorEdicion.addValueChangeListener(e -> refrescarGrid());
        selectorCategoria.addValueChangeListener(e -> refrescarGrid());
        selectorModalidad.addValueChangeListener(e -> refrescarGrid());

        Button btnSortear = new Button("Ejecutar sorteo aleatorio", VaadinIcon.RANDOM.create(), e -> {
            if (selectorEdicion.getValue() == null) {
                return;
            }
            try {
                sorteoService.ejecutarSorteo(selectorEdicion.getValue(),
                        selectorCategoria.getValue(), selectorModalidad.getValue());
                refrescarGrid();
                Notification.show("Sorteo ejecutado correctamente")
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (IllegalStateException ex) {
                Notification.show(ex.getMessage())
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        btnSortear.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnSortear.setTooltipText("Asigna aleatoriamente el orden de actuación al grupo seleccionado");

        FlexLayout barra = new FlexLayout(selectorEdicion, selectorCategoria, selectorModalidad, btnSortear);
        barra.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        barra.getStyle().set("gap", "var(--lumo-space-m)");
        barra.setAlignItems(Alignment.BASELINE);
        barra.setWidthFull();
        add(barra);
    }

    private void configurarGrid() {
        grid.setAriaLabel("Orden de actuación tras el sorteo");
        grid.setEmptyStateText("No hay agrupaciones admitidas para este grupo.");

        grid.addColumn(a -> a.getOrdenActuacion() != null ? a.getOrdenActuacion() : "Sin sortear")
                .setHeader("Orden").setWidth("120px").setFlexGrow(0);
        grid.addColumn(Agrupacion::getNombre).setHeader("Agrupación").setAutoWidth(true);
        grid.addColumn(Agrupacion::getLocalidad).setHeader("Localidad").setAutoWidth(true);
        grid.addColumn(a -> a.getPena() != null ? a.getPena().getNombre() : "—").setHeader("Peña").setAutoWidth(true);

        grid.addComponentColumn(ag -> {
            Button subir = new Button(VaadinIcon.ARROW_UP.create(), e -> {
                sorteoService.moverPosicion(selectorEdicion.getValue(),
                        selectorCategoria.getValue(), selectorModalidad.getValue(), ag.getId(), -1);
                refrescarGrid();
            });
            subir.addThemeVariants(ButtonVariant.LUMO_SMALL);
            subir.setTooltipText("Subir una posición");
            subir.setAriaLabel("Subir posición de " + ag.getNombre());

            Button bajar = new Button(VaadinIcon.ARROW_DOWN.create(), e -> {
                sorteoService.moverPosicion(selectorEdicion.getValue(),
                        selectorCategoria.getValue(), selectorModalidad.getValue(), ag.getId(), +1);
                refrescarGrid();
            });
            bajar.addThemeVariants(ButtonVariant.LUMO_SMALL);
            bajar.setTooltipText("Bajar una posición");
            bajar.setAriaLabel("Bajar posición de " + ag.getNombre());

            return new HorizontalLayout(subir, bajar);
        }).setHeader("Ajuste manual").setAutoWidth(true).setFlexGrow(0);
    }

    private void refrescarGrid() {
        if (selectorEdicion.getValue() == null) {
            grid.setItems();
            return;
        }
        grid.setItems(sorteoService.listarAdmitidasPorGrupo(
                selectorEdicion.getValue(), selectorCategoria.getValue(), selectorModalidad.getValue()));
    }
}