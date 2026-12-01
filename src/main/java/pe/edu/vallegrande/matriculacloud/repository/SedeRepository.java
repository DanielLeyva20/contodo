package pe.edu.vallegrande.matriculacloud.repository;

import pe.edu.vallegrande.matriculacloud.entity.Sede;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * REPOSITORY de Sede (explicación completa en EstudianteRepository.java).
 * Sin métodos propios: no tiene deleted_at.
 */
public interface SedeRepository extends JpaRepository<Sede, Integer> {

}
