package es.uca.iw.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import es.uca.iw.domain.Agrupacion;
import es.uca.iw.domain.Edicion;
import es.uca.iw.service.AgrupacionService;
import es.uca.iw.service.EdicionService;
import jakarta.annotation.security.RolesAllowed;

import java.util.List;

@Route(value = "revision", layout = MainLayout.class)
@PageTitle("Revisión de Inscripciones | COAC")
@RolesAllowed("SECRETARIA")
public class RevisionInscripcionesView extends VerticalLayout {

    private final AgrupacionService agrupacionService;
    private final EdicionService edicionService;
    private final ComboBox<Edicion> selectorEdicion = new ComboBox<>("Edición");
    private final Grid<Agrupacion> grid = new Grid<>(Agrupacion.class, false);

    public RevisionInscripcionesView(AgrupacionService agrupacionService, EdicionService edicionService) {
        this.agrupacionService = agrupacionService;
        this.edicionService = edicionService;
        setSizeFull();

        add(new H2("Revisión de Inscripciones (Secretaría)"));
        configurarSelectorEdicion();
        add(selectorEdicion);
        configurarGrid();
        add(grid);
    }

    private void configurarSelectorEdicion() {
        List<Edicion> ediciones = edicionService.listarTodas();
        selectorEdicion.setItems(ediciones);
        selectorEdicion.setItemLabelGenerator(e -> e.getNombre() + " (" + e.getEstado().getEtiqueta() + ")");
        selectorEdicion.addValueChangeListener(e -> refrescarGrid());
        if (!ediciones.isEmpty()) {
            selectorEdicion.setValue(ediciones.getFirst());
        }
    }

    private void configurarGrid() {
        grid.addColumn(Agrupacion::getNombre).setHeader("Agrupación");
        grid.addColumn(Agrupacion::getLocalidad).setHeader("Localidad");
        grid.addColumn(a -> a.getCategoria().getEtiqueta()).setHeader("Categoría");
        grid.addColumn(a -> a.getModalidad().getEtiqueta()).setHeader("Modalidad");
        grid.addColumn(a -> a.getPena() != null ? a.getPena().getNombre() : "—").setHeader("Peña");
        grid.addColumn(a -> {
            long enEscena = agrupacionService.contarComponentesEnEscena(a);
            return enEscena + " (" + a.getModalidad().getMinComponentes() + "-" + a.getModalidad().getMaxComponentes() + ")";
        }).setHeader("En escena");

        grid.addComponentColumn(ag -> {
            Button admitir = new Button("Admitir", VaadinIcon.CHECK.create(), e -> {
                try {
                    agrupacionService.admitirAgrupacion(ag.getId());
                    refrescarGrid();
                    Notification.show("Agrupación admitida en el concurso")
                            .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                } catch (IllegalStateException ex) {
                    Notification.show(ex.getMessage())
                            .addThemeVariants(NotificationVariant.LUMO_ERROR);
                }
            });
            admitir.addThemeVariants(ButtonVariant.LUMO_SUCCESS, ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);

            Button rechazar = new Button("Devolver a borrador", VaadinIcon.ARROW_BACKWARD.create(), e -> {
                try {
                    agrupacionService.rechazarAgrupacion(ag.getId());
                    refrescarGrid();
                    Notification.show("Agrupación devuelta a borrador")
                            .addThemeVariants(NotificationVariant.LUMO_CONTRAST);
                } catch (IllegalStateException ex) {
                    Notification.show(ex.getMessage())
                            .addThemeVariants(NotificationVariant.LUMO_ERROR);
                }
            });
            rechazar.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);

            return new HorizontalLayout(admitir, rechazar);
        }).setHeader("Decisión");
    }

    private void refrescarGrid() {
        if (selectorEdicion.getValue() != null) {
            grid.setItems(agrupacionService.listarPendientesDeRevision(selectorEdicion.getValue()));
        } else {
            grid.setItems();
        }
    }
}