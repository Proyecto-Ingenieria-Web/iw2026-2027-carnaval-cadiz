package es.uca.iw.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.Autocomplete;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import es.uca.iw.domain.RolUsuario;
import es.uca.iw.service.UsuarioService;
import es.uca.iw.service.UsuarioService.DatosUsuario;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.dao.OptimisticLockingFailureException;

@Route(value = "usuarios", layout = MainLayout.class)
@PageTitle("Usuarios | COAC")
@RolesAllowed("ADMINISTRADOR")
public class UsuariosView extends VerticalLayout {

    private final UsuarioService usuarioService;
    private final Grid<DatosUsuario> grid = new Grid<>(DatosUsuario.class, false);

    public UsuariosView(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
        setSizeFull();

        Button nuevo = new Button("Nuevo usuario", VaadinIcon.PLUS.create(), e -> abrirDialogoAlta());
        nuevo.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        nuevo.setTooltipText("Crear una cuenta y asignarle un rol");

        configurarGrid();
        add(new H2("Gestión de Usuarios"), nuevo, grid);
        refrescarGrid();
    }

    private void configurarGrid() {
        grid.setAriaLabel("Listado de cuentas de usuario");
        grid.setEmptyStateText("No hay cuentas de usuario.");

        grid.addColumn(DatosUsuario::username).setHeader("Usuario").setSortable(true).setAutoWidth(true);
        grid.addColumn(DatosUsuario::nombreCompleto).setHeader("Nombre").setSortable(true).setAutoWidth(true);
        grid.addColumn(u -> u.rol().getEtiqueta()).setHeader("Rol").setSortable(true).setAutoWidth(true);
        grid.addColumn(u -> u.activo() ? "Activa" : "Desactivada").setHeader("Estado").setAutoWidth(true);

        grid.addComponentColumn(usuario -> {
            Button editar = new Button("Editar", VaadinIcon.EDIT.create(), e -> abrirDialogoEdicion(usuario));
            editar.addThemeVariants(ButtonVariant.LUMO_SMALL);
            editar.setAriaLabel("Editar la cuenta " + usuario.username());
            editar.setTooltipText("Cambiar el nombre o el rol");

            Button clave = new Button("Contraseña", VaadinIcon.KEY.create(), e -> abrirDialogoClave(usuario));
            clave.addThemeVariants(ButtonVariant.LUMO_SMALL);
            clave.setAriaLabel("Restablecer la contraseña de " + usuario.username());
            clave.setTooltipText("Asignar una contraseña nueva");

            String accion = usuario.activo() ? "Desactivar" : "Activar";
            Button estado = new Button(accion, e -> cambiarActivo(usuario));
            estado.addThemeVariants(ButtonVariant.LUMO_SMALL);
            if (usuario.activo()) {
                estado.addThemeVariants(ButtonVariant.LUMO_ERROR);
            }
            estado.setAriaLabel(accion + " la cuenta " + usuario.username());
            estado.setTooltipText(usuario.activo() ? "Impedir el acceso sin borrar sus datos" : "Permitir de nuevo el acceso");

            return new HorizontalLayout(editar, clave, estado);
        }).setHeader("Acciones").setAutoWidth(true).setFlexGrow(0);
    }

    private void abrirDialogoAlta() {
        TextField username = new TextField("Usuario");
        username.setRequiredIndicatorVisible(true);
        username.setHelperText("Letras sin tilde, números, punto o guion");
        username.setMaxLength(60);
        username.setWidthFull();
        TextField nombre = crearCampoNombre("");
        ComboBox<RolUsuario> rol = crearSelectorRol(RolUsuario.REPRESENTANTE);
        PasswordField clave = crearCampoClave("Contraseña inicial");

        Dialog dialog = crearDialogo("Nuevo usuario", "Usuario creado",
                () -> usuarioService.crear(username.getValue().trim(), nombre.getValue(), rol.getValue(), clave.getValue()));
        dialog.add(new VerticalLayout(username, nombre, rol, clave));
        dialog.open();
    }

