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
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import es.uca.iw.domain.*;
import es.uca.iw.service.AgrupacionService;
import es.uca.iw.service.ArchivoService;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.List;

@Route(value = "catalogacion", layout = MainLayout.class)
@PageTitle("Catalogación del Archivo | COAC")
@RolesAllowed("SECRETARIA")
public class CatalogacionView extends VerticalLayout {

    private final ArchivoService archivoService;
    private final AgrupacionService agrupacionService;
    private final ComboBox<Edicion> selectorEdicion = new ComboBox<>("Edición finalizada");
    private final Grid<Agrupacion> grid = new Grid<>(Agrupacion.class, false);

    public CatalogacionView(ArchivoService archivoService, AgrupacionService agrupacionService) {
        this.archivoService = archivoService;
        this.agrupacionService = agrupacionService;
        setSizeFull();

        add(new H2("Catalogación del Archivo Histórico (Secretaría)"),
                new Paragraph("Solo aparecen las ediciones finalizadas. Para incorporar una antigua, créala en "
                        + "«Ediciones y Fases» con el estado «Finalizada»."));
        configurarBarra();
        configurarGrid();
        add(grid);
        refrescarGrid();
    }

    private void configurarBarra() {
        List<Edicion> ediciones = archivoService.listarEdiciones();
        selectorEdicion.setItems(ediciones);
        selectorEdicion.setItemLabelGenerator(Edicion::getNombre);
        selectorEdicion.setPlaceholder("Selecciona edición");
        if (!ediciones.isEmpty()) {
            selectorEdicion.setValue(ediciones.getFirst());
        }
        selectorEdicion.addValueChangeListener(e -> refrescarGrid());

        Button nueva = new Button("Añadir agrupación", VaadinIcon.PLUS.create(), e -> abrirDialogoAlta());
        nueva.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        nueva.setTooltipText("Incorporar una agrupación que no pasó por la inscripción");

        FlexLayout barra = new FlexLayout(selectorEdicion, nueva);
        barra.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        barra.getStyle().set("gap", "var(--lumo-space-m)");
        barra.setAlignItems(Alignment.BASELINE);
        add(barra);
    }

    private void configurarGrid() {
        grid.setAriaLabel("Agrupaciones catalogadas de la edición");
        grid.setEmptyStateText("No hay agrupaciones en el archivo de esta edición.");

        grid.addColumn(Agrupacion::getNombre).setHeader("Agrupación").setAutoWidth(true);
        grid.addColumn(a -> a.getCategoria().getEtiqueta()).setHeader("Categoría").setAutoWidth(true);
        grid.addColumn(a -> a.getModalidad().getEtiqueta()).setHeader("Modalidad").setAutoWidth(true);
        grid.addColumn(a -> a.getPremio() != null ? a.getPremio().getEtiqueta() : "—").setHeader("Premio").setAutoWidth(true);
        grid.addComponentColumn(a -> new HorizontalLayout(
                crearAccion("Premio", VaadinIcon.TROPHY, "Asignar el premio de " + a.getNombre(), () -> abrirDialogoPremio(a)),
                crearAccion("Personas", VaadinIcon.USERS, "Gestionar autores y componentes de " + a.getNombre(),
                        () -> DialogoParticipantes.abrir(agrupacionService, a, () -> { })),
                crearAccion("Repertorio", VaadinIcon.MUSIC, "Gestionar el repertorio de " + a.getNombre(),
                        () -> abrirDialogoRepertorio(a))
        )).setHeader("Acciones").setAutoWidth(true).setFlexGrow(0);
    }

    private Button crearAccion(String texto, VaadinIcon icono, String descripcion, Runnable accion) {
        Button boton = new Button(texto, icono.create(), e -> accion.run());
        boton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        boton.setAriaLabel(descripcion);
        boton.setTooltipText(descripcion);
        return boton;
    }

    private void abrirDialogoAlta() {
        Edicion edicion = selectorEdicion.getValue();
        if (edicion == null) {
            avisarError("Selecciona primero una edición finalizada");
            return;
        }
        TextField nombre = new TextField("Nombre de la agrupación");
        nombre.setMaxLength(150);
        nombre.setRequiredIndicatorVisible(true);
        nombre.setWidthFull();
        TextField localidad = new TextField("Localidad");
        localidad.setMaxLength(100);
        localidad.setRequiredIndicatorVisible(true);
        localidad.setWidthFull();
        ComboBox<Categoria> categoria = new ComboBox<>("Categoría", Categoria.values());
        categoria.setItemLabelGenerator(Categoria::getEtiqueta);
        categoria.setValue(Categoria.ADULTOS);
        categoria.setRequiredIndicatorVisible(true);
        ComboBox<Modalidad> modalidad = new ComboBox<>("Modalidad", Modalidad.values());
        modalidad.setItemLabelGenerator(Modalidad::getEtiqueta);
        modalidad.setRequiredIndicatorVisible(true);

        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Añadir al archivo · " + edicion.getNombre());
        dialog.add(new VerticalLayout(nombre, localidad, categoria, modalidad));
        dialog.getFooter().add(new Button("Cancelar", e -> dialog.close()), crearGuardar(() -> {
            archivoService.catalogar(edicion.getId(), nombre.getValue(), localidad.getValue(),
                    categoria.getValue(), modalidad.getValue());
            dialog.close();
        }, "Agrupación añadida al archivo"));
        dialog.open();
    }

