package pe.sanjuandedios.clinica.config;

import java.util.Set;
import org.hibernate.boot.model.relational.Namespace;
import org.hibernate.boot.model.relational.Sequence;
import org.hibernate.mapping.Table;
import org.hibernate.tool.schema.spi.SchemaFilter;
import org.hibernate.tool.schema.spi.SchemaFilterProvider;

/**
 * Con la BD de la clínica no existen {@code tea_usuario} ni {@code tea_cita}: el login sale de {@code tbl_usuario} y
 * la agenda de {@code tbl_tratamiento_sesion}. Este filtro hace que la validación del esquema de Hibernate
 * ({@code ddl-auto: validate}) no las exija en ese modo; sus entidades solo se usan en el modo local.
 */
public class TablasSoloModoLocal implements SchemaFilterProvider {

    public static final Set<String> TABLAS = Set.of("tea_usuario", "tea_cita");

    private static final SchemaFilter SIN_TABLAS_LOCALES = new SchemaFilter() {
        @Override
        public boolean includeNamespace(Namespace namespace) {
            return true;
        }

        @Override
        public boolean includeTable(Table table) {
            return !TABLAS.contains(table.getName());
        }

        @Override
        public boolean includeSequence(Sequence sequence) {
            return true;
        }
    };

    @Override
    public SchemaFilter getCreateFilter() {
        return SIN_TABLAS_LOCALES;
    }

    @Override
    public SchemaFilter getDropFilter() {
        return SIN_TABLAS_LOCALES;
    }

    @Override
    public SchemaFilter getTruncatorFilter() {
        return SIN_TABLAS_LOCALES;
    }

    @Override
    public SchemaFilter getMigrateFilter() {
        return SIN_TABLAS_LOCALES;
    }

    @Override
    public SchemaFilter getValidateFilter() {
        return SIN_TABLAS_LOCALES;
    }
}
