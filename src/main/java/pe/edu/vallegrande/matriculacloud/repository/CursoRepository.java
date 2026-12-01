package pe.edu.vallegrande.matriculacloud.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.matriculacloud.entity.Curso;

import java.util.List;

/**
 * REPOSITORY de Curso (explicación completa en EstudianteRepository.java).
 * Tiene deleted_at -> necesita el método que lista solo los activos.
 *
 * Con relaciones, Spring también deriva consultas navegando por el atributo (útil en el caso):
 *   List<Curso> findByCarreraId(Integer carreraId);          -> cursos de una carrera
 *   List<Curso> findByProfesorIdAndDeletedAtIsNull(Integer profesorId);
 */
public interface CursoRepository extends JpaRepository<Curso, Integer> {

    // WHERE deleted_at IS NULL
    List<Curso> findByDeletedAtIsNull();

    // WHERE deleted_at IS NOT NULL  -> los eliminados lógicamente (para elegir cuál restaurar)
    List<Curso> findByDeletedAtIsNotNull();
}