    private void abrirDialogoEdicion(DatosUsuario usuario) {
        TextField nombre = crearCampoNombre(usuario.nombreCompleto());
        ComboBox<RolUsuario> rol = crearSelectorRol(usuario.rol());

        Dialog dialog = crearDialogo("Editar · " + usuario.username(), "Usuario actualizado",
                () -> usuarioService.actualizar(usuario.id(), usuario.version(), nombre.getValue(), rol.getValue()));
        dialog.add(new VerticalLayout(nombre, rol));
        dialog.open();
    }

    private void abrirDialogoClave(DatosUsuario usuario) {
        PasswordField clave = crearCampoClave("Contraseña nueva");

        Dialog dialog = crearDialogo("Restablecer contraseña · " + usuario.username(), "Contraseña restablecida",
                () -> usuarioService.restablecerClave(usuario.id(), clave.getValue()));
        dialog.add(new VerticalLayout(clave));
        dialog.open();
    }

    private void cambiarActivo(DatosUsuario usuario) {
        if (!usuario.activo()) {
            ejecutar(() -> usuarioService.cambiarActivo(usuario.id(), true), "Cuenta activada");
            return;
        }
        ConfirmDialog confirmacion = new ConfirmDialog(
                "¿Desactivar la cuenta " + usuario.username() + "?",
                "No podrá acceder hasta que la actives de nuevo. Sus inscripciones y puntuaciones se conservan.",
                "Desactivar", e -> ejecutar(() -> usuarioService.cambiarActivo(usuario.id(), false), "Cuenta desactivada"),
                "Cancelar", e -> { });
        confirmacion.setConfirmButtonTheme("error primary");
        confirmacion.open();
    }

    private Dialog crearDialogo(String titulo, String mensajeExito, Runnable accion) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(titulo);
        dialog.setWidth("420px");
        Button guardar = new Button("Guardar", e -> {
            if (ejecutar(accion, mensajeExito)) {
                dialog.close();
            }
        });
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(new Button("Cancelar", e -> dialog.close()), guardar);
        return dialog;
    }

    private boolean ejecutar(Runnable accion, String mensajeExito) {
        try {
            accion.run();
            refrescarGrid();
            Notification.show(mensajeExito).addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            return true;
        } catch (OptimisticLockingFailureException ex) {
            refrescarGrid();
            avisarError("Otra persona ha modificado la cuenta. Cierra el diálogo y vuelve a intentarlo.");
        } catch (IllegalStateException ex) {
            avisarError(ex.getMessage());
        }
        return false;
    }

    private void avisarError(String mensaje) {
        Notification.show(mensaje).addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    private TextField crearCampoNombre(String inicial) {
        TextField nombre = new TextField("Nombre completo");
        nombre.setValue(inicial);
        nombre.setMaxLength(120);
        nombre.setRequiredIndicatorVisible(true);
        nombre.setWidthFull();
        return nombre;
    }

    private ComboBox<RolUsuario> crearSelectorRol(RolUsuario inicial) {
        ComboBox<RolUsuario> rol = new ComboBox<>("Rol", RolUsuario.values());
        rol.setItemLabelGenerator(RolUsuario::getEtiqueta);
        rol.setValue(inicial);
        rol.setRequiredIndicatorVisible(true);
        rol.setWidthFull();
        return rol;
    }

    private PasswordField crearCampoClave(String etiqueta) {
        PasswordField clave = new PasswordField(etiqueta);
        clave.setHelperText("Mínimo " + UsuarioService.MIN_CLAVE + " caracteres");
        clave.setAutocomplete(Autocomplete.NEW_PASSWORD);
        clave.setRequiredIndicatorVisible(true);
        clave.setWidthFull();
        return clave;
    }

    private void refrescarGrid() {
        grid.setItems(usuarioService.listar());
    }
}
