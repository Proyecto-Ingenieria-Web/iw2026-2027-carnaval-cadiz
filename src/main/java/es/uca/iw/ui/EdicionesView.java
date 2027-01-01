package es.uca.iw.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import es.uca.iw.domain.*;
import es.uca.iw.service.EdicionService;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.dao.OptimisticLockingFailureException;

@Route(value = "ediciones", layout = MainLayout.class)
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

    private FlexLayout crearFormularioEdicion() {
        IntegerField anio = new IntegerField("Año");
        anio.setValue(2027);
        anio.setRequiredIndicatorVisible(true);
        anio.setErrorMessage("El año es obligatorio");

        TextField nombre = new TextField("Nombre");
        nombre.setPlaceholder("Ej: COAC 2027");
        nombre.setRequiredIndicatorVisible(true);
        nombre.setErrorMessage("El nombre es obligatorio");

        ComboBox<EstadoEdicion> estado = new ComboBox<>("Estado", EstadoEdicion.values());
        estado.setItemLabelGenerator(EstadoEdicion::getEtiqueta);
        estado.setValue(EstadoEdicion.INSCRIPCION_ABIERTA);
        estado.setRequiredIndicatorVisible(true);

        DatePicker inicio = new DatePicker("Inicio inscripción");
        inicio.setPlaceholder("dd/mm/aaaa");
        DatePicker fin = new DatePicker("Fin inscripción");
        fin.setPlaceholder("dd/mm/aaaa");

        Button guardar = new Button("Crear Edición", e -> {
            if (anio.getValue() == null || nombre.isEmpty()) {
                Notification.show("Año y nombre son obligatorios").addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
            Edicion ed = new Edicion(anio.getValue(), nombre.getValue());
            ed.setEstado(estado.getValue());
            ed.setFechaInicioInscripcion(inicio.getValue());
            ed.setFechaFinInscripcion(fin.getValue());
            try {
                edicionService.guardarEdicion(ed);
                nombre.clear();
                refrescarEdiciones();
                Notification.show("Edición guardada").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (IllegalStateException ex) {
                Notification.show(ex.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        FlexLayout form = new FlexLayout(anio, nombre, estado, inicio, fin, guardar);
        form.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        form.getStyle().set("gap", "var(--lumo-space-m)");
        form.setAlignItems(Alignment.BASELINE);
        form.setWidthFull();
        return form;
    }

    private void configurarGridEdiciones() {
        gridEdiciones.setAriaLabel("Lista de ediciones del concurso");
        gridEdiciones.setEmptyStateText("No hay ediciones creadas todavía.");

        gridEdiciones.addColumn(Edicion::getAnio).setHeader("Año").setAutoWidth(true);
        gridEdiciones.addColumn(Edicion::getNombre).setHeader("Edición").setAutoWidth(true);
        gridEdiciones.addColumn(e -> e.getEstado().getEtiqueta()).setHeader("Estado").setAutoWidth(true);
        gridEdiciones.addComponentColumn(ed -> {
            Button btnEstandar = new Button("Generar fases estándar", e -> {
                edicionService.crearFasesEstandar(ed.getId());
                refrescarFases();
                Notification.show("Fases estándar generadas").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            });
            btnEstandar.setAriaLabel("Generar fases estándar para " + ed.getNombre());
            btnEstandar.setTooltipText("Crea automáticamente las fases típicas de esta edición");

            Button btnEditar = new Button("Editar", e -> abrirDialogoEdicion(ed));
            btnEditar.setAriaLabel("Editar " + ed.getNombre());
            btnEditar.setTooltipText("Cambiar el nombre, el estado o el plazo de inscripción");
            return new HorizontalLayout(btnEditar, btnEstandar);
        }).setHeader("Acciones").setAutoWidth(true).setFlexGrow(0);

        gridEdiciones.asSingleSelect().addValueChangeListener(e -> {
            edicionSeleccionada = e.getValue();
            refrescarFases();
        });
    }

    private void abrirDialogoEdicion(Edicion edicion) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Editar edición de " + edicion.getAnio());

        TextField nombre = new TextField("Nombre");
        nombre.setValue(edicion.getNombre());
        nombre.setRequiredIndicatorVisible(true);

        ComboBox<EstadoEdicion> estado = new ComboBox<>("Estado", EstadoEdicion.values());
        estado.setItemLabelGenerator(EstadoEdicion::getEtiqueta);
        estado.setValue(edicion.getEstado());
        estado.setRequiredIndicatorVisible(true);

        DatePicker inicio = new DatePicker("Inicio inscripción", edicion.getFechaInicioInscripcion());
        DatePicker fin = new DatePicker("Fin inscripción", edicion.getFechaFinInscripcion());

        Button guardar = new Button("Guardar", e -> {
            if (nombre.getValue().isBlank() || estado.getValue() == null) {
                Notification.show("Nombre y estado son obligatorios").addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
            try {
                edicionService.actualizarEdicion(edicion.getId(), edicion.getVersion(), nombre.getValue().trim(),
                        estado.getValue(), inicio.getValue(), fin.getValue());
                dialog.close();
                refrescarEdiciones();
                Notification.show("Edición actualizada").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (OptimisticLockingFailureException ex) {
                dialog.close();
                refrescarEdiciones();
                Notification.show("Otro usuario ha modificado la edición. Revisa los datos e inténtalo de nuevo.")
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            } catch (IllegalStateException ex) {
                Notification.show(ex.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.add(new VerticalLayout(nombre, estado, inicio, fin));
        dialog.getFooter().add(new Button("Cancelar", e -> dialog.close()), guardar);
        dialog.open();
    }

    private FlexLayout crearPanelFases() {
        filtroCategoria.setItemLabelGenerator(Categoria::getEtiqueta);
        filtroCategoria.setValue(Categoria.ADULTOS);
        filtroCategoria.addValueChangeListener(e -> refrescarFases());

        TextField nombreFase = new TextField("Nueva fase");
        nombreFase.setPlaceholder("Ej: Semifinales - Pase 1");
        nombreFase.setRequiredIndicatorVisible(true);

        IntegerField orden = new IntegerField("Orden");
        orden.setValue(1);
        orden.setMin(1);
        orden.setRequiredIndicatorVisible(true);

        Checkbox conCriba = new Checkbox("Con criba eliminatoria", true);

        Button agregar = new Button("Añadir fase", e -> {
            if (edicionSeleccionada == null || nombreFase.isEmpty() || orden.getValue() == null) {
                Notification.show("Selecciona una edición y completa los datos de la fase")
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
            Fase nueva = new Fase(nombreFase.getValue(), orden.getValue(), filtroCategoria.getValue(), conCriba.getValue());
            try {
                edicionService.agregarFase(edicionSeleccionada.getId(), nueva);
                nombreFase.clear();
                refrescarFases();
                Notification.show("Fase añadida correctamente").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (IllegalStateException ex) {
                Notification.show(ex.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        agregar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        FlexLayout panel = new FlexLayout(filtroCategoria, nombreFase, orden, conCriba, agregar);
        panel.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        panel.getStyle().set("gap", "var(--lumo-space-m)");
        panel.setAlignItems(Alignment.BASELINE);
        panel.setWidthFull();
        return panel;
    }

    private void configurarGridFases() {
        gridFases.setAriaLabel("Fases de la edición seleccionada");
        gridFases.setEmptyStateText("Selecciona una edición arriba para ver o añadir fases.");

        gridFases.addColumn(Fase::getOrden).setHeader("Orden").setAutoWidth(true);
        gridFases.addColumn(Fase::getNombre).setHeader("Nombre de Fase").setAutoWidth(true);
        gridFases.addColumn(f -> f.isConCriba() ? "Sí (Eliminatoria)" : "No (Acumulativa)").setHeader("Criba").setAutoWidth(true);
        gridFases.addColumn(f -> f.isCerrada() ? "Cerrada" : "Abierta").setHeader("Acta").setAutoWidth(true);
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