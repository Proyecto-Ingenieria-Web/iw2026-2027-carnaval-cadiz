package es.uca.iw.security;

import es.uca.iw.domain.Usuario;
import es.uca.iw.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Cierra la sesión de quien sigue conectado después de que se desactive su cuenta o cambie su rol.
 * Se crea en {@link SecurityConfig}, no como componente, para que solo actúe dentro de la cadena de seguridad.
 */
class FiltroCuentaVigente extends OncePerRequestFilter {

    private final UsuarioRepository usuarioRepository;

    FiltroCuentaVigente(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof UserDetails usuario
                && !sigueVigente(usuario)) {
            logger.warn("event=sesion_revocada usuario=" + usuario.getUsername());
            // Se crea aquí, y no como atributo, para que use el gestor de contexto que instala Vaadin al arrancar
            new SecurityContextLogoutHandler().logout(request, response, autenticacion);
        }
        chain.doFilter(request, response);
    }

    private boolean sigueVigente(UserDetails sesion) {
        return usuarioRepository.findByUsernameIgnoreCase(sesion.getUsername())
                .filter(Usuario::isActivo)
                .filter(u -> sesion.getAuthorities().stream()
                        .anyMatch(a -> ("ROLE_" + u.getRol().name()).equals(a.getAuthority())))
                .isPresent();
    }
}
