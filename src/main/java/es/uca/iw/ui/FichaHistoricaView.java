package es.uca.iw.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.AnchorTarget;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.NotFoundException;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import es.uca.iw.domain.MaterialHistorico;
import es.uca.iw.service.AgrupacionService.ComponentePublico;
import es.uca.iw.service.ArchivoService;
import es.uca.iw.service.ArchivoService.FichaHistorica;

/** Ficha pública con dirección propia, para poder enlazarla y compartirla. */
@Route(value = "archivo/ficha", layout = MainLayout.class)
@PageTitle("Ficha histórica | COAC")
@AnonymousAllowed
public class FichaHistoricaView extends VerticalLayout implements HasUrlParameter<Long> {

    private final ArchivoService archivoService;

    public FichaHistoricaView(ArchivoService archivoService) {
        this.archivoService = archivoService;
    }

    @Override
    public void setParameter(BeforeEvent evento, Long agrupacionId) {
        FichaHistorica ficha = archivoService.buscarFicha(agrupacionId)
                .orElseThrow(() -> new NotFoundException("La agrupación no está en el archivo histórico."));
        removeAll();
        add(new RouterLink("← Volver al archivo", ArchivoHistoricoView.class), new H2(ficha.nombre()));
        add(new Paragraph(ficha.edicion() + " · " + ficha.modalidad().getEtiqueta() + " · "
                + ficha.categoria().getEtiqueta() + " · " + ficha.localidad()));
        if (ficha.premio() != null) {
            add(new Paragraph("Premio: " + ficha.premio().getEtiqueta()));
        }
        if (ficha.pena() != null) {
            add(new Paragraph("Peña: " + ficha.pena()));
        }
        add(new H3("Autores y componentes"), crearPersonas(ficha), new H3("Repertorio"));
        if (ficha.materiales().isEmpty()) {
            add(new Paragraph("Todavía no se ha catalogado el repertorio de esta agrupación."));
        }
        ficha.materiales().forEach(m -> add(crearMaterial(m)));
    }

    private Grid<ComponentePublico> crearPersonas(FichaHistorica ficha) {
        Grid<ComponentePublico> personas = new Grid<>(ComponentePublico.class, false);
        personas.setAriaLabel("Autores y componentes de " + ficha.nombre());
        personas.setEmptyStateText("No hay autores ni componentes catalogados.");
        personas.setAllRowsVisible(true);
        personas.addColumn(ComponentePublico::nombre).setHeader("Nombre").setAutoWidth(true);
        personas.addColumn(ComponentePublico::apellidos).setHeader("Apellidos").setAutoWidth(true);
        personas.addColumn(p -> p.rol().getEtiqueta()).setHeader("Rol").setAutoWidth(true);
        personas.setItems(ficha.personas());
        return personas;
    }

    private Component crearMaterial(MaterialHistorico material) {
        VerticalLayout contenido = new VerticalLayout();
        contenido.setPadding(false);
        if (material.getTexto() != null) {
            Paragraph letra = new Paragraph(material.getTexto());
            letra.getStyle().set("white-space", "pre-line");
            contenido.add(letra);
        }
        if (material.getEnlace() != null) {
            Anchor enlace = new Anchor(material.getEnlace(), "Abrir en una pestaña nueva");
            enlace.setTarget(AnchorTarget.BLANK);
            enlace.getElement().setAttribute("rel", "noopener noreferrer");
            enlace.getElement().setAttribute("aria-label", "Abrir " + material.getTitulo() + " en una pestaña nueva");
            contenido.add(enlace);
        }
        return new Details(material.getTipo().getEtiqueta() + " · " + material.getTitulo(), contenido);
    }
}
