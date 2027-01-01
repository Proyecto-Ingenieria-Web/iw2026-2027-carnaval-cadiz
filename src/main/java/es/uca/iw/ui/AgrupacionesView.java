package es.uca.iw.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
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
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.spring.security.AuthenticationContext;
import es.uca.iw.domain.*;
import es.uca.iw.service.AgrupacionService;
import es.uca.iw.service.EdicionService;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.List;
import java.util.Map;

@Route(value = "agrupaciones", layout = MainLayout.class)
@PageTitle("Inscripción de Agrupaciones | COAC")
@RolesAllowed({"REPRESENTANTE", "SECRETARIA"})
public class AgrupacionesView extends VerticalLayout {

    private final AgrupacionService agrupacionService;
    private final EdicionService edicionService;
    private final ComboBox<Edicion> selectorEdicion = new ComboBox<>("Edición");
    private final boolean esSecretaria;
    private final Grid<Agrupacion> grid = new Grid<>(Agrupacion.class, false);
    private Map<Long, Long> componentesEnEscena = Map.of();

    public AgrupacionesView(AgrupacionService agrupacionService, EdicionService edicionService,
                            AuthenticationContext authenticationContext) {
        this.agrupacionService = agrupacionService;
        this.edicionService = edicionService;
        this.esSecretaria = authenticationContext.hasRole("SECRETARIA");
        setSizeFull();

        add(new H2("Inscripción de Agrupaciones"));
        configurarSelectorEdicion();
        add(selectorEdicion);
        add(crearFormularioInscripcion());
        configurarGrid();
        add(grid);
    }

    private void configurarSelectorEdicion() {
        List<Edicion> ediciones = edicionService.listarTodas();
        selectorEdicion.setItems(ediciones);
        selectorEdicion.setItemLabelGenerator(e -> e.getNombre() + " (" + e.getEstado().getEtiqueta() + ")");
        selectorEdicion.setPlaceholder("Selecciona edición");
        selectorEdicion.addValueChangeListener(e -> refrescarGrid());
        if (!ediciones.isEmpty()) {
            selectorEdicion.setValue(ediciones.getFirst());
        }
    }

