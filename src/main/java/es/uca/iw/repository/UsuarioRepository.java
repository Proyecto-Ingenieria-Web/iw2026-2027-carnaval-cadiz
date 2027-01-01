package es.uca.iw.repository;

import es.uca.iw.domain.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    List<Usuario> findAllByOrderByUsernameAsc();
    Optional<Usuario> findByUsernameIgnoreCase(String username);
}