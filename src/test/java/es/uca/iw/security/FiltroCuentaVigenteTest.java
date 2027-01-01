package es.uca.iw.security;

import es.uca.iw.domain.RolUsuario;
import es.uca.iw.domain.Usuario;
import es.uca.iw.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FiltroCuentaVigenteTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void mantieneLaSesionDeUnaCuentaVigente() throws Exception {
        assertThat(sesionRevocada(cuenta(RolUsuario.JURADO, true))).isFalse();
    }

    @Test
    void cierraLaSesionDeUnaCuentaDesactivada() throws Exception {
        assertThat(sesionRevocada(cuenta(RolUsuario.JURADO, false))).isTrue();
    }

    @Test
    void cierraLaSesionSiHaCambiadoElRol() throws Exception {
        assertThat(sesionRevocada(cuenta(RolUsuario.REPRESENTANTE, true))).isTrue();
    }

    private Usuario cuenta(RolUsuario rol, boolean activa) {
        Usuario usuario = new Usuario("jurado", "hash", "Jurado", rol);
        usuario.setActivo(activa);
        return usuario;
    }

    private boolean sesionRevocada(Usuario guardado) throws Exception {
        when(usuarioRepository.findByUsernameIgnoreCase("jurado")).thenReturn(Optional.of(guardado));
        UserDetails enSesion = User.withUsername("jurado").password("hash").roles("JURADO").build();
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(enSesion, null, enSesion.getAuthorities()));
        MockHttpServletRequest peticion = new MockHttpServletRequest();
        MockHttpSession sesion = new MockHttpSession();
        peticion.setSession(sesion);

        new FiltroCuentaVigente(usuarioRepository)
                .doFilter(peticion, new MockHttpServletResponse(), new MockFilterChain());

        boolean sinUsuario = SecurityContextHolder.getContext().getAuthentication() == null;
        assertThat(sesion.isInvalid()).isEqualTo(sinUsuario);
        return sinUsuario;
    }
}
