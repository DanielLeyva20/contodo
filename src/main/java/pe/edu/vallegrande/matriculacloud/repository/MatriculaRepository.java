package pe.edu.vallegrande.matriculacloud.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.matriculacloud.entity.Matricula;

import java.util.List;

/**
 * REPOSITORY de Matricula (explicación completa en EstudianteRepository.java).
 * Tiene deleted_at -> necesita el método que lista solo las matrículas activas.
 *
 * Ejemplos de consultas por relación (se declaran igual, Spring hace el JOIN solo):
 *   List<Matricula> findByEstudianteDni(String dni);                  -> matrículas de un estudiante
 *   List<Matricula> findByCarreraIdAndDeletedAtIsNull(Integer id);    -> activas de una carrera
 *   long countBySedeIdAndDeletedAtIsNull(Integer sedeId);             -> cuántas hay en una sede
 */
public interface MatriculaRepository extends JpaRepository<Matricula, Integer> {

    // WHERE deleted_at IS NULL
    List<Matricula> findByDeletedAtIsNull();

    // WHERE deleted_at IS NOT NULL  -> los eliminados lógicamente (para elegir cuál restaurar)
    List<Matricula> findByDeletedAtIsNotNull();
}
