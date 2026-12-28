package es.uca.iw.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import es.uca.iw.domain.*;
import es.uca.iw.service.AgrupacionService;
import es.uca.iw.service.EdicionService;
import jakarta.annotation.security.RolesAllowed;

import java.util.List;

@Route(value = "agrupaciones", layout = MainLayout.class)
@PageTitle("Inscripción de Agrupaciones | COAC")
@RolesAllowed({"REPRESENTANTE", "SECRETARIA"})
public class AgrupacionesView extends VerticalLayout {

    private final AgrupacionService agrupacionService;
    private final EdicionService edicionService;
    private final ComboBox<Edicion> selectorEdicion = new ComboBox<>("Edición");
    private final ComboBox<Pena> comboPena = new ComboBox<>("Peña (opcional)");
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

        ComboBox<Categoria> categoria = new ComboBox<>("Categoría", Categoria.values());
        categoria.setItemLabelGenerator(Categoria::getEtiqueta);
        categoria.setValue(Categoria.ADULTOS);
        categoria.setRequiredIndicatorVisible(true);

        ComboBox<Modalidad> modalidad = new ComboBox<>("Modalidad", Modalidad.values());
        modalidad.setItemLabelGenerator(m -> m.getEtiqueta() + " (" + m.getMinComponentes() + "-" + m.getMaxComponentes() + ")");
        modalidad.setValue(Modalidad.CHIRIGOTA);
        modalidad.setRequiredIndicatorVisible(true);

        refrescarPenas();
        comboPena.setItemLabelGenerator(Pena::getNombre);
        comboPena.setPlaceholder("Sin peña");
        comboPena.setClearButtonVisible(true);

        Button nuevaPena = new Button(VaadinIcon.PLUS.create(), e -> abrirDialogoNuevaPena());
        nuevaPena.setTooltipText("Dar de alta una nueva peña");
        nuevaPena.setAriaLabel("Dar de alta una nueva peña");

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
                ag.setPena(comboPena.getValue());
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

