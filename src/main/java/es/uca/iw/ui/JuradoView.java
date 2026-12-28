package es.uca.iw.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.spring.security.AuthenticationContext;
import es.uca.iw.domain.*;
import es.uca.iw.service.AgrupacionService;
import es.uca.iw.service.EdicionService;
import es.uca.iw.service.PuntuacionService;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;
import java.util.Optional;

@Route(value = "jurado", layout = MainLayout.class)
@PageTitle("Panel del Jurado | COAC")
@RolesAllowed({"JURADO", "SECRETARIA"})
public class JuradoView extends VerticalLayout {

    private final EdicionService edicionService;
    private final AgrupacionService agrupacionService;
    private final PuntuacionService puntuacionService;
    private final String juradoUsername;

    private final ComboBox<Edicion> selectorEdicion = new ComboBox<>("Edición");
    private final ComboBox<Categoria> selectorCategoria = new ComboBox<>("Categoría", Categoria.values());
    private final ComboBox<Modalidad> selectorModalidad = new ComboBox<>("Modalidad", Modalidad.values());
    private final ComboBox<Fase> selectorFase = new ComboBox<>("Fase");
    private final Grid<Agrupacion> grid = new Grid<>(Agrupacion.class, false);

    public JuradoView(EdicionService edicionService,
                      AgrupacionService agrupacionService,
                      PuntuacionService puntuacionService,
                      AuthenticationContext authenticationContext) {
        this.edicionService = edicionService;
        this.agrupacionService = agrupacionService;
        this.puntuacionService = puntuacionService;
        this.juradoUsername = authenticationContext.getAuthenticatedUser(UserDetails.class)
                .map(UserDetails::getUsername)
                .orElse("anonimo");

        setSizeFull();
        add(new H2("Panel de Puntuación del Jurado"));
        add(new Paragraph("Sesión activa como: " + juradoUsername + ". Las puntuaciones permanecen ocultas hasta su publicación oficial (RN-09)."));

        configurarFiltros();
        configurarGrid();
        add(grid);
        cargarFases();
        refrescarGrid();
    }

    private void configurarFiltros() {
        List<Edicion> ediciones = edicionService.listarTodas();
        selectorEdicion.setItems(ediciones);
        selectorEdicion.setItemLabelGenerator(Edicion::getNombre);
        selectorEdicion.setPlaceholder("Selecciona edición");
        if (!ediciones.isEmpty()) {
            selectorEdicion.setValue(ediciones.getFirst());
        }

        selectorCategoria.setItemLabelGenerator(Categoria::getEtiqueta);
        selectorCategoria.setValue(Categoria.ADULTOS);

        selectorModalidad.setItemLabelGenerator(Modalidad::getEtiqueta);
        selectorModalidad.setPlaceholder("Todas");
        selectorModalidad.setClearButtonVisible(true);

        selectorFase.setItemLabelGenerator(Fase::getNombre);
        selectorFase.setPlaceholder("Selecciona fase");

        selectorEdicion.addValueChangeListener(e -> { cargarFases(); refrescarGrid(); });
        selectorCategoria.addValueChangeListener(e -> { cargarFases(); refrescarGrid(); });
        selectorModalidad.addValueChangeListener(e -> refrescarGrid());
        selectorFase.addValueChangeListener(e -> refrescarGrid());

        FlexLayout barra = new FlexLayout(selectorEdicion, selectorCategoria, selectorModalidad, selectorFase);
        barra.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        barra.getStyle().set("gap", "var(--lumo-space-m)");
        barra.setAlignItems(Alignment.BASELINE);
        barra.setWidthFull();
        add(barra);
    }

    private void cargarFases() {
        if (selectorEdicion.getValue() == null || selectorCategoria.getValue() == null) {
            selectorFase.clear();
            selectorFase.setItems();
            return;
        }
        List<Fase> fases = edicionService.listarFases(selectorEdicion.getValue(), selectorCategoria.getValue());
        selectorFase.setItems(fases);
        if (!fases.isEmpty()) {
            selectorFase.setValue(fases.getFirst());
        }
    }

