package es.uca.iw.service;

import es.uca.iw.domain.RolUsuario;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Acceso al usuario autenticado desde la capa de servicio. */
@Component
public class UsuarioActual {

    public Optional<String> username() {
        return autenticacion().map(Authentication::getName);
    }

    public boolean tieneRol(RolUsuario rol) {
        return autenticacion().stream()
                .flatMap(a -> a.getAuthorities().stream())
                .anyMatch(a -> ("ROLE_" + rol.name()).equals(a.getAuthority()));
    }

    private Optional<Authentication> autenticacion() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .filter(a -> a.isAuthenticated() && !(a instanceof AnonymousAuthenticationToken));
    }
}
