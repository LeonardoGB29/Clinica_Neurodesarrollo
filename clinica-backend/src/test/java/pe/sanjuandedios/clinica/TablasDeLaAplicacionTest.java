package pe.sanjuandedios.clinica;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.sanjuandedios.clinica.config.TablasSoloModoLocal;

/**
 * La regla de la aplicación: las únicas tablas que usa son {@code sch_clinica.tbl_*} (las de la clínica, que ya existen
 * y solo se leen; su DDL está en {@code docs/sch_clinica_esquema.sql}) y {@code tea_*} (las del módulo, que crea
 * {@code docs/tea_clinica_esquema.sql}). No necesita Docker.
 */
@DisplayName("Tablas de la aplicación: sch_clinica.tbl_* y tea_*")
class TablasDeLaAplicacionTest {

    private static final Path FUENTES = Path.of("src/main/java");
    private static final Pattern CREATE_TABLE = Pattern.compile("(?m)^CREATE TABLE\\s+([\\w.]+)");

    @Test
    void todaTablaDeLaClinicaQueLaApiLeeExisteEnElDdlDeLaClinica() throws IOException {
        Set<String> leidas = new TreeSet<>();
        for (String fuente : fuentesJava("clinicadb")) {
            Matcher m = Pattern.compile("sch_clinica\\.(tbl_\\w+)").matcher(fuente);
            while (m.find()) {
                leidas.add(m.group(1));
            }
        }
        Set<String> existentes = tablasCreadasPor("docs/sch_clinica_esquema.sql").stream()
                .map(t -> t.replace("sch_clinica.", "")).collect(Collectors.toCollection(TreeSet::new));

        assertThat(leidas).isNotEmpty().isSubsetOf(existentes);
        assertThat(existentes).allMatch(t -> t.startsWith("tbl_"));
    }

    @Test
    void laApiNoEscribeNiModificaTablasDeLaClinica() throws IOException {
        // Solo SELECT: ninguna sentencia de escritura menciona sch_clinica en el código de acceso a la clínica.
        Pattern escritura = Pattern.compile("(?is)\\b(INSERT\\s+INTO|UPDATE|DELETE\\s+FROM|TRUNCATE|ALTER\\s+TABLE|DROP\\s+TABLE)\\s+sch_clinica\\.");
        for (String fuente : fuentesJava("clinicadb")) {
            assertThat(escritura.matcher(fuente).find()).isFalse();
        }
    }

    @Test
    void todaEntidadDelModuloEstaEnUnaTablaTea() throws IOException {
        Pattern entidad = Pattern.compile("(?m)^@Entity\\b");
        Pattern tabla = Pattern.compile("@Table\\(\\s*name\\s*=\\s*\"(\\w+)\"");
        List<String> entidades = new java.util.ArrayList<>();
        try (Stream<Path> archivos = Files.walk(FUENTES)) {
            for (Path archivo : archivos.filter(a -> a.toString().endsWith(".java")).toList()) {
                String fuente = Files.readString(archivo);
                if (entidad.matcher(fuente).find()) {
                    Matcher m = tabla.matcher(fuente);
                    assertThat(m.find()).as("%s declara @Entity sin @Table(name = ...)", archivo.getFileName()).isTrue();
                    assertThat(m.group(1)).as("tabla de %s", archivo.getFileName()).startsWith("tea_");
                    entidades.add(m.group(1));
                }
            }
        }

        List<String> deLaClinica = entidades.stream().filter(t -> !TablasSoloModoLocal.TABLAS.contains(t)).toList();
        assertThat(tablasCreadasPor("docs/tea_clinica_esquema.sql")).containsAll(deLaClinica)
                .as("tablas que solo usa el modo local").doesNotContainAnyElementsOf(TablasSoloModoLocal.TABLAS);
    }

    @Test
    void elScriptDelModuloCreaSoloTablasTeaEnTeaClinica() throws IOException {
        List<String> tablas = tablasCreadasPor("docs/tea_clinica_esquema.sql");
        String script = Files.readString(Path.of("docs/tea_clinica_esquema.sql"));

        assertThat(tablas).hasSize(13).allMatch(t -> t.startsWith("tea_"));
        String sentencias = script.lines().filter(l -> !l.trim().startsWith("--")).collect(Collectors.joining("\n"));
        assertThat(sentencias).contains("SET LOCAL search_path TO tea_clinica;");
        assertThat(sentencias).doesNotContain("sch_clinica").doesNotContainIgnoringCase("DROP ");
    }

    private static List<String> tablasCreadasPor(String script) throws IOException {
        Matcher m = CREATE_TABLE.matcher(Files.readString(Path.of(script)));
        List<String> tablas = new java.util.ArrayList<>();
        while (m.find()) {
            tablas.add(m.group(1));
        }
        return tablas;
    }

    private static List<String> fuentesJava(String paquete) throws IOException {
        List<String> fuentes = new java.util.ArrayList<>();
        try (Stream<Path> archivos = Files.walk(FUENTES)) {
            for (Path archivo : archivos.filter(a -> a.toString().endsWith(".java")).toList()) {
                if (archivo.getParent().getFileName().toString().equals(paquete)) {
                    fuentes.add(Files.readString(archivo));
                }
            }
        }
        return fuentes;
    }
}
