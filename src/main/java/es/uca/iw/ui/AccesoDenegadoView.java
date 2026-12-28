package es.uca.iw.ui;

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
    }

    @Override
    public int setErrorParameter(BeforeEnterEvent event,
                                 ErrorParameter<AccessDeniedException> parameter) {
        event.forwardTo(PortalPublicoView.class);
        return HttpServletResponse.SC_FORBIDDEN;
    }
}