    private void abrirDialogoPremio(Agrupacion agrupacion) {
        ComboBox<Premio> premio = new ComboBox<>("Premio", Premio.values());
        premio.setItemLabelGenerator(Premio::getEtiqueta);
        premio.setPlaceholder("Sin premio");
        premio.setClearButtonVisible(true);
        premio.setValue(agrupacion.getPremio());

        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Premio · " + agrupacion.getNombre());
        dialog.add(new VerticalLayout(premio));
        dialog.getFooter().add(new Button("Cancelar", e -> dialog.close()), crearGuardar(() -> {
            archivoService.asignarPremio(agrupacion.getId(), premio.getValue());
            dialog.close();
        }, "Premio actualizado"));
        dialog.open();
    }

    private void abrirDialogoRepertorio(Agrupacion agrupacion) {
        Grid<MaterialHistorico> materiales = new Grid<>(MaterialHistorico.class, false);
        materiales.setAriaLabel("Repertorio de " + agrupacion.getNombre());
        materiales.setEmptyStateText("Todavía no hay repertorio catalogado.");
        materiales.setAllRowsVisible(true);
        Runnable refrescar = () -> materiales.setItems(archivoService.listarMateriales(agrupacion.getId()));
        materiales.addColumn(m -> m.getTipo().getEtiqueta()).setHeader("Tipo").setAutoWidth(true);
        materiales.addColumn(MaterialHistorico::getTitulo).setHeader("Título").setAutoWidth(true);
        materiales.addColumn(m -> m.getEnlace() != null ? m.getEnlace() : "Texto").setHeader("Contenido");
        materiales.addComponentColumn(m -> {
            Button quitar = crearAccion("Quitar", VaadinIcon.TRASH, "Quitar " + m.getTitulo() + " del repertorio",
                    () -> ejecutar(() -> {
                        archivoService.eliminarMaterial(m.getId());
                        refrescar.run();
                    }, "Material eliminado"));
            quitar.addThemeVariants(ButtonVariant.LUMO_ERROR);
            return quitar;
        }).setHeader("Acción").setAutoWidth(true).setFlexGrow(0);

        ComboBox<TipoMaterial> tipo = new ComboBox<>("Tipo", TipoMaterial.values());
        tipo.setItemLabelGenerator(TipoMaterial::getEtiqueta);
        tipo.setValue(TipoMaterial.LETRA);
        tipo.setRequiredIndicatorVisible(true);
        TextField titulo = new TextField("Título");
        titulo.setMaxLength(MaterialHistorico.MAX_TITULO);
        titulo.setRequiredIndicatorVisible(true);
        titulo.setWidthFull();
        TextArea texto = new TextArea("Texto de la letra");
        texto.setMaxLength(MaterialHistorico.MAX_TEXTO);
        texto.setMaxHeight("200px");
        texto.setWidthFull();
        TextField enlace = new TextField("Enlace externo");
        enlace.setPlaceholder("https://...");
        enlace.setHelperText("Indica el texto, un enlace o ambos");
        enlace.setMaxLength(MaterialHistorico.MAX_ENLACE);
        enlace.setWidthFull();
        Button agregar = new Button("Añadir al repertorio", e -> ejecutar(() -> {
            archivoService.agregarMaterial(agrupacion.getId(), tipo.getValue(), titulo.getValue(),
                    texto.getValue(), enlace.getValue());
            titulo.clear();
            texto.clear();
            enlace.clear();
            refrescar.run();
        }, "Material añadido"));
        agregar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Dialog dialog = new Dialog();
        dialog.setWidth("800px");
        dialog.setHeaderTitle("Repertorio · " + agrupacion.getNombre());
        dialog.add(new VerticalLayout(tipo, titulo, texto, enlace, agregar, materiales));
        dialog.getFooter().add(new Button("Cerrar", e -> dialog.close()));
        refrescar.run();
        dialog.open();
    }

    private Button crearGuardar(Runnable accion, String mensajeExito) {
        Button guardar = new Button("Guardar", e -> ejecutar(() -> {
            accion.run();
            refrescarGrid();
        }, mensajeExito));
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        return guardar;
    }

    private void ejecutar(Runnable accion, String mensajeExito) {
        try {
            accion.run();
            Notification.show(mensajeExito).addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        } catch (OptimisticLockingFailureException ex) {
            refrescarGrid();
            avisarError("Otra persona ha modificado la agrupación. Inténtalo de nuevo.");
        } catch (IllegalStateException ex) {
            avisarError(ex.getMessage());
        }
    }

    private void avisarError(String mensaje) {
        Notification.show(mensaje).addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    private void refrescarGrid() {
        if (selectorEdicion.getValue() == null) {
            grid.setItems();
            return;
        }
        grid.setItems(archivoService.listarCatalogables(selectorEdicion.getValue()));
    }
}
