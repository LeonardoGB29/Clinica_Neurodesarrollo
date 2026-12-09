package pe.sanjuandedios.clinica.config;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/** El componente solo existe en el modo local ({@code app.clinica.enabled=false} o sin definir). */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
@ConditionalOnProperty(prefix = "app.clinica", name = "enabled", havingValue = "false", matchIfMissing = true)
public @interface ClinicaDeshabilitada {}
