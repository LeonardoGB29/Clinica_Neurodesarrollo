package pe.sanjuandedios.clinica.auditoria;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Auditoría de un registro clínico: fecha, usuario e IP de quien lo creó y de quien lo modificó por última vez.
 * La completa {@link AuditoriaListener}; nadie la escribe a mano.
 */
@Embeddable
@Getter
@NoArgsConstructor
public class Auditoria {

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @Column(name = "creado_usuario", length = 60, updatable = false)
    private String creadoUsuario;

    @Column(name = "creado_ip", length = 45, updatable = false)
    private String creadoIp;

    @Column(name = "modificado_en")
    private Instant modificadoEn;

    @Column(name = "modificado_usuario", length = 60)
    private String modificadoUsuario;

    @Column(name = "modificado_ip", length = 45)
    private String modificadoIp;

    void registrarCreacion(Instant en, String usuario, String ip) {
        this.creadoEn = en;
        this.creadoUsuario = usuario;
        this.creadoIp = ip;
    }

    void registrarModificacion(Instant en, String usuario, String ip) {
        this.modificadoEn = en;
        this.modificadoUsuario = usuario;
        this.modificadoIp = ip;
    }
}
