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
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.spring.security.AuthenticationContext;
import com.vaadin.flow.theme.lumo.LumoUtility;
import org.springframework.security.core.userdetails.UserDetails;

@AnonymousAllowed
public class MainLayout extends AppLayout {

    private final AuthenticationContext authenticationContext;

    public MainLayout(AuthenticationContext authenticationContext) {
        this.authenticationContext = authenticationContext;

        DrawerToggle toggle = new DrawerToggle();
        toggle.setAriaLabel("Alternar menú de navegación");
        toggle.setTooltipText("Mostrar u ocultar menú");

        H1 title = new H1("COAC · Gestión del Concurso");
        title.addClassNames(
                LumoUtility.FontSize.LARGE,
                LumoUtility.Margin.NONE,
                LumoUtility.Overflow.HIDDEN,
                LumoUtility.TextOverflow.ELLIPSIS,
                LumoUtility.Whitespace.NOWRAP
        );

        HorizontalLayout header = new HorizontalLayout(toggle, title);
        header.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        header.expand(title);
        header.setWidthFull();
        header.addClassNames(
                LumoUtility.Padding.Vertical.NONE,
                LumoUtility.Padding.Horizontal.MEDIUM,
                LumoUtility.Gap.SMALL
        );

        if (authenticationContext.isAuthenticated()) {
            authenticationContext.getAuthenticatedUser(UserDetails.class).ifPresent(user -> {
                Span usuarioLabel = new Span("Hola, " + user.getUsername());
                usuarioLabel.addClassNames(
                        LumoUtility.FontSize.SMALL,
                        LumoUtility.TextColor.SECONDARY,
                        LumoUtility.Display.HIDDEN,
                        LumoUtility.Display.Breakpoint.Small.FLEX
                );

                Button logout = new Button("Cerrar sesión", VaadinIcon.SIGN_OUT.create(),
                        e -> authenticationContext.logout());
                logout.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
                logout.setTooltipText("Cerrar la sesión actual");
                logout.setAriaLabel("Cerrar sesión de " + user.getUsername());

                header.add(usuarioLabel, logout);
            });
        } else {
            Button login = new Button("Iniciar sesión", VaadinIcon.SIGN_IN.create(),
                    e -> getUI().ifPresent(ui -> ui.navigate("login")));
            login.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
            login.setTooltipText("Acceder con tu cuenta");
            header.add(login);
        }

        // Menú lateral accesible
        SideNav nav = new SideNav();
        nav.setLabel("Navegación principal");
        nav.addItem(new SideNavItem("Portal Público", PortalPublicoView.class, VaadinIcon.GLOBE.create()));
        nav.addItem(new SideNavItem("Calendario Sesiones", CalendarioView.class, VaadinIcon.CALENDAR_CLOCK.create()));
        nav.addItem(new SideNavItem("Clasificación", ClasificacionView.class, VaadinIcon.TROPHY.create()));
        nav.addItem(new SideNavItem("Archivo Histórico", ArchivoHistoricoView.class, VaadinIcon.ARCHIVE.create()));

        if (authenticationContext.hasRole("SECRETARIA")) {
            nav.addItem(new SideNavItem("Ediciones y Fases", EdicionesView.class, VaadinIcon.CALENDAR.create()));
            nav.addItem(new SideNavItem("Revisión Inscripciones", RevisionInscripcionesView.class, VaadinIcon.CHECK_SQUARE.create()));
            nav.addItem(new SideNavItem("Sorteo de Actuación", SorteoView.class, VaadinIcon.RANDOM.create()));
            nav.addItem(new SideNavItem("Sesiones", SesionesView.class, VaadinIcon.CLOCK.create()));
            nav.addItem(new SideNavItem("Catalogación", CatalogacionView.class, VaadinIcon.BOOK.create()));
        }
        if (authenticationContext.hasRole("REPRESENTANTE") || authenticationContext.hasRole("SECRETARIA")) {
            nav.addItem(new SideNavItem("Inscripción Agrupaciones", AgrupacionesView.class, VaadinIcon.GROUP.create()));
        }
        if (authenticationContext.hasRole("JURADO")) {
            nav.addItem(new SideNavItem("Panel del Jurado", JuradoView.class, VaadinIcon.STAR.create()));
        }

        if (authenticationContext.hasRole("ADMINISTRADOR")) {
            nav.addItem(new SideNavItem("Usuarios", UsuariosView.class, VaadinIcon.USERS.create()));
        }
        if (authenticationContext.isAuthenticated()) {
            nav.addItem(new SideNavItem("Cambiar mi contraseña", CambiarClaveView.class, VaadinIcon.KEY.create()));
        }

        Scroller scroller = new Scroller(nav);
        scroller.setClassName(LumoUtility.Padding.SMALL);

        setPrimarySection(Section.DRAWER);
        addToNavbar(true, header);
        addToDrawer(scroller);
    }
}