        FlexLayout form = new FlexLayout(nombre, localidad, categoria, modalidad, comboPena, nuevaPena, inscribir);
        form.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        form.getStyle().set("gap", "var(--lumo-space-m)");
        form.setAlignItems(Alignment.BASELINE);
        form.setWidthFull();
        return form;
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
            long enEscena = agrupacionService.contarComponentesEnEscena(a);
            return enEscena + " (" + a.getModalidad().getMinComponentes() + "-" + a.getModalidad().getMaxComponentes() + ")";
        }).setHeader("En escena").setAutoWidth(true);
        grid.addColumn(a -> a.getEstado().getEtiqueta()).setHeader("Estado").setAutoWidth(true);

        grid.addComponentColumn(ag -> {
            Button btn = new Button("Participantes", VaadinIcon.USERS.create(),
                    e -> abrirDialogoParticipantes(ag));
            btn.addThemeVariants(ButtonVariant.LUMO_SMALL);
            btn.setAriaLabel("Gestionar participantes de " + ag.getNombre());
            btn.setTooltipText("Ver, añadir o quitar integrantes");
            return btn;
        }).setHeader("Ficha").setAutoWidth(true).setFlexGrow(0);
    }

    private void abrirDialogoNuevaPena() {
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
            if (nombre.isEmpty() || localidad.isEmpty()) {
                Notification.show("Completa nombre y localidad").addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
            Pena guardada = agrupacionService.guardarPena(new Pena(nombre.getValue(), localidad.getValue()));
            refrescarPenas();
            comboPena.setValue(guardada);
            dialog.close();
            Notification.show("Peña creada").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        });
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button cancelar = new Button("Cancelar", e -> dialog.close());
        dialog.add(new VerticalLayout(nombre, localidad));
        dialog.getFooter().add(cancelar, guardar);
        dialog.open();
    }

    private void abrirDialogoParticipantes(Agrupacion agrupacion) {
        Dialog dialog = new Dialog();
        dialog.setWidth("900px");
        dialog.setHeaderTitle("Participantes · " + agrupacion.getNombre() + " (" + agrupacion.getModalidad().getEtiqueta() + ")");

        Span contador = new Span();
        contador.getElement().setAttribute("role", "status");
        contador.getElement().setAttribute("aria-live", "polite");

        Grid<Participante> gridPart = new Grid<>(Participante.class, false);
        gridPart.setAriaLabel("Participantes de " + agrupacion.getNombre());
        gridPart.setEmptyStateText("Aún no hay participantes dados de alta.");

        Runnable refrescar = () -> {
            List<Participante> lista = agrupacionService.listarParticipantes(agrupacion);
            gridPart.setItems(lista);
            long enEscena = lista.stream().filter(p -> p.getRol().isCuentaEnEscena()).count();
            int min = agrupacion.getModalidad().getMinComponentes();
            int max = agrupacion.getModalidad().getMaxComponentes();
            boolean ok = enEscena >= min && enEscena <= max;
            contador.setText("Componentes en escena: " + enEscena + " (permitido: " + min + "–" + max + ")"
                    + (ok ? " · Válido para enviar" : " · Fuera de rango"));
            contador.getStyle().set("color", ok ? "var(--lumo-success-text-color)" : "var(--lumo-error-text-color)");
            contador.getStyle().set("font-weight", "bold");
            refrescarGrid();
        };

        gridPart.addColumn(Participante::getNombre).setHeader("Nombre").setAutoWidth(true);
        gridPart.addColumn(Participante::getApellidos).setHeader("Apellidos").setAutoWidth(true);
        gridPart.addColumn(p -> p.getRol().getEtiqueta()).setHeader("Rol").setAutoWidth(true);
        gridPart.addColumn(p -> p.getRol().isCuentaEnEscena() ? "Sí" : "No").setHeader("¿Escena?").setAutoWidth(true);
        gridPart.addColumn(Participante::getDni).setHeader("DNI").setAutoWidth(true);
        gridPart.addComponentColumn(p -> {
            Button borrar = new Button(VaadinIcon.TRASH.create(), e -> {
                try {
                    agrupacionService.eliminarParticipante(agrupacion.getId(), p);
                    refrescar.run();
                } catch (IllegalStateException ex) {
                    Notification.show(ex.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
                }
            });
            borrar.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY_INLINE);
            borrar.setTooltipText("Eliminar participante");
            borrar.setAriaLabel("Eliminar a " + p.getNombre() + " " + p.getApellidos());
            return borrar;
        }).setHeader("Quitar").setAutoWidth(true).setFlexGrow(0);

        TextField nombre = new TextField("Nombre");
        nombre.setRequiredIndicatorVisible(true);
        TextField apellidos = new TextField("Apellidos");
        apellidos.setRequiredIndicatorVisible(true);
        ComboBox<RolParticipante> rol = new ComboBox<>("Rol", RolParticipante.values());
        rol.setItemLabelGenerator(RolParticipante::getEtiqueta);
        rol.setValue(RolParticipante.COMPONENTE);
        rol.setRequiredIndicatorVisible(true);
        TextField dni = new TextField("DNI (interno)");
        EmailField email = new EmailField("Email (interno)");
        email.setErrorMessage("Introduce un correo válido");

        Button addBtn = new Button("Añadir", e -> {
            if (nombre.isEmpty() || apellidos.isEmpty() || rol.getValue() == null) {
                Notification.show("Nombre, apellidos y rol son obligatorios").addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
            try {
                Participante p = new Participante(nombre.getValue(), apellidos.getValue(), rol.getValue());
                p.setDni(dni.getValue());
                p.setEmail(email.getValue());
                agrupacionService.agregarParticipante(agrupacion.getId(), p);
                nombre.clear();
                apellidos.clear();
                dni.clear();
                email.clear();
                refrescar.run();
            } catch (IllegalStateException ex) {
                Notification.show(ex.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        FlexLayout formAdd = new FlexLayout(nombre, apellidos, rol, dni, email, addBtn);
        formAdd.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        formAdd.getStyle().set("gap", "var(--lumo-space-s)");
        formAdd.setAlignItems(Alignment.BASELINE);
        formAdd.setWidthFull();

        Button enviarRevision = new Button("Enviar a revisión", e -> {
            try {
                agrupacionService.enviarARevision(agrupacion.getId());
                refrescarGrid();
                dialog.close();
                Notification.show("Agrupación enviada a revisión de Secretaría")
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (IllegalStateException ex) {
                Notification.show(ex.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        enviarRevision.addThemeVariants(ButtonVariant.LUMO_SUCCESS, ButtonVariant.LUMO_PRIMARY);

        Button cerrar = new Button("Cerrar", e -> dialog.close());

        dialog.add(new VerticalLayout(new H3("Alta de integrante / autor"), formAdd, contador, gridPart));
        dialog.getFooter().add(cerrar, enviarRevision);
        refrescar.run();
        dialog.open();
    }

    private void refrescarPenas() {
        comboPena.setItems(agrupacionService.listarPenas());
    }

    private void refrescarGrid() {
        if (selectorEdicion.getValue() != null) {
            grid.setItems(agrupacionService.listarPorEdicion(selectorEdicion.getValue()));
        } else {
            grid.setItems();
        }
    }
}