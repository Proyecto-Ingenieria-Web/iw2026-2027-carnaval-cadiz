package es.uca.iw.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import es.uca.iw.domain.*;
import es.uca.iw.service.EdicionService;
import es.uca.iw.service.SesionService;

import java.util.Comparator;
import java.util.List;

@Route(value = "calendario", layout = MainLayout.class)
@PageTitle("Calendario de Sesiones | COAC")
@AnonymousAllowed
public class CalendarioView extends VerticalLayout {

    private final SesionService sesionService;
    private final EdicionService edicionService;
    private final ComboBox<Edicion> selectorEdicion = new ComboBox<>("Edición");
    private final Grid<Sesion> grid = new Grid<>(Sesion.class, false);

    public CalendarioView(SesionService sesionService, EdicionService edicionService) {
        this.sesionService = sesionService;
        this.edicionService = edicionService;
        setSizeFull();

        add(new H2("Calendario Oficial de Sesiones"));
        add(new Paragraph("Consulta las fechas, horarios y el orden de actuación de cada sesión del concurso."));

        configurarFiltros();
        configurarGrid();
        add(grid);
        refrescarGrid();
    }

    private void configurarFiltros() {
        List<Edicion> ediciones = edicionService.listarTodas();
        selectorEdicion.setItems(ediciones);
        selectorEdicion.setItemLabelGenerator(Edicion::getNombre);
        selectorEdicion.setPlaceholder("Selecciona edición");
        selectorEdicion.addValueChangeListener(e -> refrescarGrid());
        if (!ediciones.isEmpty()) {
            selectorEdicion.setValue(ediciones.getFirst());
        }
        add(selectorEdicion);
    }

    private void configurarGrid() {
        grid.setAriaLabel("Calendario de sesiones del concurso");
        grid.setEmptyStateText("No hay sesiones programadas para esta edición.");

        grid.addColumn(Sesion::getNombre).setHeader("Sesión").setAutoWidth(true);
        grid.addColumn(s -> s.getFecha().toString()).setHeader("Fecha").setSortable(true).setAutoWidth(true);
        grid.addColumn(s -> s.getHora().toString()).setHeader("Hora").setAutoWidth(true);
        grid.addColumn(s -> s.getFase() != null
                ? s.getFase().getNombre() + " (" + s.getFase().getCategoria().getEtiqueta() + ")" : "General").setHeader("Fase").setAutoWidth(true);
        grid.addColumn(s -> s.getAgrupaciones().size() + " actuaciones").setHeader("Programa").setAutoWidth(true);

        grid.addComponentColumn(sesion -> {
            Button ver = new Button("Ver orden de actuación", VaadinIcon.LIST_OL.create(),
                    e -> abrirProgramaSesion(sesion));
            ver.addThemeVariants(ButtonVariant.LUMO_SMALL);
            ver.setAriaLabel("Ver orden de actuación de " + sesion.getNombre());
            ver.setTooltipText("Consultar las agrupaciones de esta sesión");
            return ver;
        }).setHeader("Detalle").setAutoWidth(true).setFlexGrow(0);
    }

    private void abrirProgramaSesion(Sesion sesion) {
        Dialog dialog = new Dialog();
        dialog.setWidth("750px");
        dialog.setHeaderTitle(sesion.getNombre() + " · " + sesion.getFecha() + " (" + sesion.getHora() + ")");

        ComboBox<Modalidad> filtroModalidad = new ComboBox<>("Filtrar modalidad", Modalidad.values());
        filtroModalidad.setItemLabelGenerator(Modalidad::getEtiqueta);
        filtroModalidad.setPlaceholder("Todas");
        filtroModalidad.setClearButtonVisible(true);

        ComboBox<Categoria> filtroCategoria = new ComboBox<>("Filtrar categoría", Categoria.values());
        filtroCategoria.setItemLabelGenerator(Categoria::getEtiqueta);
        filtroCategoria.setPlaceholder("Todas");
        filtroCategoria.setClearButtonVisible(true);

        Grid<Agrupacion> gridAct = new Grid<>(Agrupacion.class, false);
        gridAct.setAriaLabel("Orden de actuación de la sesión " + sesion.getNombre());
        gridAct.setEmptyStateText("No hay agrupaciones que coincidan con el filtro.");
        gridAct.addColumn(a -> a.getOrdenActuacion() != null ? a.getOrdenActuacion() : "—")
                .setHeader("Orden").setWidth("80px").setFlexGrow(0);
        gridAct.addColumn(Agrupacion::getNombre).setHeader("Agrupación").setAutoWidth(true);
        gridAct.addColumn(Agrupacion::getLocalidad).setHeader("Localidad").setAutoWidth(true);
        gridAct.addColumn(a -> a.getCategoria().getEtiqueta()).setHeader("Categoría").setAutoWidth(true);
        gridAct.addColumn(a -> a.getModalidad().getEtiqueta()).setHeader("Modalidad").setAutoWidth(true);
        gridAct.addColumn(a -> a.getPena() != null ? a.getPena().getNombre() : "—").setHeader("Peña").setAutoWidth(true);

        Runnable actualizar = () -> {
            List<Agrupacion> lista = sesion.getAgrupaciones().stream()
                    .filter(a -> filtroModalidad.getValue() == null || a.getModalidad() == filtroModalidad.getValue())
                    .filter(a -> filtroCategoria.getValue() == null || a.getCategoria() == filtroCategoria.getValue())
                    .sorted(Comparator.comparing(Agrupacion::getOrdenActuacion,
                                    Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(Agrupacion::getNombre))
                    .toList();
            gridAct.setItems(lista);
        };

        filtroModalidad.addValueChangeListener(e -> actualizar.run());
        filtroCategoria.addValueChangeListener(e -> actualizar.run());
        actualizar.run();

        FlexLayout filtros = new FlexLayout(filtroCategoria, filtroModalidad);
        filtros.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        filtros.getStyle().set("gap", "var(--lumo-space-m)");
        filtros.setWidthFull();

        dialog.add(new VerticalLayout(filtros, gridAct));
        dialog.getFooter().add(new Button("Cerrar", e -> dialog.close()));
        dialog.open();
    }

    private void refrescarGrid() {
        if (selectorEdicion.getValue() == null) {
            grid.setItems();
            return;
        }
        grid.setItems(sesionService.listarPorEdicion(selectorEdicion.getValue()));
    }
}