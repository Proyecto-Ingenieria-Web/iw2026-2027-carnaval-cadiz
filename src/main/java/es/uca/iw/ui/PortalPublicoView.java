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
import com.vaadin.flow.router.RouteAlias;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import es.uca.iw.domain.*;
import es.uca.iw.service.AgrupacionService;
import es.uca.iw.service.AgrupacionService.ComponentePublico;
import es.uca.iw.service.EdicionService;

import java.util.List;

@Route(value = "", layout = MainLayout.class)
@RouteAlias(value = "portal", layout = MainLayout.class)
@PageTitle("Portal Público | COAC")
@AnonymousAllowed
public class PortalPublicoView extends VerticalLayout {

    private final AgrupacionService agrupacionService;
    private final EdicionService edicionService;
    private final ComboBox<Edicion> selectorEdicion = new ComboBox<>("Edición");
    private final ComboBox<Modalidad> filtroModalidad = new ComboBox<>("Filtrar por modalidad", Modalidad.values());
    private final Grid<Agrupacion> grid = new Grid<>(Agrupacion.class, false);

    public PortalPublicoView(AgrupacionService agrupacionService, EdicionService edicionService) {
        this.agrupacionService = agrupacionService;
        this.edicionService = edicionService;
        setSizeFull();

        add(new H2("Portal Público · Agrupaciones Admitidas"));
        add(new Paragraph("Consulta oficial de las agrupaciones participantes, sus peñas y componentes."));

        configurarFiltros();
        configurarGrid();
        add(grid);
    }

    private void configurarFiltros() {
        List<Edicion> ediciones = edicionService.listarTodas();
        selectorEdicion.setItems(ediciones);
        selectorEdicion.setItemLabelGenerator(Edicion::getNombre);
        selectorEdicion.setPlaceholder("Selecciona edición");
        selectorEdicion.addValueChangeListener(e -> refrescarGrid());

        filtroModalidad.setItemLabelGenerator(Modalidad::getEtiqueta);
        filtroModalidad.setPlaceholder("Todas");
        filtroModalidad.setClearButtonVisible(true);
        filtroModalidad.addValueChangeListener(e -> refrescarGrid());

        if (!ediciones.isEmpty()) {
            selectorEdicion.setValue(ediciones.getFirst());
        }

        FlexLayout filtros = new FlexLayout(selectorEdicion, filtroModalidad);
        filtros.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        filtros.getStyle().set("gap", "var(--lumo-space-m)");
        filtros.setAlignItems(Alignment.BASELINE);
        filtros.setWidthFull();
        add(filtros);
    }

    private void configurarGrid() {
        grid.setAriaLabel("Listado público de agrupaciones admitidas");
        grid.setEmptyStateText("No hay agrupaciones admitidas para los filtros seleccionados.");

        grid.addColumn(Agrupacion::getNombre).setHeader("Agrupación").setSortable(true).setAutoWidth(true);
        grid.addColumn(Agrupacion::getLocalidad).setHeader("Localidad").setSortable(true).setAutoWidth(true);
        grid.addColumn(a -> a.getCategoria().getEtiqueta()).setHeader("Categoría").setAutoWidth(true);
        grid.addColumn(a -> a.getModalidad().getEtiqueta()).setHeader("Modalidad").setAutoWidth(true);
        grid.addColumn(a -> a.getPena() != null ? a.getPena().getNombre() : "—").setHeader("Peña").setAutoWidth(true);

        grid.addComponentColumn(ag -> {
            Button ver = new Button("Ver componentes", VaadinIcon.EYE.create(),
                    e -> abrirFichaPublica(ag));
            ver.addThemeVariants(ButtonVariant.LUMO_SMALL);
            ver.setAriaLabel("Ver componentes de " + ag.getNombre());
            ver.setTooltipText("Abrir ficha pública de integrantes");
            return ver;
        }).setHeader("Ficha").setAutoWidth(true).setFlexGrow(0);
    }

    private void abrirFichaPublica(Agrupacion agrupacion) {
        Dialog dialog = new Dialog();
        dialog.setWidth("650px");
        dialog.setHeaderTitle(agrupacion.getNombre() + " · " + agrupacion.getModalidad().getEtiqueta());

        Grid<ComponentePublico> gridPart = new Grid<>(ComponentePublico.class, false);
        gridPart.setAriaLabel("Componentes de " + agrupacion.getNombre());
        gridPart.setEmptyStateText("No hay componentes registrados públicamente.");
        gridPart.addColumn(ComponentePublico::nombre).setHeader("Nombre").setAutoWidth(true);
        gridPart.addColumn(ComponentePublico::apellidos).setHeader("Apellidos").setAutoWidth(true);
        gridPart.addColumn(p -> p.rol().getEtiqueta()).setHeader("Rol").setAutoWidth(true);
        // Sin columnas de DNI ni email por privacidad en el portal público

        gridPart.setItems(agrupacionService.listarComponentesPublicos(agrupacion.getId()));

        String infoPena = agrupacion.getPena() != null
                ? "Peña: " + agrupacion.getPena().getNombre() + " (" + agrupacion.getPena().getLocalidad() + ")"
                : "Sin peña asociada";

        dialog.add(new VerticalLayout(
                new Paragraph("Localidad: " + agrupacion.getLocalidad() + " | " + infoPena),
                gridPart
        ));
        dialog.getFooter().add(new Button("Cerrar", e -> dialog.close()));
        dialog.open();
    }

    private void refrescarGrid() {
        Edicion ed = selectorEdicion.getValue();
        if (ed == null) {
            grid.setItems();
            return;
        }
        List<Agrupacion> lista = agrupacionService.listarAdmitidasPorEdicion(ed);
        Modalidad mod = filtroModalidad.getValue();
        if (mod != null) {
            lista = lista.stream().filter(a -> a.getModalidad() == mod).toList();
        }
        grid.setItems(lista);
    }
}