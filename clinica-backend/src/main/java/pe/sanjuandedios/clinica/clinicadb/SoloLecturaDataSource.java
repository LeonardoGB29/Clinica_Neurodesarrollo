package pe.sanjuandedios.clinica.clinicadb;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.springframework.jdbc.datasource.DelegatingDataSource;

/**
 * Entrega conexiones del mismo pool pero ya dentro de una transacción de solo lectura ({@code BEGIN READ ONLY}), de modo
 * que PostgreSQL rechaza cualquier escritura hecha por ellas. Al cerrarlas las devuelve al pool en su estado normal
 * (lectura y escritura, autocommit), para que JPA y Flyway no las reciban "contaminadas".
 *
 * <p>No participa en las transacciones de Spring: aunque la petición esté dentro de una transacción de escritura de JPA,
 * la consulta a la clínica usa su propia conexión (por eso el pool debe tener holgura).
 */
final class SoloLecturaDataSource extends DelegatingDataSource {

    SoloLecturaDataSource(DataSource destino) {
        super(destino);
    }

    @Override
    public Connection getConnection() throws SQLException {
        return soloLectura(super.getConnection());
    }

    @Override
    public Connection getConnection(String usuario, String clave) throws SQLException {
        return soloLectura(super.getConnection(usuario, clave));
    }

    private static Connection soloLectura(Connection real) throws SQLException {
        try {
            real.setAutoCommit(false);   // el modo de solo lectura de PostgreSQL vale por transacción
            real.setReadOnly(true);
        } catch (SQLException | RuntimeException e) {
            real.close();
            throw e;
        }
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(), new Class<?>[] {Connection.class},
                (proxy, metodo, argumentos) -> {
                    switch (metodo.getName()) {
                        case "close" -> {
                            devolverAlPool(real);
                            return null;
                        }
                        // Nadie debe volver a lectura/escritura ni a autocommit (en autocommit no rige la solo lectura).
                        case "setReadOnly", "setAutoCommit" -> {
                            return null;
                        }
                        default -> {
                            try {
                                return metodo.invoke(real, argumentos);
                            } catch (InvocationTargetException e) {
                                throw e.getCause();
                            }
                        }
                    }
                });
    }

    private static void devolverAlPool(Connection real) throws SQLException {
        try {
            if (!real.isClosed()) {
                real.rollback();            // solo se leyó: no hay nada que confirmar
                real.setReadOnly(false);
                real.setAutoCommit(true);
            }
        } catch (SQLException | RuntimeException e) {
            // Conexión rota: el pool la descartará al cerrarla.
        } finally {
            real.close();
        }
    }
}
