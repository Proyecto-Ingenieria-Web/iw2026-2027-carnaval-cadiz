package es.uca.iw.service;

import es.uca.iw.domain.*;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Criterios de búsqueda del archivo histórico. Los nulos o vacíos no filtran.
 *
 * @param texto   parte del nombre de la agrupación o de su peña
 * @param persona parte del nombre y apellidos de un autor o componente
 */
public record FiltroArchivo(String texto, String persona, Edicion edicion,
                            Categoria categoria, Modalidad modalidad, Premio premio) {

    public static final FiltroArchivo SIN_FILTRO = new FiltroArchivo(null, null, null, null, null, null);

    /** Siempre se limita a las agrupaciones admitidas de ediciones finalizadas. */
    Specification<Agrupacion> especificacion() {
        return (raiz, consulta, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            condiciones.add(cb.equal(raiz.get("edicion").get("estado"), EstadoEdicion.FINALIZADA));
            condiciones.add(cb.equal(raiz.get("estado"), EstadoInscripcion.ADMITIDA));
            if (edicion != null) {
                condiciones.add(cb.equal(raiz.get("edicion"), edicion));
            }
            if (categoria != null) {
                condiciones.add(cb.equal(raiz.get("categoria"), categoria));
            }
            if (modalidad != null) {
                condiciones.add(cb.equal(raiz.get("modalidad"), modalidad));
            }
            if (premio != null) {
                condiciones.add(cb.equal(raiz.get("premio"), premio));
            }
            if (texto != null && !texto.isBlank()) {
                condiciones.add(cb.or(
                        contiene(cb, raiz.get("nombre"), texto),
                        contiene(cb, raiz.join("pena", JoinType.LEFT).get("nombre"), texto)));
            }
            if (persona != null && !persona.isBlank()) {
                Subquery<Long> participantes = consulta.subquery(Long.class);
                Root<Participante> participante = participantes.from(Participante.class);
                Expression<String> nombreCompleto = cb.concat(
                        cb.concat(participante.get("nombre"), " "), participante.get("apellidos"));
                participantes.select(participante.get("id")).where(
                        cb.equal(participante.get("agrupacion"), raiz),
                        contiene(cb, nombreCompleto, persona));
                condiciones.add(cb.exists(participantes));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }

    private static Predicate contiene(CriteriaBuilder cb, Expression<String> campo, String valor) {
        // Los comodines que escriba el usuario se buscan como texto normal
        String literal = valor.trim().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return cb.like(cb.lower(campo), "%" + literal + "%", '!');
    }
}
