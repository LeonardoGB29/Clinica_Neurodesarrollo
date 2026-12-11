package pe.sanjuandedios.clinica.config;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/** El componente solo existe cuando {@code app.clinica.enabled=true} (usuarios y agenda desde la BD de la clínica). */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
@ConditionalOnProperty(prefix = "app.clinica", name = "enabled", havingValue = "true")
public @interface ClinicaHabilitada {}
