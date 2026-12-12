package pe.sanjuandedios.clinica.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.sanjuandedios.clinica.domain.Profesional;

public interface ProfesionalRepository extends JpaRepository<Profesional, String> {
}
