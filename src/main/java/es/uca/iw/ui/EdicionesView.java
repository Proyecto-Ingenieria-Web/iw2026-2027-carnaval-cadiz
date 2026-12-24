package es.uca.iw.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import es.uca.iw.domain.*;
import es.uca.iw.service.EdicionService;
import jakarta.annotation.security.RolesAllowed;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Ediciones y Fases | COAC")
@RolesAllowed("SECRETARIA")
public class EdicionesView extends VerticalLayout {

    private final EdicionService edicionService;
    private final Grid<Edicion> gridEdiciones = new Grid<>(Edicion.class, false);
    private final Grid<Fase> gridFases = new Grid<>(Fase.class, false);
    private final ComboBox<Categoria> filtroCategoria = new ComboBox<>("Categoría", Categoria.values());
    private Edicion edicionSeleccionada;

    public EdicionesView(EdicionService edicionService) {
        this.edicionService = edicionService;
        setSizeFull();

        add(new H2("Administración de Ediciones del Concurso"));
        add(crearFormularioEdicion());
        configurarGridEdiciones();
        add(gridEdiciones);

        add(new H3("Fases por Categoría de la Edición Seleccionada"));
        add(crearPanelFases());
        configurarGridFases();
        add(gridFases);

        refrescarEdiciones();
    }

    private HorizontalLayout crearFormularioEdicion() {
        IntegerField anio = new IntegerField("Año");
        anio.setValue(2027);
        TextField nombre = new TextField("Nombre");
        nombre.setPlaceholder("Ej: COAC 2027");
        ComboBox<EstadoEdicion> estado = new ComboBox<>("Estado", EstadoEdicion.values());
        estado.setItemLabelGenerator(EstadoEdicion::getEtiqueta);
        estado.setValue(EstadoEdicion.INSCRIPCION_ABIERTA);
        DatePicker inicio = new DatePicker("Inicio inscripción");
        DatePicker fin = new DatePicker("Fin inscripción");

        Button guardar = new Button("Crear Edición", e -> {
            if (anio.getValue() == null || nombre.isEmpty()) {
                Notification.show("Año y nombre son obligatorios").addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
            Edicion ed = new Edicion(anio.getValue(), nombre.getValue());
            ed.setEstado(estado.getValue());
            ed.setFechaInicioInscripcion(inicio.getValue());
            ed.setFechaFinInscripcion(fin.getValue());
            edicionService.guardarEdicion(ed);
            refrescarEdiciones();
            Notification.show("Edición guardada").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        });
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout form = new HorizontalLayout(anio, nombre, estado, inicio, fin, guardar);
        form.setDefaultVerticalComponentAlignment(Alignment.BASELINE);
        return form;
    }

    private void configurarGridEdiciones() {
        gridEdiciones.addColumn(Edicion::getAnio).setHeader("Año").setAutoWidth(true);
        gridEdiciones.addColumn(Edicion::getNombre).setHeader("Edición");
        gridEdiciones.addColumn(e -> e.getEstado().getEtiqueta()).setHeader("Estado");
        gridEdiciones.addComponentColumn(ed -> {
            Button btnEstandar = new Button("Generar fases estándar", e -> {
                edicionService.crearFasesEstandar(ed.getId());
                refrescarFases();
                Notification.show("Fases estándar generadas");
            });
            return btnEstandar;
        }).setHeader("Acciones");

        gridEdiciones.asSingleSelect().addValueChangeListener(e -> {
            edicionSeleccionada = e.getValue();
            refrescarFases();
        });
    }

    private HorizontalLayout crearPanelFases() {
        filtroCategoria.setItemLabelGenerator(Categoria::getEtiqueta);
        filtroCategoria.setValue(Categoria.ADULTOS);
        filtroCategoria.addValueChangeListener(e -> refrescarFases());

        TextField nombreFase = new TextField("Nueva fase");
        nombreFase.setPlaceholder("Ej: Semifinales - Pase 1");
        IntegerField orden = new IntegerField("Orden");
        orden.setValue(1);
        Checkbox conCriba = new Checkbox("Con criba eliminatoria", true);

        Button agregar = new Button("Añadir fase", e -> {
            if (edicionSeleccionada == null || nombreFase.isEmpty() || orden.getValue() == null) {
                Notification.show("Selecciona una edición y completa los datos de la fase")
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
            Fase nueva = new Fase(nombreFase.getValue(), orden.getValue(), filtroCategoria.getValue(), conCriba.getValue());
            edicionService.agregarFase(edicionSeleccionada.getId(), nueva);
            nombreFase.clear();
            refrescarFases();
        });

        HorizontalLayout panel = new HorizontalLayout(filtroCategoria, nombreFase, orden, conCriba, agregar);
        panel.setDefaultVerticalComponentAlignment(Alignment.BASELINE);
        return panel;
    }

    private void configurarGridFases() {
        gridFases.addColumn(Fase::getOrden).setHeader("Orden").setAutoWidth(true);
        gridFases.addColumn(Fase::getNombre).setHeader("Nombre de Fase");
        gridFases.addColumn(f -> f.isConCriba() ? "Sí (Eliminatoria)" : "No (Acumulativa)").setHeader("Criba");
        gridFases.addColumn(f -> f.isCerrada() ? "Cerrada" : "Abierta").setHeader("Acta");
    }

    private void refrescarEdiciones() {
        gridEdiciones.setItems(edicionService.listarTodas());
    }

    private void refrescarFases() {
        if (edicionSeleccionada != null && filtroCategoria.getValue() != null) {
            gridFases.setItems(edicionService.listarFases(edicionSeleccionada, filtroCategoria.getValue()));
        } else {
            gridFases.setItems();
        }
    }
}