    private void configurarGrid() {
        grid.setAriaLabel("Lista de agrupaciones para puntuar");
        grid.setEmptyStateText("No hay agrupaciones admitidas para los filtros seleccionados.");

        grid.addColumn(a -> a.getOrdenActuacion() != null ? a.getOrdenActuacion() : "—")
                .setHeader("Orden").setWidth("80px").setFlexGrow(0);
        grid.addColumn(Agrupacion::getNombre).setHeader("Agrupación").setAutoWidth(true);
        grid.addColumn(a -> a.getModalidad().getEtiqueta()).setHeader("Modalidad").setAutoWidth(true);
        grid.addColumn(a -> {
            Fase fase = selectorFase.getValue();
            if (fase == null) return "—";
            return puntuacionService.buscarPorAgrupacionFaseYJurado(a, fase, juradoUsername)
                    .map(p -> String.format("%.2f pts", p.getTotal()))
                    .orElse("Sin puntuar");
        }).setHeader("Mi puntuación").setAutoWidth(true);

        grid.addComponentColumn(agrupacion -> {
            Button puntuar = new Button("Puntuar", VaadinIcon.EDIT.create(), e -> abrirDialogoPuntuacion(agrupacion));
            puntuar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
            puntuar.setAriaLabel("Puntuar agrupación " + agrupacion.getNombre());
            puntuar.setTooltipText("Abrir formulario de puntuación");
            return puntuar;
        }).setHeader("Acción").setAutoWidth(true).setFlexGrow(0);
    }

    private void abrirDialogoPuntuacion(Agrupacion agrupacion) {
        Fase fase = selectorFase.getValue();
        if (fase == null) {
            Notification.show("Selecciona primero una fase").addThemeVariants(NotificationVariant.LUMO_ERROR);
            return;
        }

        Optional<Puntuacion> existente = puntuacionService.buscarPorAgrupacionFaseYJurado(agrupacion, fase, juradoUsername);

        Dialog dialog = new Dialog();
        dialog.setWidth("520px");
        dialog.setHeaderTitle("Puntuar · " + agrupacion.getNombre() + " (" + fase.getNombre() + ")");

        NumberField fPres = crearCampoNota("Presentación (0-100)", existente.map(Puntuacion::getPresentacion).orElse(0.0));
        NumberField fPaso = crearCampoNota("Pasodobles (0-100)", existente.map(Puntuacion::getPasodobles).orElse(0.0));
        NumberField fCupl = crearCampoNota("Cuplés (0-100)", existente.map(Puntuacion::getCuples).orElse(0.0));
        NumberField fPopu = crearCampoNota("Popurrí (0-100)", existente.map(Puntuacion::getPopurri).orElse(0.0));
        NumberField fTipo = crearCampoNota("Tipo y ejecución (0-100)", existente.map(Puntuacion::getTipo).orElse(0.0));

        TextArea obs = new TextArea("Observaciones (opcional)");
        obs.setWidthFull();
        obs.setPlaceholder("Añade notas internas sobre la actuación...");
        obs.setValue(existente.map(Puntuacion::getObservaciones).orElse(""));

        Button guardar = new Button("Guardar puntuación", e -> {
            try {
                Puntuacion p = puntuacionService.guardarPuntuacion(
                        agrupacion, fase, juradoUsername,
                        valor(fPres), valor(fPaso), valor(fCupl), valor(fPopu), valor(fTipo),
                        obs.getValue()
                );
                refrescarGrid();
                dialog.close();
                Notification.show("Puntuación guardada (" + String.format("%.2f pts", p.getTotal()) + ")")
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (OptimisticLockingFailureException ex) {
                refrescarGrid();
                dialog.close();
                Notification.show("Esta puntuación ha sido modificada por otro usuario. Recarga e inténtalo de nuevo.")
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            } catch (IllegalArgumentException ex) {
                Notification.show(ex.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button cancelar = new Button("Cancelar", e -> dialog.close());
        cancelar.setTooltipText("Cerrar sin guardar cambios");

        HorizontalLayout fila1 = new HorizontalLayout(fPres, fPaso);
        fila1.setWidthFull();
        HorizontalLayout fila2 = new HorizontalLayout(fCupl, fPopu);
        fila2.setWidthFull();

        VerticalLayout contenido = new VerticalLayout(fila1, fila2, fTipo, obs);
        contenido.setPadding(false);
        dialog.add(contenido);
        dialog.getFooter().add(cancelar, guardar);
        dialog.open();
    }

    private NumberField crearCampoNota(String label, double inicial) {
        NumberField field = new NumberField(label);
        field.setMin(0);
        field.setMax(100);
        field.setStep(0.5);
        field.setValue(inicial);
        field.setRequiredIndicatorVisible(true);
        field.setErrorMessage("Introduce un valor entre 0 y 100");
        field.setWidthFull();
        return field;
    }

    private double valor(NumberField field) {
        return field.getValue() != null ? field.getValue() : 0.0;
    }

    private void refrescarGrid() {
        Edicion edicion = selectorEdicion.getValue();
        Categoria categoria = selectorCategoria.getValue();
        Modalidad modalidad = selectorModalidad.getValue();
        if (edicion == null || categoria == null) {
            grid.setItems();
            return;
        }
        List<Agrupacion> lista = agrupacionService.listarAdmitidasPorEdicion(edicion).stream()
                .filter(a -> a.getCategoria() == categoria)
                .filter(a -> modalidad == null || a.getModalidad() == modalidad)
                .toList();
        grid.setItems(lista);
    }
}