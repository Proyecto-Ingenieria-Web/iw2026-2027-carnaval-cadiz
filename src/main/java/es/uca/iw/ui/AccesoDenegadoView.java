package es.uca.iw.ui;

import com.vaadin.flow.component.html.H2;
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
        add(
                new H2("Acceso denegado"),
                new Paragraph("No tienes permisos para acceder a esta sección. Redirigiendo al portal público...")
        );
    }

    @Override
    public int setErrorParameter(BeforeEnterEvent event,
                                 ErrorParameter<AccessDeniedException> parameter) {
        event.forwardTo(PortalPublicoView.class);
        return HttpServletResponse.SC_FORBIDDEN;
    }
}