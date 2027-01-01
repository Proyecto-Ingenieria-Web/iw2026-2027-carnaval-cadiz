package es.uca.iw.service;

import es.uca.iw.domain.RolUsuario;
import es.uca.iw.domain.Usuario;
import es.uca.iw.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/** Gestión de cuentas. Salvo el cambio de la propia contraseña, todo está reservado al Administrador. */
@Service
@Transactional(readOnly = true)
public class UsuarioService {

    public static final int MIN_CLAVE = 10;
    // BCrypt no admite contraseñas de más de 72 bytes
    private static final int MAX_BYTES_CLAVE = 72;
    private static final String PATRON_USERNAME = "[A-Za-z0-9._-]{3,60}";
    private static final Logger LOG = LoggerFactory.getLogger(UsuarioService.class);

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioActual usuarioActual;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          PasswordEncoder passwordEncoder,
                          UsuarioActual usuarioActual) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.usuarioActual = usuarioActual;
    }

    public List<DatosUsuario> listar() {
        exigirAdministrador();
        return usuarioRepository.findAllByOrderByUsernameAsc().stream().map(DatosUsuario::de).toList();
    }

    @Transactional
    public void crear(String username, String nombreCompleto, RolUsuario rol, String clave) {
        exigirAdministrador();
        if (username == null || !username.matches(PATRON_USERNAME)) {
            throw new IllegalStateException(
                    "El usuario debe tener entre 3 y 60 caracteres: letras sin tilde, números, punto, guion o guion bajo.");
        }
        if (usuarioRepository.findByUsernameIgnoreCase(username).isPresent()) {
            throw new IllegalStateException("Ya existe una cuenta con ese usuario.");
        }
        validarDatos(nombreCompleto, rol);
        validarClave(clave);
        usuarioRepository.save(new Usuario(username, passwordEncoder.encode(clave), nombreCompleto.trim(), rol));
        registrar("usuario_creado", username);
    }

    @Transactional
    public void actualizar(Long id, Long version, String nombreCompleto, RolUsuario rol) {
        exigirAdministrador();
        Usuario usuario = buscar(id);
        if (!Objects.equals(version, usuario.getVersion())) {
            throw new OptimisticLockingFailureException("La cuenta ha cambiado desde que se abrió.");
        }
        validarDatos(nombreCompleto, rol);
        if (esPropia(usuario) && rol != RolUsuario.ADMINISTRADOR) {
            throw new IllegalStateException("No puedes quitarte a ti mismo el rol de Administrador.");
        }
        usuario.setNombreCompleto(nombreCompleto.trim());
        usuario.setRol(rol);
        registrar("usuario_modificado", usuario.getUsername());
    }

    /** Las cuentas se desactivan, no se borran, para conservar las inscripciones y notas asociadas. */
    @Transactional
    public void cambiarActivo(Long id, boolean activo) {
        exigirAdministrador();
        Usuario usuario = buscar(id);
        if (!activo && esPropia(usuario)) {
            throw new IllegalStateException("No puedes desactivar tu propia cuenta.");
        }
        usuario.setActivo(activo);
        registrar(activo ? "usuario_activado" : "usuario_desactivado", usuario.getUsername());
    }

    @Transactional
    public void restablecerClave(Long id, String nueva) {
        exigirAdministrador();
        validarClave(nueva);
        Usuario usuario = buscar(id);
        usuario.setPasswordHash(passwordEncoder.encode(nueva));
        registrar("clave_restablecida", usuario.getUsername());
    }

    @Transactional
    public void cambiarMiClave(String actual, String nueva) {
        Usuario usuario = usuarioActual.username()
                .flatMap(usuarioRepository::findByUsernameIgnoreCase)
                .orElseThrow(() -> new IllegalStateException("Debes iniciar sesión."));
        if (actual == null || !passwordEncoder.matches(actual, usuario.getPasswordHash())) {
            throw new IllegalStateException("La contraseña actual no es correcta.");
        }
        validarClave(nueva);
        usuario.setPasswordHash(passwordEncoder.encode(nueva));
        registrar("clave_cambiada", usuario.getUsername());
    }

    private void exigirAdministrador() {
        if (!usuarioActual.tieneRol(RolUsuario.ADMINISTRADOR)) {
            LOG.warn("event=acceso_denegado usuario={} recurso=usuarios", usuarioActual.username().orElse("anónimo"));
            throw new IllegalStateException("Solo el Administrador puede gestionar las cuentas.");
        }
    }

    private boolean esPropia(Usuario usuario) {
        return usuarioActual.username().filter(usuario.getUsername()::equalsIgnoreCase).isPresent();
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Cuenta no encontrada."));
    }

    private void validarDatos(String nombreCompleto, RolUsuario rol) {
        if (nombreCompleto == null || nombreCompleto.isBlank() || nombreCompleto.length() > 120 || rol == null) {
            throw new IllegalStateException("El nombre (máximo 120 caracteres) y el rol son obligatorios.");
        }
    }

    private void validarClave(String clave) {
        if (clave == null || clave.isBlank() || clave.length() < MIN_CLAVE) {
            throw new IllegalStateException("La contraseña debe tener al menos " + MIN_CLAVE + " caracteres.");
        }
        if (clave.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES_CLAVE) {
            throw new IllegalStateException("La contraseña es demasiado larga.");
        }
    }

    private void registrar(String evento, String cuenta) {
        LOG.info("event={} usuario={} cuenta={}", evento, usuarioActual.username().orElse(""), cuenta);
    }

    /** Datos de una cuenta sin el hash de la contraseña. */
    public record DatosUsuario(Long id, Long version, String username, String nombreCompleto,
                               RolUsuario rol, boolean activo) {
        private static DatosUsuario de(Usuario u) {
            return new DatosUsuario(u.getId(), u.getVersion(), u.getUsername(), u.getNombreCompleto(),
                    u.getRol(), u.isActivo());
        }
    }
}
