package es.uca.iw.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import es.uca.iw.domain.*;
import es.uca.iw.service.AgrupacionService;
import es.uca.iw.service.EdicionService;
import jakarta.annotation.security.RolesAllowed;

@Route(value = "agrupaciones", layout = MainLayout.class)
@PageTitle("Inscripción de Agrupaciones | COAC")
@RolesAllowed({"REPRESENTANTE", "SECRETARIA"})
public class AgrupacionesView extends VerticalLayout {

    private final AgrupacionService agrupacionService;
    private final EdicionService edicionService;
    private final ComboBox<Edicion> selectorEdicion = new ComboBox<>("Edición");
    private final Grid<Agrupacion> grid = new Grid<>(Agrupacion.class, false);

    public AgrupacionesView(AgrupacionService agrupacionService, EdicionService edicionService) {
        this.agrupacionService = agrupacionService;
        this.edicionService = edicionService;
        setSizeFull();

        add(new H2("Inscripción de Agrupaciones"));
        configurarSelectorEdicion();
        add(selectorEdicion);
        add(crearFormularioInscripcion());
        configurarGrid();
        add(grid);
    }

    private void configurarSelectorEdicion() {
        selectorEdicion.setItems(edicionService.listarTodas());
        selectorEdicion.setItemLabelGenerator(e -> e.getNombre() + " (" + e.getEstado().getEtiqueta() + ")");
        selectorEdicion.addValueChangeListener(e -> refrescarGrid());
    }

    private HorizontalLayout crearFormularioInscripcion() {
        TextField nombre = new TextField("Nombre de la agrupación");
        TextField localidad = new TextField("Localidad");
        ComboBox<Categoria> categoria = new ComboBox<>("Categoría", Categoria.values());
        categoria.setItemLabelGenerator(Categoria::getEtiqueta);
        categoria.setValue(Categoria.ADULTOS);

        ComboBox<Modalidad> modalidad = new ComboBox<>("Modalidad", Modalidad.values());
        modalidad.setItemLabelGenerator(m -> m.getEtiqueta() + " (" + m.getMinComponentes() + "-" + m.getMaxComponentes() + ")");
        modalidad.setValue(Modalidad.CHIRIGOTA);

        ComboBox<Pena> pena = new ComboBox<>("Peña (opcional)");
        pena.setItems(agrupacionService.listarPenas());
        pena.setItemLabelGenerator(Pena::getNombre);
        pena.setClearButtonVisible(true);

        Button inscribir = new Button("Inscribir Agrupación", e -> {
            Edicion ed = selectorEdicion.getValue();
            if (ed == null || nombre.isEmpty() || localidad.isEmpty()) {
                Notification.show("Selecciona edición e indica nombre y localidad")
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
            try {
                Agrupacion ag = new Agrupacion(nombre.getValue(), localidad.getValue(),
                        categoria.getValue(), modalidad.getValue(), ed);
                ag.setPena(pena.getValue());
                agrupacionService.guardarAgrupacion(ag);
                nombre.clear();
                localidad.clear();
                refrescarGrid();
                Notification.show("Agrupación inscrita en borrador").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (IllegalStateException ex) {
                Notification.show(ex.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        inscribir.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout form = new HorizontalLayout(nombre, localidad, categoria, modalidad, pena, inscribir);
        form.setDefaultVerticalComponentAlignment(Alignment.BASELINE);
        return form;
    }

    private void configurarGrid() {
        grid.addColumn(Agrupacion::getNombre).setHeader("Agrupación");
        grid.addColumn(Agrupacion::getLocalidad).setHeader("Localidad");
        grid.addColumn(a -> a.getCategoria().getEtiqueta()).setHeader("Categoría");
        grid.addColumn(a -> a.getModalidad().getEtiqueta()).setHeader("Modalidad");
        grid.addColumn(a -> a.getEstado().getEtiqueta()).setHeader("Estado");
    }

    private void refrescarGrid() {
        if (selectorEdicion.getValue() != null) {
            grid.setItems(agrupacionService.listarPorEdicion(selectorEdicion.getValue()));
        } else {
            grid.setItems();
        }
    }
}