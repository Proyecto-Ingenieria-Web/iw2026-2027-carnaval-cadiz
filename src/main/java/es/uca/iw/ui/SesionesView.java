package es.uca.iw.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import es.uca.iw.domain.Agrupacion;
import es.uca.iw.domain.Categoria;
import es.uca.iw.domain.Edicion;
import es.uca.iw.domain.Fase;
import es.uca.iw.domain.Sesion;
import es.uca.iw.service.EdicionService;
import es.uca.iw.service.FaseService;
import es.uca.iw.service.SesionService;
import jakarta.annotation.security.RolesAllowed;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

@Route(value = "sesiones", layout = MainLayout.class)
@PageTitle("Planificación de Sesiones | COAC")
@RolesAllowed("SECRETARIA")
public class SesionesView extends VerticalLayout {

    private final SesionService sesionService;
    private final EdicionService edicionService;
    private final FaseService faseService;

    private final ComboBox<Edicion> selectorEdicion = new ComboBox<>("Edición");
    private final Grid<Sesion> grid = new Grid<>(Sesion.class, false);

    public SesionesView(SesionService sesionService,
                        EdicionService edicionService,
                        FaseService faseService) {
        this.sesionService = sesionService;
        this.edicionService = edicionService;
        this.faseService = faseService;
        setSizeFull();

        add(new H2("Planificación de Sesiones (Secretaría)"));
        configurarBarraSuperior();
        configurarGrid();
        add(grid);
        refrescarGrid();
    }

    private void configurarBarraSuperior() {
        List<Edicion> ediciones = edicionService.listarTodas();
        selectorEdicion.setItems(ediciones);
        selectorEdicion.setItemLabelGenerator(Edicion::getNombre);
        selectorEdicion.setPlaceholder("Selecciona edición");
        selectorEdicion.addValueChangeListener(e -> refrescarGrid());
        if (!ediciones.isEmpty()) {
            selectorEdicion.setValue(ediciones.getFirst());
        }

        Button btnNueva = new Button("Nueva sesión", VaadinIcon.PLUS.create(), e -> abrirDialogoNuevaSesion());
        btnNueva.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnNueva.setTooltipText("Crear una nueva sesión para esta edición");

        FlexLayout barra = new FlexLayout(selectorEdicion, btnNueva);
        barra.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        barra.getStyle().set("gap", "var(--lumo-space-m)");
        barra.setAlignItems(Alignment.BASELINE);
        barra.setWidthFull();
        add(barra);
    }

    private void configurarGrid() {
        grid.setAriaLabel("Listado de sesiones planificadas");
        grid.setEmptyStateText("No hay sesiones planificadas para esta edición.");

        grid.addColumn(Sesion::getNombre).setHeader("Sesión").setAutoWidth(true);
        grid.addColumn(s -> s.getFecha().toString()).setHeader("Fecha").setAutoWidth(true);
        grid.addColumn(s -> s.getHora().toString()).setHeader("Hora").setAutoWidth(true);
        grid.addColumn(s -> s.getFase() != null
                ? s.getFase().getNombre() + " (" + s.getFase().getCategoria().getEtiqueta() + ")" : "Sin fase").setHeader("Fase").setAutoWidth(true);
        grid.addColumn(s -> s.getAgrupaciones().size() + " agrupaciones").setHeader("Actuaciones").setAutoWidth(true);

        grid.addComponentColumn(sesion -> {
            Button gestionar = new Button("Asignar agrupaciones", VaadinIcon.GROUP.create(),
                    e -> abrirDialogoAgrupaciones(sesion));
            gestionar.addThemeVariants(ButtonVariant.LUMO_SMALL);
            gestionar.setAriaLabel("Asignar agrupaciones a " + sesion.getNombre());
            gestionar.setTooltipText("Gestionar las actuaciones de esta sesión");

            Button eliminar = new Button(VaadinIcon.TRASH.create(), e -> {
                sesionService.eliminarSesion(sesion.getId());
                refrescarGrid();
                Notification.show("Sesión eliminada").addThemeVariants(NotificationVariant.LUMO_CONTRAST);
            });
            eliminar.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
            eliminar.setTooltipText("Eliminar sesión");
            eliminar.setAriaLabel("Eliminar sesión " + sesion.getNombre());

            HorizontalLayout acciones = new HorizontalLayout(gestionar, eliminar);
            acciones.getStyle().set("flex-wrap", "wrap");
            return acciones;
        }).setHeader("Acciones").setAutoWidth(true).setFlexGrow(0);
    }

