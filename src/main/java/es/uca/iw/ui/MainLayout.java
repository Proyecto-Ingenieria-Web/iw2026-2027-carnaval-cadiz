package es.uca.iw.ui;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.spring.security.AuthenticationContext;
import com.vaadin.flow.theme.lumo.LumoUtility;
import jakarta.annotation.security.PermitAll;
import org.springframework.security.core.userdetails.UserDetails;

@PermitAll
public class MainLayout extends AppLayout {

    private final AuthenticationContext authenticationContext;

    public MainLayout(AuthenticationContext authenticationContext) {
        this.authenticationContext = authenticationContext;

        DrawerToggle toggle = new DrawerToggle();
        H1 title = new H1("COAC · Gestión del Concurso");
        title.addClassNames(LumoUtility.FontSize.LARGE, LumoUtility.Margin.NONE);

        HorizontalLayout header = new HorizontalLayout(toggle, title);
        header.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        header.expand(title);
        header.setWidthFull();
        header.addClassNames(LumoUtility.Padding.Vertical.NONE, LumoUtility.Padding.Horizontal.MEDIUM);

        // Mostrar usuario conectado y botón de Cerrar sesión
        authenticationContext.getAuthenticatedUser(UserDetails.class).ifPresent(user -> {
            Span usuarioLabel = new Span("Hola, " + user.getUsername());
            usuarioLabel.addClassNames(LumoUtility.FontSize.SMALL, LumoUtility.TextColor.SECONDARY);

            Button logout = new Button("Cerrar sesión", VaadinIcon.SIGN_OUT.create(),
                    e -> authenticationContext.logout());
            logout.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

            header.add(usuarioLabel, logout);
        });

        // Menú lateral filtrado según el rol del usuario
        SideNav nav = new SideNav();
        if (authenticationContext.hasRole("SECRETARIA")) {
            nav.addItem(new SideNavItem("Ediciones y Fases", EdicionesView.class, VaadinIcon.CALENDAR.create()));
            nav.addItem(new SideNavItem("Revisión Inscripciones", RevisionInscripcionesView.class, VaadinIcon.CHECK_SQUARE.create()));
        }
        if (authenticationContext.hasRole("REPRESENTANTE") || authenticationContext.hasRole("SECRETARIA")) {
            nav.addItem(new SideNavItem("Inscripción Agrupaciones", AgrupacionesView.class, VaadinIcon.GROUP.create()));
        }

        addToNavbar(header);
        addToDrawer(nav);
    }
}