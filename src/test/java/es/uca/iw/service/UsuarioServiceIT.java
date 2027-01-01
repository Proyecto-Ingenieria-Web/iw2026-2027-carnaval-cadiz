package es.uca.iw.service;

import es.uca.iw.domain.RolUsuario;
import es.uca.iw.domain.Usuario;
import es.uca.iw.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@WithMockUser(username = "admin", roles = "ADMINISTRADOR")
class UsuarioServiceIT {

    private final String clave = UUID.randomUUID().toString();

    @Autowired
    private UsuarioService usuarioService;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private UserDetailsService userDetailsService;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void creaCuentasConLaClaveCifradaYSinDuplicados() {
        usuarioService.crear("nuevo.jurado", "Nuevo Jurado", RolUsuario.JURADO, clave);

        Usuario creado = buscar("nuevo.jurado");
        assertThat(creado.getPasswordHash()).isNotEqualTo(clave);
        assertThat(passwordEncoder.matches(clave, creado.getPasswordHash())).isTrue();
        assertThatThrownBy(() -> usuarioService.crear("NUEVO.jurado", "Otro", RolUsuario.JURADO, clave))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Ya existe");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "ab", "con espacio", "ñandú"})
    void rechazaNombresDeUsuarioNoValidos(String username) {
        assertThatThrownBy(() -> usuarioService.crear(username, "Nombre", RolUsuario.JURADO, clave))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rechazaClavesDemasiadoCortasOLargas() {
        assertThatThrownBy(() -> usuarioService.crear("corta", "Nombre", RolUsuario.JURADO, "x".repeat(9)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> usuarioService.crear("larga", "Nombre", RolUsuario.JURADO, "x".repeat(73)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void unaCuentaDesactivadaNoPuedeAcceder() {
        usuarioService.cambiarActivo(buscar("jurado").getId(), false);

        assertThat(userDetailsService.loadUserByUsername("jurado").isEnabled()).isFalse();
    }

    @Test
    void elAdministradorNoPuedeQuedarseSinAcceso() {
        Usuario admin = buscar("admin");

        assertThatThrownBy(() -> usuarioService.cambiarActivo(admin.getId(), false))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> usuarioService.actualizar(
                admin.getId(), admin.getVersion(), "Administración", RolUsuario.JURADO))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
    void soloElAdministradorGestionaCuentas() {
        Long id = buscar("jurado").getId();

        assertThatThrownBy(usuarioService::listar).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> usuarioService.crear("intruso", "Intruso", RolUsuario.ADMINISTRADOR, clave))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> usuarioService.restablecerClave(id, clave)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @WithMockUser(username = "rep", roles = "REPRESENTANTE")
    void cadaUsuarioCambiaSuClaveConociendoLaActual() {
        Usuario rep = buscar("rep");
        rep.setPasswordHash(passwordEncoder.encode(clave));
        String nueva = UUID.randomUUID().toString();

        assertThatThrownBy(() -> usuarioService.cambiarMiClave("incorrecta", nueva))
                .isInstanceOf(IllegalStateException.class);
        usuarioService.cambiarMiClave(clave, nueva);

        assertThat(passwordEncoder.matches(nueva, rep.getPasswordHash())).isTrue();
    }

    private Usuario buscar(String username) {
        return usuarioRepository.findByUsernameIgnoreCase(username).orElseThrow();
    }
}
