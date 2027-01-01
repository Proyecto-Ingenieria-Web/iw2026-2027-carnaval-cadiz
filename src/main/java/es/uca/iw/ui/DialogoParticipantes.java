package es.uca.iw.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.TextField;
import es.uca.iw.domain.*;
import es.uca.iw.service.AgrupacionService;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.List;

/** Alta y baja de integrantes y autores, común a la inscripción y a la catalogación. */
final class DialogoParticipantes {

    private DialogoParticipantes() {
    }

    static void abrir(AgrupacionService agrupacionService, Agrupacion agrupacion, Runnable alCambiar) {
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
            if (agrupacion.isHistorica()) {
                contador.setText("Personas registradas: " + lista.size());
                alCambiar.run();
                return;
            }
            contador.setText("Componentes en escena: " + enEscena + " (permitido: " + min + "–" + max + ")"
                    + (ok ? " · Válido para enviar" : " · Fuera de rango"));
            contador.getStyle().set("color", ok ? "var(--lumo-success-text-color)" : "var(--lumo-error-text-color)");
            contador.getStyle().set("font-weight", "bold");
            alCambiar.run();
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
                } catch (IllegalStateException | IllegalArgumentException | OptimisticLockingFailureException ex) {
                    avisarError(ex.getMessage());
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
            if (nombre.getValue().isBlank() || apellidos.getValue().isBlank() || rol.getValue() == null) {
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
            } catch (IllegalStateException | IllegalArgumentException | OptimisticLockingFailureException ex) {
                avisarError(ex.getMessage());
            }
        });
        addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        FlexLayout formAdd = new FlexLayout(nombre, apellidos, rol, dni, email, addBtn);
        formAdd.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        formAdd.getStyle().set("gap", "var(--lumo-space-s)");
        formAdd.setAlignItems(FlexComponent.Alignment.BASELINE);
        formAdd.setWidthFull();

        Button enviarRevision = new Button("Enviar a revisión", e -> {
            try {
                agrupacionService.enviarARevision(agrupacion.getId());
                alCambiar.run();
                dialog.close();
                Notification.show("Agrupación enviada a revisión de Secretaría")
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (IllegalStateException | IllegalArgumentException | OptimisticLockingFailureException ex) {
                avisarError(ex.getMessage());
            }
        });
        enviarRevision.addThemeVariants(ButtonVariant.LUMO_SUCCESS, ButtonVariant.LUMO_PRIMARY);

        enviarRevision.setVisible(agrupacion.getEstado() == EstadoInscripcion.BORRADOR);

        Button cerrar = new Button("Cerrar", e -> dialog.close());

        dialog.add(new VerticalLayout(new H3("Alta de integrante / autor"), formAdd, contador, gridPart));
        dialog.getFooter().add(cerrar, enviarRevision);
        refrescar.run();
        dialog.open();
    }

    private static void avisarError(String mensaje) {
        Notification.show(mensaje).addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
