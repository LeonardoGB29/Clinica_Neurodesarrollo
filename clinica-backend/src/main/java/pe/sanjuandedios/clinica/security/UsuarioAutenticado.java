package pe.sanjuandedios.clinica.security;

import java.util.Collection;
import java.util.List;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import pe.sanjuandedios.clinica.domain.Rol;

/** Principal autenticado: usuario, rol y, si corresponde, el profesional y especialidad asociados. */
@Getter
public class UsuarioAutenticado implements UserDetails {

    private final String id;
    private final String nombreUsuario;
    private final String claveHash;
    private final Rol rol;
    private final boolean activo;
    /** Id del profesional vinculado al usuario; {@code null} para los superusuarios (neuropediatría, admin). */
    private final String profesionalId;
    /** Especialidad del profesional vinculado; {@code null} si no hay profesional. */
    private final String especialidadId;
    /** Nombre completo tal como lo guarda la clínica; solo viene informado con la fuente de la clínica. */
    private final String nombreCompleto;
    private final String iniciales;
    private String motivoNoAutorizado;

    public UsuarioAutenticado(String id, String nombreUsuario, String claveHash, Rol rol, boolean activo,
                              String profesionalId, String especialidadId) {
        this(id, nombreUsuario, claveHash, rol, activo, profesionalId, especialidadId, null, null);
    }

    public UsuarioAutenticado(String id, String nombreUsuario, String claveHash, Rol rol, boolean activo,
                              String profesionalId, String especialidadId, String nombreCompleto, String iniciales) {
        this.id = id;
        this.nombreUsuario = nombreUsuario;
        this.claveHash = claveHash;
        this.rol = rol;
        this.activo = activo;
        this.profesionalId = profesionalId;
        this.especialidadId = especialidadId;
        this.nombreCompleto = nombreCompleto;
        this.iniciales = iniciales;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
    }

    @Override
    public String getPassword() {
        return claveHash;
    }

    @Override
    public String getUsername() {
        return nombreUsuario;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return activo;
    }

    public boolean esSuperusuario() {
        return rol.esSuperusuario();
    }

    /** {@code null} si puede entrar; si no, el motivo que se le muestra (la contraseña ya se validó). */
    public String getMotivoNoAutorizado() {
        return motivoNoAutorizado;
    }

    /** Copia del usuario que no puede usar el sistema, con el motivo. */
    public UsuarioAutenticado noAutorizado(String motivo) {
        UsuarioAutenticado copia = new UsuarioAutenticado(id, nombreUsuario, claveHash, rol, activo, profesionalId,
                especialidadId, nombreCompleto, iniciales);
        copia.motivoNoAutorizado = motivo;
        return copia;
    }

    public boolean tieneProfesional() {
        return profesionalId != null;
    }
}
