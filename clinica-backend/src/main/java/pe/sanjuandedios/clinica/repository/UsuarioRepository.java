package pe.sanjuandedios.clinica.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.sanjuandedios.clinica.domain.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, String> {

    @EntityGraph(attributePaths = {"profesional", "profesional.especialidad"})
    Optional<Usuario> findByNombreUsuarioIgnoreCase(String nombreUsuario);
}