    private void abrirDialogoNuevaSesion() {
        if (selectorEdicion.getValue() == null) {
            Notification.show("Selecciona primero una edición").addThemeVariants(NotificationVariant.LUMO_ERROR);
            return;
        }
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Nueva sesión");

        TextField nombre = new TextField("Nombre (ej. Clasificatorias - Sesión 1)");
        nombre.setRequiredIndicatorVisible(true);
        nombre.setErrorMessage("El nombre es obligatorio");
        nombre.setWidthFull();

        Edicion edicion = selectorEdicion.getValue();
        ComboBox<Fase> fase = new ComboBox<>("Fase");
        fase.setItemLabelGenerator(Fase::getNombre);
        fase.setRequiredIndicatorVisible(true);

        ComboBox<Categoria> categoria = new ComboBox<>("Categoría", Categoria.values());
        categoria.setItemLabelGenerator(Categoria::getEtiqueta);
        categoria.setRequiredIndicatorVisible(true);
        categoria.addValueChangeListener(e -> {
            fase.clear();
            fase.setItems(e.getValue() == null ? List.of() : edicionService.listarFases(edicion, e.getValue()));
        });
        categoria.setValue(Categoria.ADULTOS);

        DatePicker fecha = new DatePicker("Fecha", LocalDate.now());
        fecha.setRequiredIndicatorVisible(true);
        fecha.setPlaceholder("dd/mm/aaaa");

        TimePicker hora = new TimePicker("Hora", LocalTime.of(20, 0));
        hora.setRequiredIndicatorVisible(true);

        Button guardar = new Button("Guardar", e -> {
            try {
                sesionService.crearSesion(nombre.getValue(), fecha.getValue(), hora.getValue(),
                        edicion, fase.getValue());
                refrescarGrid();
                dialog.close();
                Notification.show("Sesión creada correctamente").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (IllegalArgumentException ex) {
                Notification.show(ex.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.add(new VerticalLayout(nombre, categoria, fase, fecha, hora));
        dialog.getFooter().add(new Button("Cancelar", e -> dialog.close()), guardar);
        dialog.open();
    }

    private void abrirDialogoAgrupaciones(Sesion sesion) {
        Dialog dialog = new Dialog();
        dialog.setWidth("700px");
        dialog.setHeaderTitle("Actuaciones · " + sesion.getNombre());

        Grid<Agrupacion> gridAg = new Grid<>(Agrupacion.class, false);
        gridAg.setAriaLabel("Agrupaciones asignadas a " + sesion.getNombre());
        gridAg.setEmptyStateText("Aún no hay agrupaciones asignadas a esta sesión.");
        gridAg.addColumn(a -> a.getOrdenActuacion() != null ? a.getOrdenActuacion() : "—").setHeader("Orden").setWidth("80px").setFlexGrow(0);
        gridAg.addColumn(Agrupacion::getNombre).setHeader("Agrupación").setAutoWidth(true);
        gridAg.addColumn(a -> a.getModalidad().getEtiqueta()).setHeader("Modalidad").setAutoWidth(true);
        gridAg.addComponentColumn(ag -> {
            Button quitar = new Button("Quitar", e -> {
                Sesion actualizada = sesionService.quitarAgrupacion(sesion.getId(), ag.getId());
                sesion.setAgrupaciones(actualizada.getAgrupaciones());
                refrescarGridAgrupaciones(gridAg, sesion);
                refrescarGrid();
            });
            quitar.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
            quitar.setAriaLabel("Quitar " + ag.getNombre() + " de la sesión");
            quitar.setTooltipText("Eliminar agrupación de esta sesión");
            return quitar;
        }).setHeader("Acción").setAutoWidth(true).setFlexGrow(0);

        refrescarGridAgrupaciones(gridAg, sesion);

        ComboBox<Agrupacion> selectorAg = new ComboBox<>("Añadir agrupación participante en la fase");
        selectorAg.setItems(sesion.getFase() != null
                ? faseService.listarParticipantes(sesion.getFase()) : List.of());
        selectorAg.setItemLabelGenerator(a -> a.getNombre() + " (" + a.getModalidad().getEtiqueta() + ")");
        selectorAg.setPlaceholder("Selecciona agrupación");
        selectorAg.setWidthFull();

        Button btnAnadir = new Button("Añadir", VaadinIcon.PLUS.create(), e -> {
            if (selectorAg.getValue() == null) return;
            try {
                Sesion actualizada = sesionService.asignarAgrupacion(sesion.getId(), selectorAg.getValue().getId());
                sesion.setAgrupaciones(actualizada.getAgrupaciones());
                refrescarGridAgrupaciones(gridAg, sesion);
                refrescarGrid();
            } catch (IllegalStateException ex) {
                Notification.show(ex.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        btnAnadir.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout addBar = new HorizontalLayout(selectorAg, btnAnadir);
        addBar.setWidthFull();
        addBar.setDefaultVerticalComponentAlignment(Alignment.BASELINE);

        dialog.add(new VerticalLayout(addBar, gridAg));
        dialog.getFooter().add(new Button("Cerrar", e -> dialog.close()));
        dialog.open();
    }

    private void refrescarGridAgrupaciones(Grid<Agrupacion> gridAg, Sesion sesion) {
        List<Agrupacion> ordenadas = sesion.getAgrupaciones().stream()
                .sorted(Comparator.comparing(Agrupacion::getOrdenActuacion,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Agrupacion::getNombre))
                .toList();
        gridAg.setItems(ordenadas);
    }

    private void refrescarGrid() {
        if (selectorEdicion.getValue() == null) {
            grid.setItems();
            return;
        }
        grid.setItems(sesionService.listarPorEdicion(selectorEdicion.getValue()));
    }
}