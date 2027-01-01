package es.uca.iw.config;

import es.uca.iw.domain.*;
import es.uca.iw.repository.AgrupacionRepository;
import es.uca.iw.repository.EdicionRepository;
import es.uca.iw.repository.MaterialHistoricoRepository;
import es.uca.iw.repository.PenaRepository;
import es.uca.iw.repository.SesionRepository;
import es.uca.iw.repository.UsuarioRepository;
import es.uca.iw.service.EdicionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/**
 * Crea el administrador inicial y, si {@code coac.demo.activo} es verdadero, el resto de usuarios y datos de demostración.
 * La clave inicial nunca está en el repositorio: se toma de la variable de entorno COAC_CLAVE_INICIAL.
 */
@Configuration
public class DataInitializer {

    private static final Logger LOG = LoggerFactory.getLogger(DataInitializer.class);

    private static final List<String> NOMBRES = List.of(
            "Carlos", "Antonio", "Luis", "Miguel Ángel", "Javier", "Sofía", "David", "Manuel", "Raúl", "Marta");
    private static final List<String> APELLIDOS = List.of(
            "Ruiz Díaz", "Martín Soto", "García Vela", "Torres Gil", "López Cano", "Herrera Mora", "Ortega León");

    @Bean
    CommandLineRunner initData(UsuarioRepository usuarioRepository,
                               EdicionRepository edicionRepository,
                               EdicionService edicionService,
                               PenaRepository penaRepository,
                               AgrupacionRepository agrupacionRepository,
                               SesionRepository sesionRepository,
                               MaterialHistoricoRepository materialRepository,
                               PasswordEncoder encoder,
                               @Value("${coac.clave-inicial:}") String claveInicial,
                               @Value("${coac.demo.activo:false}") boolean demoActiva) {
        return args -> {
            if (usuarioRepository.count() == 0) {
                crearUsuarios(usuarioRepository, encoder, claveInicial, demoActiva);
            }
            if (demoActiva && edicionRepository.count() == 0) {
                Edicion coac = new Edicion(2027, "COAC 2027");
                coac.setEstado(EstadoEdicion.INSCRIPCION_ABIERTA);
                coac = edicionService.guardarEdicion(coac);
                edicionService.crearFasesEstandar(coac.getId());

                Pena pena1 = penaRepository.save(new Pena("Peña La Estrella", "Cádiz"));
                Pena pena2 = penaRepository.save(new Pena("Peña El Erizo", "Cádiz"));
                Pena pena3 = penaRepository.save(new Pena("Peña La Perla", "Cádiz"));

                Usuario representante = usuarioRepository.findByUsernameIgnoreCase("rep").orElse(null);

                Agrupacion ag1 = admitida("Los del Patio", "Cádiz", Modalidad.CHIRIGOTA, coac, pena1, 1);
                ag1.setRepresentante(representante);
                Agrupacion ag2 = admitida("La Bahía Canta", "San Fernando", Modalidad.COMPARSA, coac, pena2, 1);
                Agrupacion ag3 = admitida("Al Compás de la Caleta", "Cádiz", Modalidad.CHIRIGOTA, coac, pena3, 2);
                Agrupacion ag4 = admitida("Voces del Sur", "Chiclana de la Frontera", Modalidad.CORO, coac, pena1, 1);

                Agrupacion ag5 = new Agrupacion("Los del Fondo", "El Puerto de Santa María",
                        Categoria.ADULTOS, Modalidad.CHIRIGOTA, coac);
                ag5.setRepresentante(representante);
                ag5.addParticipante(new Participante("Diego", "Serrano Ramos", RolParticipante.DIRECTOR));
                agrupacionRepository.saveAll(List.of(ag1, ag2, ag3, ag4, ag5));

                Fase clasificatorias = edicionService.listarFases(coac, Categoria.ADULTOS).getFirst();
                Sesion sesion1 = new Sesion("Clasificatorias - Sesión 1",
                        LocalDate.of(2027, 1, 20), LocalTime.of(20, 0), coac, clasificatorias);
                sesion1.getAgrupaciones().addAll(List.of(ag1, ag2, ag4));
                Sesion sesion2 = new Sesion("Clasificatorias - Sesión 2",
                        LocalDate.of(2027, 1, 21), LocalTime.of(20, 0), coac, clasificatorias);
                sesion2.getAgrupaciones().add(ag3);
                sesionRepository.saveAll(List.of(sesion1, sesion2));

                crearArchivo(edicionService, agrupacionRepository, materialRepository, pena1, pena2);
            }
        };
    }

