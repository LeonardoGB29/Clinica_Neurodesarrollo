package pe.sanjuandedios.clinica.repository;

import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;
import pe.sanjuandedios.clinica.domain.Paciente;

/**
 * Criterios de búsqueda de pacientes. Mantiene los detalles de la consulta (Criteria de JPA, función
 * {@code translate} de PostgreSQL) dentro de la capa de persistencia.
 */
public final class PacienteSpecs {

    private static final String TILDES = "áéíóúüñ";
    private static final String SIN_TILDES = "aeiouun";
    private static final char ESCAPE = '\\';

    private PacienteSpecs() {}

    /** Palabras del texto buscado, en minúsculas y sin tildes (ñ → n). Vacío si no hay nada que buscar. */
    public static List<String> palabras(String texto) {
        if (texto == null) {
            return List.of();
        }
        String normalizado = Normalizer.normalize(texto.toLowerCase(Locale.ROOT).trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return Arrays.stream(normalizado.split("\\s+")).filter(p -> !p.isBlank()).toList();
    }

    /**
     * Pacientes cuyo nombre o número de historia contiene TODAS las palabras (en cualquier orden), sin distinguir
     * mayúsculas ni tildes. {@code translate()} quita las tildes en la base de datos igual que {@link #palabras}.
     */
    public static Specification<Paciente> contieneTodas(List<String> palabras) {
        return (root, query, cb) -> {
            Expression<String> nombre = cb.function("translate", String.class, cb.lower(root.get("nombres")),
                    cb.literal(TILDES), cb.literal(SIN_TILDES));
            Expression<String> historia = cb.lower(root.get("nroHistoria"));
            Predicate[] porPalabra = palabras.stream()
                    .map(palabra -> {
                        String patron = "%" + escaparComodines(palabra) + "%";
                        return cb.or(cb.like(nombre, patron, ESCAPE), cb.like(historia, patron, ESCAPE));
                    })
                    .toArray(Predicate[]::new);
            return cb.and(porPalabra);
        };
    }

    /** Evita que % y _ escritos por el usuario actúen como comodines de LIKE. */
    private static String escaparComodines(String palabra) {
        return palabra.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
