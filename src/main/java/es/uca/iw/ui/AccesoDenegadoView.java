package es.uca.iw.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.*;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import jakarta.servlet.http.HttpServletResponse;

@PageTitle("Acceso denegado | COAC")
@AnonymousAllowed
public class AccesoDenegadoView extends VerticalLayout
        implements HasErrorParameter<AccessDeniedException> {

    public AccesoDenegadoView() {
        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        H1 titulo = new H1("Acceso denegado");
        Paragraph mensaje = new Paragraph("No tienes permisos suficientes para ver esta sección.");

        Button irAgrupaciones = new Button("Ir a Inscripción de Agrupaciones",
                e -> getUI().ifPresent(ui -> ui.navigate(AgrupacionesView.class)));
        irAgrupaciones.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        add(titulo, mensaje, irAgrupaciones);
    }

    @Override
    public int setErrorParameter(BeforeEnterEvent event,
                                 ErrorParameter<AccessDeniedException> parameter) {
        return HttpServletResponse.SC_FORBIDDEN;
    }
}