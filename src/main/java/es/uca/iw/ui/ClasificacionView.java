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
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.spring.security.AuthenticationContext;
import es.uca.iw.domain.*;
import es.uca.iw.service.EdicionService;
import es.uca.iw.service.FaseService;
import es.uca.iw.service.PuntuacionService;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Route(value = "clasificacion", layout = MainLayout.class)
@PageTitle("Clasificación Oficial | COAC")
@AnonymousAllowed
public class ClasificacionView extends VerticalLayout {

    private final EdicionService edicionService;
    private final PuntuacionService puntuacionService;
    private final FaseService faseService;
    private final boolean esSecretaria;

    private final ComboBox<Edicion> selectorEdicion = new ComboBox<>("Edición");
    private final ComboBox<Categoria> selectorCategoria = new ComboBox<>("Categoría", Categoria.values());
    private final ComboBox<Modalidad> selectorModalidad = new ComboBox<>("Modalidad", Modalidad.values());
    private final ComboBox<Fase> selectorFase = new ComboBox<>("Fase");
    private final Grid<PuntuacionService.FilaClasificacion> grid = new Grid<>(PuntuacionService.FilaClasificacion.class, false);
    private final Paragraph infoEstado = new Paragraph();

    public ClasificacionView(EdicionService edicionService,
                             PuntuacionService puntuacionService,
                             FaseService faseService,
                             AuthenticationContext authenticationContext) {
        this.edicionService = edicionService;
        this.puntuacionService = puntuacionService;
        this.faseService = faseService;
        this.esSecretaria = authenticationContext.hasRole("SECRETARIA");

        setSizeFull();
        add(new H2("Clasificación Oficial"));
        add(new Paragraph("Al cerrar cada fase se publican las puntuaciones de las agrupaciones eliminadas; las de las "
                + "clasificadas se publican al terminar su participación."));

        infoEstado.getElement().setAttribute("role", "status");
        infoEstado.getElement().setAttribute("aria-live", "polite");

        configurarFiltros();
        if (esSecretaria) {
            configurarBotonesSecretaria();
        }
        add(infoEstado);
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

    private void configurarBotonesSecretaria() {
        Button cerrar = new Button("Cerrar fase y publicar eliminadas", VaadinIcon.LOCK.create(), e -> {
            Fase fase = selectorFase.getValue();
            if (fase == null) {
                Notification.show("Selecciona primero una fase").addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
            if (fase.isCerrada()) {
                Notification.show("La fase ya está cerrada").addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
            abrirDialogoCierre(fase);
        });
        cerrar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        cerrar.setTooltipText("Fija las clasificadas y publica las puntuaciones de las eliminadas");
        add(cerrar);
    }

    private void abrirDialogoCierre(Fase fase) {
        boolean ultima = faseService.esUltima(fase);
        boolean elegirClasificadas = !ultima && fase.isConCriba();

        Dialog dialog = new Dialog();
        dialog.setWidth("800px");
        dialog.setHeaderTitle("Cerrar " + fase.getNombre() + " · " + fase.getCategoria().getEtiqueta());

        String explicacion;
        if (ultima) {
            explicacion = "Es la última fase: se publicarán todas las puntuaciones de la categoría.";
        } else if (elegirClasificadas) {
            explicacion = "Marca las agrupaciones que pasan a la siguiente fase, también en caso de empate. "
                    + "Solo se publicarán las puntuaciones de las no marcadas.";
        } else {
            explicacion = "Fase sin criba: pasan todas las agrupaciones y no se publica ninguna puntuación.";
        }

        Grid<PuntuacionService.FilaClasificacion> resultado =
                new Grid<>(PuntuacionService.FilaClasificacion.class, false);
        resultado.setAriaLabel("Resultado provisional de " + fase.getNombre());
        resultado.setEmptyStateText("No hay agrupaciones participantes en esta fase.");
        resultado.setSelectionMode(elegirClasificadas ? Grid.SelectionMode.MULTI : Grid.SelectionMode.NONE);
        configurarColumnas(resultado);
        resultado.setItems(puntuacionService.obtenerResultadoProvisional(fase));

        Button confirmar = new Button("Cerrar fase definitivamente", e -> {
            Set<Long> clasificadas = resultado.getSelectedItems().stream()
                    .map(f -> f.agrupacion().getId())
                    .collect(Collectors.toSet());
            try {
                faseService.cerrar(fase.getId(), clasificadas);
                dialog.close();
                recargarFase(fase);
                Notification.show("Fase cerrada: " + fase.getNombre())
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (OptimisticLockingFailureException ex) {
                dialog.close();
                recargarFase(fase);
                Notification.show("La fase o sus puntuaciones han cambiado. Revísalas e inténtalo de nuevo.")
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            } catch (IllegalStateException ex) {
                Notification.show(ex.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        confirmar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);

        dialog.add(new VerticalLayout(
                new Paragraph(explicacion),
                new Paragraph("Después del cierre, el jurado no podrá modificar sus puntuaciones."),
                resultado));
        dialog.getFooter().add(new Button("Cancelar", e -> dialog.close()), confirmar);
        dialog.open();
    }

    private void recargarFase(Fase fase) {
        cargarFases();
        // Se elige la fase recién leída: la recibida conserva el estado anterior al cierre
        selectorFase.getListDataView().getItems().filter(fase::equals).findFirst().ifPresent(selectorFase::setValue);
        refrescarGrid();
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
        grid.setAriaLabel("Clasificación oficial de agrupaciones");
        grid.setEmptyStateText("No hay puntuaciones publicadas para los filtros actuales.");

        configurarColumnas(grid);
    }

    private void configurarColumnas(Grid<PuntuacionService.FilaClasificacion> tabla) {
        tabla.addColumn(f -> f.agrupacion().getNombre()).setHeader("Agrupación").setAutoWidth(true);
        tabla.addColumn(f -> f.agrupacion().getModalidad().getEtiqueta()).setHeader("Modalidad").setAutoWidth(true);
        tabla.addColumn(f -> f.agrupacion().getLocalidad()).setHeader("Localidad").setAutoWidth(true);
        tabla.addColumn(PuntuacionService.FilaClasificacion::numJurados).setHeader("Jurados").setWidth("90px").setFlexGrow(0);
        tabla.addColumn(f -> String.format("%.2f pts", f.puntuacionMedia())).setHeader("Puntuación media").setAutoWidth(true);
    }

    private void refrescarGrid() {
        Fase fase = selectorFase.getValue();
        if (fase == null) {
            grid.setItems();
            infoEstado.setText("Selecciona una fase para consultar la clasificación.");
            return;
        }
        List<PuntuacionService.FilaClasificacion> ranking =
                puntuacionService.obtenerClasificacionPublicada(fase, selectorModalidad.getValue());
        grid.setItems(ranking);

        if (ranking.isEmpty()) {
            infoEstado.setText("No hay puntuaciones publicadas todavía para " + fase.getNombre() + ".");
        } else {
            infoEstado.setText("Mostrando " + ranking.size() + " agrupaciones con puntuación publicada en " + fase.getNombre() + ".");
        }
    }
}