    private void crearUsuarios(UsuarioRepository usuarioRepository, PasswordEncoder encoder,
                               String claveInicial, boolean demoActiva) {
        String clave = claveInicial;
        if (clave.isBlank()) {
            clave = UUID.randomUUID().toString();
            LOG.warn("COAC_CLAVE_INICIAL no está definida. Clave temporal de los usuarios iniciales: {}", clave);
        }
        usuarioRepository.save(new Usuario("admin", encoder.encode(clave), "Administración", RolUsuario.ADMINISTRADOR));
        if (demoActiva) {
            usuarioRepository.save(new Usuario("secretaria", encoder.encode(clave), "Secretaría COAC", RolUsuario.SECRETARIA));
            usuarioRepository.save(new Usuario("rep", encoder.encode(clave), "Representante Legal", RolUsuario.REPRESENTANTE));
            usuarioRepository.save(new Usuario("jurado", encoder.encode(clave), "Miembro del Jurado", RolUsuario.JURADO));
        }
    }

    /** Ediciones anteriores ficticias; las letras están escritas para la demostración. */
    private void crearArchivo(EdicionService edicionService, AgrupacionRepository agrupacionRepository,
                              MaterialHistoricoRepository materialRepository, Pena pena1, Pena pena2) {
        Edicion coac2026 = edicionFinalizada(edicionService, 2026);
        Edicion coac2025 = edicionFinalizada(edicionService, 2025);

        Agrupacion levante = historica("Los del Levante", Categoria.ADULTOS, Modalidad.CHIRIGOTA, coac2026, pena1, Premio.PRIMERO);
        levante.addParticipante(new Participante("Andrés", "Vega Luna", RolParticipante.AUTOR_LETRA_Y_MUSICA));
        levante.addParticipante(new Participante("Lucía", "Campos Rey", RolParticipante.DIRECTOR));
        Agrupacion marea = historica("La Marea Alta", Categoria.ADULTOS, Modalidad.COMPARSA, coac2026, pena2, Premio.SEGUNDO);
        marea.addParticipante(new Participante("Elena", "Prieto Sanz", RolParticipante.AUTOR_LETRA));
        marea.addParticipante(new Participante("Andrés", "Vega Luna", RolParticipante.AUTOR_MUSICA));
        Agrupacion grumetes = historica("Los Grumetes", Categoria.INFANTILES, Modalidad.COMPARSA, coac2026, null, Premio.PRIMERO);
        Agrupacion vecinos = historica("Los Vecinos del Quinto", Categoria.ADULTOS, Modalidad.CHIRIGOTA, coac2025, pena1, Premio.TERCERO);
        vecinos.addParticipante(new Participante("Andrés", "Vega Luna", RolParticipante.AUTOR_LETRA));
        Agrupacion coro = historica("El Coro de la Alameda", Categoria.ADULTOS, Modalidad.CORO, coac2025, null, null);
        agrupacionRepository.saveAll(List.of(levante, marea, grumetes, vecinos, coro));

        materialRepository.saveAll(List.of(
                new MaterialHistorico(levante, TipoMaterial.LETRA, "Estribillo", """
                        Sopla el levante en mi calle,
                        se me ha volado el disfraz,
                        pero el compás no lo suelto,
                        que me lo vuelve a prestar."""
                        , null),
                new MaterialHistorico(levante, TipoMaterial.VIDEO, "Búsqueda de actuaciones del COAC", null,
                        "https://www.youtube.com/results?search_query=COAC+carnaval+de+cadiz"),
                new MaterialHistorico(marea, TipoMaterial.LETRA, "Pasodoble a la bahía", """
                        Cuando sube la marea
                        viene la bahía a cantar,
                        y en cada ola que llega
                        hay un febrero de más."""
                        , null)));
    }

    private Edicion edicionFinalizada(EdicionService edicionService, int anio) {
        Edicion edicion = new Edicion(anio, "COAC " + anio);
        edicion.setEstado(EstadoEdicion.FINALIZADA);
        return edicionService.guardarEdicion(edicion);
    }

    private Agrupacion historica(String nombre, Categoria categoria, Modalidad modalidad,
                                 Edicion edicion, Pena pena, Premio premio) {
        Agrupacion agrupacion = new Agrupacion(nombre, "Cádiz", categoria, modalidad, edicion);
        agrupacion.setEstado(EstadoInscripcion.ADMITIDA);
        agrupacion.setHistorica(true);
        agrupacion.setPena(pena);
        agrupacion.setPremio(premio);
        return agrupacion;
    }

    /** Agrupación admitida con el mínimo de componentes que exige su modalidad (RN-06). */
    private Agrupacion admitida(String nombre, String localidad, Modalidad modalidad,
                                Edicion edicion, Pena pena, int orden) {
        Agrupacion agrupacion = new Agrupacion(nombre, localidad, Categoria.ADULTOS, modalidad, edicion);
        agrupacion.setEstado(EstadoInscripcion.ADMITIDA);
        agrupacion.setPena(pena);
        agrupacion.setOrdenActuacion(orden);
        for (int i = 0; i < modalidad.getMinComponentes(); i++) {
            agrupacion.addParticipante(new Participante(
                    NOMBRES.get(i % NOMBRES.size()),
                    APELLIDOS.get((i + orden + modalidad.ordinal()) % APELLIDOS.size()),
                    i == 0 ? RolParticipante.DIRECTOR : RolParticipante.COMPONENTE));
        }
        return agrupacion;
    }
}
