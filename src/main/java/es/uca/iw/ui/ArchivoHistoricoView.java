package es.uca.iw.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import es.uca.iw.domain.*;
import es.uca.iw.service.ArchivoService;
import es.uca.iw.service.FiltroArchivo;

@Route(value = "archivo", layout = MainLayout.class)
@PageTitle("Archivo Histórico | COAC")
@AnonymousAllowed
public class ArchivoHistoricoView extends VerticalLayout {

    private final ArchivoService archivoService;
    private final TextField texto = new TextField("Agrupación o peña");
    private final TextField persona = new TextField("Autor o componente");
    private final ComboBox<Edicion> edicion = new ComboBox<>("Edición");
    private final ComboBox<Categoria> categoria = new ComboBox<>("Categoría", Categoria.values());
    private final ComboBox<Modalidad> modalidad = new ComboBox<>("Modalidad", Modalidad.values());
    private final ComboBox<Premio> premio = new ComboBox<>("Premio", Premio.values());
    private final Grid<Agrupacion> grid = new Grid<>(Agrupacion.class, false);
    private final Paragraph resultado = new Paragraph();
    private FiltroArchivo filtro = FiltroArchivo.SIN_FILTRO;

    public ArchivoHistoricoView(ArchivoService archivoService) {
        this.archivoService = archivoService;
        setSizeFull();

        resultado.getElement().setAttribute("role", "status");
        resultado.getElement().setAttribute("aria-live", "polite");

        add(new H2("Archivo Histórico del Carnaval"),
                new Paragraph("Consulta las agrupaciones, autorías, premios y repertorio de las ediciones finalizadas."),
                crearFiltros(), resultado, grid);
        configurarGrid();
        actualizarContador();
    }

    private FlexLayout crearFiltros() {
        edicion.setItems(archivoService.listarEdiciones());
        edicion.setItemLabelGenerator(Edicion::getNombre);
        categoria.setItemLabelGenerator(Categoria::getEtiqueta);
        modalidad.setItemLabelGenerator(Modalidad::getEtiqueta);
        premio.setItemLabelGenerator(Premio::getEtiqueta);

        for (TextField campo : new TextField[]{texto, persona}) {
            campo.setClearButtonVisible(true);
            campo.setValueChangeMode(ValueChangeMode.LAZY);
            campo.addValueChangeListener(e -> aplicarFiltro());
        }
        for (ComboBox<?> campo : new ComboBox<?>[]{edicion, categoria, modalidad, premio}) {
            campo.setPlaceholder("Cualquiera");
            campo.setClearButtonVisible(true);
            campo.addValueChangeListener(e -> aplicarFiltro());
        }

        Button limpiar = new Button("Limpiar filtros", VaadinIcon.CLOSE_SMALL.create(), e -> {
            texto.clear();
            persona.clear();
            edicion.clear();
            categoria.clear();
            modalidad.clear();
            premio.clear();
        });
        limpiar.setTooltipText("Mostrar todo el archivo");

        FlexLayout barra = new FlexLayout(texto, persona, edicion, categoria, modalidad, premio, limpiar);
        barra.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        barra.getStyle().set("gap", "var(--lumo-space-m)");
        barra.setAlignItems(Alignment.BASELINE);
        barra.setWidthFull();
        return barra;
    }

    private void configurarGrid() {
        grid.setAriaLabel("Agrupaciones del archivo histórico");
        grid.setEmptyStateText("No hay agrupaciones que coincidan con la búsqueda.");

        grid.addColumn(a -> a.getEdicion().getAnio()).setHeader("Año").setWidth("90px").setFlexGrow(0);
        grid.addColumn(Agrupacion::getNombre).setHeader("Agrupación").setAutoWidth(true);
        grid.addColumn(a -> a.getCategoria().getEtiqueta()).setHeader("Categoría").setAutoWidth(true);
        grid.addColumn(a -> a.getModalidad().getEtiqueta()).setHeader("Modalidad").setAutoWidth(true);
        grid.addColumn(a -> a.getPremio() != null ? a.getPremio().getEtiqueta() : "—").setHeader("Premio").setAutoWidth(true);
        grid.addColumn(a -> a.getPena() != null ? a.getPena().getNombre() : "—").setHeader("Peña").setAutoWidth(true);
        grid.addComponentColumn(a -> {
            RouterLink enlace = new RouterLink("Ver ficha", FichaHistoricaView.class, a.getId());
            enlace.getElement().setAttribute("aria-label", "Ver la ficha de " + a.getNombre());
            return enlace;
        }).setHeader("Ficha").setAutoWidth(true).setFlexGrow(0);

        // Carga por páginas: solo se consultan las filas visibles
        grid.setItemsPageable(pagina -> archivoService.buscar(filtro, pagina), pagina -> archivoService.contar(filtro));
    }

    private void aplicarFiltro() {
        filtro = new FiltroArchivo(texto.getValue(), persona.getValue(), edicion.getValue(),
                categoria.getValue(), modalidad.getValue(), premio.getValue());
        grid.getDataProvider().refreshAll();
        actualizarContador();
    }

    private void actualizarContador() {
        long total = archivoService.contar(filtro);
        resultado.setText(total == 1 ? "1 agrupación encontrada." : total + " agrupaciones encontradas.");
    }
}
