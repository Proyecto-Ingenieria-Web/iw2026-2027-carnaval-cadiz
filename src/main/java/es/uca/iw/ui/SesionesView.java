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
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import es.uca.iw.domain.Agrupacion;
import es.uca.iw.domain.Edicion;
import es.uca.iw.domain.Sesion;
import es.uca.iw.service.AgrupacionService;
import es.uca.iw.service.EdicionService;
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
    private final AgrupacionService agrupacionService;

    private final ComboBox<Edicion> selectorEdicion = new ComboBox<>("Edición");
    private final Grid<Sesion> grid = new Grid<>(Sesion.class, false);

    public SesionesView(SesionService sesionService,
                        EdicionService edicionService,
                        AgrupacionService agrupacionService) {
        this.sesionService = sesionService;
        this.edicionService = edicionService;
        this.agrupacionService = agrupacionService;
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
        selectorEdicion.addValueChangeListener(e -> refrescarGrid());
        if (!ediciones.isEmpty()) {
            selectorEdicion.setValue(ediciones.getFirst());
        }

        Button btnNueva = new Button("Nueva sesión", VaadinIcon.PLUS.create(), e -> abrirDialogoNuevaSesion());
        btnNueva.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout barra = new HorizontalLayout(selectorEdicion, btnNueva);
        barra.setDefaultVerticalComponentAlignment(Alignment.BASELINE);
        add(barra);
    }

    private void configurarGrid() {
        grid.addColumn(Sesion::getNombre).setHeader("Sesión");
        grid.addColumn(s -> s.getFecha().toString()).setHeader("Fecha");
        grid.addColumn(s -> s.getHora().toString()).setHeader("Hora");
        grid.addColumn(s -> s.getFase() != null ? s.getFase().getNombre() : "Sin fase").setHeader("Fase");
        grid.addColumn(s -> s.getAgrupaciones().size() + " agrupaciones").setHeader("Actuaciones");

        grid.addComponentColumn(sesion -> {
            Button gestionar = new Button("Asignar agrupaciones", VaadinIcon.GROUP.create(),
                    e -> abrirDialogoAgrupaciones(sesion));
            gestionar.addThemeVariants(ButtonVariant.LUMO_SMALL);

            Button eliminar = new Button(VaadinIcon.TRASH.create(), e -> {
                sesionService.eliminarSesion(sesion.getId());
                refrescarGrid();
                Notification.show("Sesión eliminada").addThemeVariants(NotificationVariant.LUMO_CONTRAST);
            });
            eliminar.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);

            return new HorizontalLayout(gestionar, eliminar);
        }).setHeader("Acciones");
    }

    private void abrirDialogoNuevaSesion() {
        if (selectorEdicion.getValue() == null) {
            Notification.show("Selecciona primero una edición").addThemeVariants(NotificationVariant.LUMO_ERROR);
            return;
        }
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Nueva sesión");

        TextField nombre = new TextField("Nombre (ej. Preliminares - Sesión 1)");
        nombre.setWidthFull();
        DatePicker fecha = new DatePicker("Fecha", LocalDate.now());
        TimePicker hora = new TimePicker("Hora", LocalTime.of(20, 0));

        Button guardar = new Button("Guardar", e -> {
            try {
                sesionService.crearSesion(nombre.getValue(), fecha.getValue(), hora.getValue(),
                        selectorEdicion.getValue(), null);
                refrescarGrid();
                dialog.close();
                Notification.show("Sesión creada correctamente").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (IllegalArgumentException ex) {
                Notification.show(ex.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.add(new VerticalLayout(nombre, fecha, hora));
        dialog.getFooter().add(new Button("Cancelar", e -> dialog.close()), guardar);
        dialog.open();
    }

    private void abrirDialogoAgrupaciones(Sesion sesion) {
        Dialog dialog = new Dialog();
        dialog.setWidth("700px");
        dialog.setHeaderTitle("Actuaciones · " + sesion.getNombre());

        Grid<Agrupacion> gridAg = new Grid<>(Agrupacion.class, false);
        gridAg.addColumn(a -> a.getOrdenActuacion() != null ? a.getOrdenActuacion() : "—").setHeader("Orden").setWidth("80px");
        gridAg.addColumn(Agrupacion::getNombre).setHeader("Agrupación");
        gridAg.addColumn(a -> a.getModalidad().getEtiqueta()).setHeader("Modalidad");
        gridAg.addComponentColumn(ag -> {
            Button quitar = new Button("Quitar", e -> {
                Sesion actualizada = sesionService.quitarAgrupacion(sesion.getId(), ag.getId());
                sesion.setAgrupaciones(actualizada.getAgrupaciones());
                refrescarGridAgrupaciones(gridAg, sesion);
                refrescarGrid();
            });
            quitar.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
            return quitar;
        }).setHeader("Acción");

        refrescarGridAgrupaciones(gridAg, sesion);

        ComboBox<Agrupacion> selectorAg = new ComboBox<>("Añadir agrupación admitida");
        selectorAg.setItems(agrupacionService.listarAdmitidasPorEdicion(sesion.getEdicion()));
        selectorAg.setItemLabelGenerator(a -> a.getNombre() + " (" + a.getModalidad().getEtiqueta() + ")");
        selectorAg.setWidthFull();

        Button btnAnadir = new Button("Añadir", VaadinIcon.PLUS.create(), e -> {
            if (selectorAg.getValue() == null) return;
            Sesion actualizada = sesionService.asignarAgrupacion(sesion.getId(), selectorAg.getValue().getId());
            sesion.setAgrupaciones(actualizada.getAgrupaciones());
            refrescarGridAgrupaciones(gridAg, sesion);
            refrescarGrid();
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