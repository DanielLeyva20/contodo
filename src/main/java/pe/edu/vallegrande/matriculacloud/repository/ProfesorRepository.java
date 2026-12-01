package pe.edu.vallegrande.matriculacloud.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.matriculacloud.entity.Profesor;

/**
 * REPOSITORY de Profesor (explicación completa en EstudianteRepository.java).
 * Sin métodos propios: no tiene deleted_at.
 */
public interface ProfesorRepository extends JpaRepository<Profesor, Integer> {

}
