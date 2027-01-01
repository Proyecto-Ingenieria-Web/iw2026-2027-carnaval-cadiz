package es.uca.iw.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.Autocomplete;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import es.uca.iw.service.UsuarioService;
import jakarta.annotation.security.PermitAll;

@Route(value = "mi-clave", layout = MainLayout.class)
@PageTitle("Cambiar mi contraseña | COAC")
@PermitAll
public class CambiarClaveView extends VerticalLayout {

    public CambiarClaveView(UsuarioService usuarioService) {
        setMaxWidth("420px");

        PasswordField actual = crearCampo("Contraseña actual", Autocomplete.CURRENT_PASSWORD);
        PasswordField nueva = crearCampo("Contraseña nueva", Autocomplete.NEW_PASSWORD);
        nueva.setHelperText("Mínimo " + UsuarioService.MIN_CLAVE + " caracteres");
        PasswordField repetida = crearCampo("Repite la contraseña nueva", Autocomplete.NEW_PASSWORD);

        Button guardar = new Button("Cambiar contraseña", e -> {
            if (!nueva.getValue().equals(repetida.getValue())) {
                avisarError("Las contraseñas nuevas no coinciden.");
                return;
            }
            try {
                usuarioService.cambiarMiClave(actual.getValue(), nueva.getValue());
                actual.clear();
                nueva.clear();
                repetida.clear();
                Notification.show("Contraseña cambiada").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (IllegalStateException ex) {
                avisarError(ex.getMessage());
            }
        });
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        add(new H2("Cambiar mi contraseña"), actual, nueva, repetida, guardar);
    }

    private PasswordField crearCampo(String etiqueta, Autocomplete autocompletado) {
        PasswordField campo = new PasswordField(etiqueta);
        campo.setAutocomplete(autocompletado);
        campo.setRequiredIndicatorVisible(true);
        campo.setWidthFull();
        return campo;
    }

    private void avisarError(String mensaje) {
        Notification.show(mensaje).addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