    private FlexLayout crearFormularioInscripcion() {
        TextField nombre = new TextField("Nombre de la agrupación");
        nombre.setRequiredIndicatorVisible(true);
        nombre.setErrorMessage("El nombre es obligatorio");

        TextField localidad = new TextField("Localidad");
        localidad.setRequiredIndicatorVisible(true);
        localidad.setErrorMessage("La localidad es obligatoria");

        ComboBox<Categoria> categoria = crearSelectorCategoria(Categoria.ADULTOS);
        ComboBox<Modalidad> modalidad = crearSelectorModalidad(Modalidad.CHIRIGOTA);

        Button inscribir = new Button("Inscribir Agrupación", e -> {
            Edicion ed = selectorEdicion.getValue();
            if (ed == null || nombre.getValue().isBlank() || localidad.getValue().isBlank()
                    || categoria.isEmpty() || modalidad.isEmpty()) {
                Notification.show("Selecciona edición e indica nombre, localidad, categoría y modalidad")
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
            try {
                Agrupacion ag = new Agrupacion(nombre.getValue().trim(), localidad.getValue().trim(),
                        categoria.getValue(), modalidad.getValue(), ed);
                agrupacionService.guardarAgrupacion(ag);
                nombre.clear();
                localidad.clear();
                refrescarGrid();
                Notification.show("Agrupación inscrita en borrador").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (IllegalStateException | IllegalArgumentException | OptimisticLockingFailureException ex) {
                avisarError(ex.getMessage());
            }
        });
        inscribir.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        FlexLayout form = new FlexLayout(nombre, localidad, categoria, modalidad, inscribir);
        form.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        form.getStyle().set("gap", "var(--lumo-space-m)");
        form.setAlignItems(Alignment.BASELINE);
        form.setWidthFull();
        return form;
    }

    private ComboBox<Categoria> crearSelectorCategoria(Categoria inicial) {
        ComboBox<Categoria> categoria = new ComboBox<>("Categoría", Categoria.values());
        categoria.setItemLabelGenerator(Categoria::getEtiqueta);
        categoria.setValue(inicial);
        categoria.setRequiredIndicatorVisible(true);
        return categoria;
    }

    private ComboBox<Modalidad> crearSelectorModalidad(Modalidad inicial) {
        ComboBox<Modalidad> modalidad = new ComboBox<>("Modalidad", Modalidad.values());
        modalidad.setItemLabelGenerator(m -> m.getEtiqueta() + " (" + m.getMinComponentes() + "-" + m.getMaxComponentes() + ")");
        modalidad.setValue(inicial);
        modalidad.setRequiredIndicatorVisible(true);
        return modalidad;
    }

    private void configurarGrid() {
        grid.setAriaLabel("Listado de agrupaciones inscritas");
        grid.setEmptyStateText("No hay agrupaciones inscritas en esta edición.");

        grid.addColumn(Agrupacion::getNombre).setHeader("Agrupación").setAutoWidth(true);
        grid.addColumn(Agrupacion::getLocalidad).setHeader("Localidad").setAutoWidth(true);
        grid.addColumn(a -> a.getCategoria().getEtiqueta()).setHeader("Categoría").setAutoWidth(true);
        grid.addColumn(a -> a.getModalidad().getEtiqueta()).setHeader("Modalidad").setAutoWidth(true);
        grid.addColumn(a -> a.getPena() != null ? a.getPena().getNombre() : "—").setHeader("Peña").setAutoWidth(true);
        grid.addColumn(a -> {
            long enEscena = componentesEnEscena.getOrDefault(a.getId(), 0L);
            return enEscena + " (" + a.getModalidad().getMinComponentes() + "-" + a.getModalidad().getMaxComponentes() + ")";
        }).setHeader("En escena").setAutoWidth(true);
        grid.addColumn(a -> a.getEstado().getEtiqueta()).setHeader("Estado").setAutoWidth(true);

        grid.addComponentColumn(ag -> {
            Button btn = new Button("Participantes", VaadinIcon.USERS.create(),
                    e -> DialogoParticipantes.abrir(agrupacionService, ag, this::refrescarGrid));
            btn.addThemeVariants(ButtonVariant.LUMO_SMALL);
            btn.setAriaLabel("Gestionar participantes de " + ag.getNombre());
            btn.setTooltipText("Ver, añadir o quitar integrantes");

            Button editar = new Button("Editar", VaadinIcon.EDIT.create(), e -> abrirDialogoEdicion(ag));
            editar.addThemeVariants(ButtonVariant.LUMO_SMALL);
            editar.setAriaLabel("Editar los datos de " + ag.getNombre());
            editar.setTooltipText("Cambiar nombre, localidad, categoría o modalidad");

            HorizontalLayout acciones = new HorizontalLayout(editar, btn);
            if (esSecretaria) {
                Button pena = new Button("Peña", VaadinIcon.LINK.create(), e -> abrirDialogoPena(ag));
                pena.addThemeVariants(ButtonVariant.LUMO_SMALL);
                pena.setAriaLabel("Asociar una peña a " + ag.getNombre());
                pena.setTooltipText("Asociar la agrupación a una peña (opcional)");
                acciones.add(pena);
            }
            return acciones;
        }).setHeader("Ficha").setAutoWidth(true).setFlexGrow(0);
    }

    private void abrirDialogoEdicion(Agrupacion agrupacion) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Editar · " + agrupacion.getNombre());

        TextField nombre = new TextField("Nombre de la agrupación");
        nombre.setValue(agrupacion.getNombre());
        nombre.setRequiredIndicatorVisible(true);
        TextField localidad = new TextField("Localidad");
        localidad.setValue(agrupacion.getLocalidad());
        localidad.setRequiredIndicatorVisible(true);
        ComboBox<Categoria> categoria = crearSelectorCategoria(agrupacion.getCategoria());
        ComboBox<Modalidad> modalidad = crearSelectorModalidad(agrupacion.getModalidad());

        Button guardar = new Button("Guardar", e -> {
            if (nombre.getValue().isBlank() || localidad.getValue().isBlank()
                    || categoria.isEmpty() || modalidad.isEmpty()) {
                avisarError("Completa todos los campos obligatorios");
                return;
            }
            try {
                agrupacionService.actualizarDatos(agrupacion.getId(), agrupacion.getVersion(),
                        nombre.getValue().trim(), localidad.getValue().trim(),
                        categoria.getValue(), modalidad.getValue());
                dialog.close();
                refrescarGrid();
                Notification.show("Agrupación actualizada").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (OptimisticLockingFailureException ex) {
                dialog.close();
                refrescarGrid();
                avisarError("Otro usuario ha modificado la agrupación. Revisa los datos e inténtalo de nuevo.");
            } catch (IllegalStateException | IllegalArgumentException ex) {
                avisarError(ex.getMessage());
            }
        });
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.add(new VerticalLayout(nombre, localidad, categoria, modalidad));
        dialog.getFooter().add(new Button("Cancelar", e -> dialog.close()), guardar);
        dialog.open();
    }

    private void abrirDialogoPena(Agrupacion agrupacion) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Peña · " + agrupacion.getNombre());

        ComboBox<Pena> pena = new ComboBox<>("Peña (opcional)", agrupacionService.listarPenas());
        pena.setItemLabelGenerator(Pena::getNombre);
        pena.setPlaceholder("Sin peña");
        pena.setClearButtonVisible(true);
        pena.setValue(agrupacion.getPena());
        pena.setWidthFull();

        Button nueva = new Button("Nueva peña", VaadinIcon.PLUS.create(), e -> abrirDialogoNuevaPena(pena));
        nueva.setTooltipText("Dar de alta una nueva peña");

        Button guardar = new Button("Guardar", e -> {
            try {
                agrupacionService.asignarPena(agrupacion.getId(), pena.getValue());
                dialog.close();
                refrescarGrid();
                Notification.show("Peña actualizada").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (IllegalStateException | IllegalArgumentException | OptimisticLockingFailureException ex) {
                avisarError(ex.getMessage());
            }
        });
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.add(new VerticalLayout(pena, nueva));
        dialog.getFooter().add(new Button("Cancelar", e -> dialog.close()), guardar);
        dialog.open();
    }

    private void abrirDialogoNuevaPena(ComboBox<Pena> destino) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Alta rápida de Peña");

        TextField nombre = new TextField("Nombre de la peña");
        nombre.setRequiredIndicatorVisible(true);
        nombre.setWidthFull();

        TextField localidad = new TextField("Localidad");
        localidad.setRequiredIndicatorVisible(true);
        localidad.setValue("Cádiz");
        localidad.setWidthFull();

        Button guardar = new Button("Guardar", e -> {
            if (nombre.getValue().isBlank() || localidad.getValue().isBlank()) {
                Notification.show("Completa nombre y localidad").addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
            try {
                Pena guardada = agrupacionService.guardarPena(
                        new Pena(nombre.getValue().trim(), localidad.getValue().trim()));
                destino.setItems(agrupacionService.listarPenas());
                destino.setValue(guardada);
                dialog.close();
                Notification.show("Peña creada").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (IllegalStateException ex) {
                avisarError(ex.getMessage());
            }
        });
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button cancelar = new Button("Cancelar", e -> dialog.close());
        dialog.add(new VerticalLayout(nombre, localidad));
        dialog.getFooter().add(cancelar, guardar);
        dialog.open();
    }

    private void avisarError(String mensaje) {
        Notification.show(mensaje).addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    private void refrescarGrid() {
        if (selectorEdicion.getValue() != null) {
            List<Agrupacion> agrupaciones = agrupacionService.listarGestionables(selectorEdicion.getValue());
            componentesEnEscena = agrupacionService.contarComponentesEnEscena(agrupaciones);
            grid.setItems(agrupaciones);
        } else {
            grid.setItems();
        }
    }
}