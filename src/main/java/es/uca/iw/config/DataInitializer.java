package es.uca.iw.config;

import es.uca.iw.domain.*;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.EdicionRepository;
import es.uca.iw.repository.PenaRepository;
import es.uca.iw.repository.SesionRepository;
import es.uca.iw.repository.UsuarioRepository;
import es.uca.iw.service.EdicionService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.LocalTime;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initData(UsuarioRepository usuarioRepository,
                               EdicionRepository edicionRepository,
                               EdicionService edicionService,
                               PenaRepository penaRepository,
                               AgrupacionRepository agrupacionRepository,
                               SesionRepository sesionRepository,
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
                penaRepository.save(new Pena("Peña La Perla", "Cádiz"));
            }
            if (agrupacionRepository.count() == 0) {
                Edicion coac = edicionRepository.findAll().getFirst();
                Pena pena1 = penaRepository.findAll().get(0);
                Pena pena2 = penaRepository.findAll().get(1);
                Pena pena3 = penaRepository.findAll().get(2);

                // 1. Chirigota ADMITIDA
                Agrupacion ag1 = new Agrupacion("Los del Patio", "Cádiz",
                        Categoria.ADULTOS, Modalidad.CHIRIGOTA, coac);
                ag1.setEstado(EstadoInscripcion.ADMITIDA);
                ag1.setPena(pena1);
                ag1.setOrdenActuacion(1);
                ag1.addParticipante(new Participante("Carlos Ruiz Díaz", "23456789B", RolParticipante.DIRECTOR));
                ag1.addParticipante(new Participante("Antonio Martín Soto", "34567890C", RolParticipante.COMPONENTE));
                ag1.addParticipante(new Participante("Luis García Vela", "45678901D", RolParticipante.COMPONENTE));
                ag1.addParticipante(new Participante("Miguel Ángel Torres", "56789012E", RolParticipante.COMPONENTE));
                agrupacionRepository.save(ag1);

                // 2. Comparsa ADMITIDA
                Agrupacion ag2 = new Agrupacion("La Bahía Canta", "San Fernando",
                        Categoria.ADULTOS, Modalidad.COMPARSA, coac);
                ag2.setEstado(EstadoInscripcion.ADMITIDA);
                ag2.setPena(pena2);
                ag2.setOrdenActuacion(1);
                ag2.addParticipante(new Participante("Javier López Cano", "78901234G", RolParticipante.DIRECTOR));
                ag2.addParticipante(new Participante("Sofía Herrera Gil", "89012345H", RolParticipante.COMPONENTE));
                ag2.addParticipante(new Participante("David Sánchez Mora", "90123456J", RolParticipante.COMPONENTE));
                agrupacionRepository.save(ag2);

                // 3. Chirigota ADMITIDA
                Agrupacion ag3 = new Agrupacion("Al Compás de la Caleta", "Cádiz",
                        Categoria.ADULTOS, Modalidad.CHIRIGOTA, coac);
                ag3.setEstado(EstadoInscripcion.ADMITIDA);
                ag3.setPena(pena3);
                ag3.setOrdenActuacion(2);
                ag3.addParticipante(new Participante("Manuel Jiménez Paz", "22334455L", RolParticipante.DIRECTOR));
                ag3.addParticipante(new Participante("Raúl Ortega León", "33445566M", RolParticipante.COMPONENTE));
                agrupacionRepository.save(ag3);

                // 4. Coro ADMITIDO
                Agrupacion ag4 = new Agrupacion("Voces del Sur", "Chiclana de la Frontera",
                        Categoria.ADULTOS, Modalidad.CORO, coac);
                ag4.setEstado(EstadoInscripcion.ADMITIDA);
                ag4.setPena(pena1);
                ag4.setOrdenActuacion(1);
                ag4.addParticipante(new Participante("Rafael Navarro Marín", "55667788P", RolParticipante.DIRECTOR));
                ag4.addParticipante(new Participante("Marta Castillo Peña", "66778899Q", RolParticipante.COMPONENTE));
                agrupacionRepository.save(ag4);

                // 5. Chirigota en BORRADOR
                Agrupacion ag5 = new Agrupacion("Los del Fondo", "El Puerto de Santa María",
                        Categoria.ADULTOS, Modalidad.CHIRIGOTA, coac);
                ag5.setEstado(EstadoInscripcion.BORRADOR);
                ag5.addParticipante(new Participante("Diego Serrano Ramos", "77889900R", RolParticipante.DIRECTOR));
                agrupacionRepository.save(ag5);

                // Sesiones de ejemplo
                if (sesionRepository.count() == 0) {
                    Fase preliminares = edicionService.listarFases(coac, Categoria.ADULTOS).stream()
                            .findFirst()
                            .orElse(null);

                    Sesion sesion1 = new Sesion(
                            "Preliminares - Sesión 1",
                            LocalDate.of(2027, 1, 20),
                            LocalTime.of(20, 0),
                            coac,
                            preliminares
                    );
                    sesion1.getAgrupaciones().add(ag1);
                    sesion1.getAgrupaciones().add(ag2);
                    sesion1.getAgrupaciones().add(ag4);
                    sesionRepository.save(sesion1);

                    Sesion sesion2 = new Sesion(
                            "Preliminares - Sesión 2",
                            LocalDate.of(2027, 1, 21),
                            LocalTime.of(20, 0),
                            coac,
                            preliminares
                    );
                    sesion2.getAgrupaciones().add(ag3);
                    sesionRepository.save(sesion2);
                }
            }
        };
    }
}