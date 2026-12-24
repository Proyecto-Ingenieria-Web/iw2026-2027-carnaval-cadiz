package es.uca.iw;

import es.uca.iw.domain.*;
import es.uca.iw.repository.EdicionRepository;
import es.uca.iw.repository.PenaRepository;
import es.uca.iw.repository.UsuarioRepository;
import es.uca.iw.service.EdicionService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initData(UsuarioRepository usuarioRepository,
                               EdicionRepository edicionRepository,
                               EdicionService edicionService,
                               PenaRepository penaRepository,
                               PasswordEncoder encoder) {
        return args -> {
            if (usuarioRepository.count() == 0) {
                usuarioRepository.save(new Usuario("secretaria", encoder.encode("secretaria"), "Secretaría COAC", RolUsuario.SECRETARIA));
                usuarioRepository.save(new Usuario("rep", encoder.encode("rep"), "Representante Legal", RolUsuario.REPRESENTANTE));
                usuarioRepository.save(new Usuario("jurado", encoder.encode("jurado"), "Miembro del Jurado", RolUsuario.JURADO));
            }
            if (edicionRepository.count() == 0) {
                Edicion coac = new Edicion(2027, "COAC 2027");
                coac.setEstado(EstadoEdicion.INSCRIPCION_ABIERTA);
                coac = edicionService.guardarEdicion(coac);
                edicionService.crearFasesEstandar(coac.getId());
            }
            if (penaRepository.count() == 0) {
                penaRepository.save(new Pena("Peña La Estrella", "Cádiz"));
                penaRepository.save(new Pena("Peña El Erizo", "Cádiz"));
            }
        };
    }
}