package pe.sanjuandedios.clinica.config;

import org.hibernate.dialect.PostgreSQLDialect;
import org.hibernate.dialect.PostgreSQLSqlAstTranslator;
import org.hibernate.dialect.pagination.LimitHandler;
import org.hibernate.dialect.pagination.LimitOffsetLimitHandler;
import org.hibernate.engine.jdbc.dialect.spi.DialectResolutionInfo;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.sql.ast.SqlAstTranslator;
import org.hibernate.sql.ast.SqlAstTranslatorFactory;
import org.hibernate.sql.ast.spi.StandardSqlAstTranslatorFactory;
import org.hibernate.sql.ast.tree.Statement;
import org.hibernate.sql.ast.tree.select.QueryPart;
import org.hibernate.sql.exec.spi.JdbcOperation;

/**
 * Dialecto de PostgreSQL que pagina con {@code LIMIT ? OFFSET ?}.
 *
 * <p>Hibernate 6 usa por defecto {@code OFFSET ? ROWS FETCH FIRST ? ROWS ONLY}, y PostgreSQL anterior a la 10 no admite
 * un parámetro en esa cláusula (solo un número literal): la BD de la clínica es 9.1 y fallaban todas las consultas con
 * {@code existsBy…}, {@code findFirst…} o paginación. {@code LIMIT ? OFFSET ?} lo aceptan todas las versiones.
 */
public class PostgreSQLLimitOffsetDialect extends PostgreSQLDialect {

    /** Hibernate lo usa cuando no puede consultar la versión del servidor. */
    public PostgreSQLLimitOffsetDialect() {
        super();
    }

    /** Hibernate lo usa al conectarse: así conoce la versión real del servidor (9.1 en la clínica). */
    public PostgreSQLLimitOffsetDialect(DialectResolutionInfo info) {
        super(info);
    }

    /** Consultas HQL y Criteria (las de Spring Data). */
    @Override
    public SqlAstTranslatorFactory getSqlAstTranslatorFactory() {
        return new StandardSqlAstTranslatorFactory() {
            @Override
            protected <T extends JdbcOperation> SqlAstTranslator<T> buildTranslator(
                    SessionFactoryImplementor sessionFactory, Statement statement) {
                return new PostgreSQLSqlAstTranslator<>(sessionFactory, statement) {
                    @Override
                    public void visitOffsetFetchClause(QueryPart queryPart) {
                        if (!isRowNumberingCurrentQueryPart()) {
                            renderLimitOffsetClause(queryPart);
                        }
                    }
                };
            }
        };
    }

    /** Consultas nativas con límite. */
    @Override
    public LimitHandler getLimitHandler() {
        return LimitOffsetLimitHandler.INSTANCE;
    }
}
