package pe.edu.vallegrande.matriculacloud.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.matriculacloud.entity.Periodo;

import java.util.List;

/**
 * REPOSITORY de Periodo (explicación completa en EstudianteRepository.java).
 * Tiene deleted_at -> necesita el método que lista solo los activos.
 */
public interface PeriodoRepository extends JpaRepository<Periodo, Integer> {

    // WHERE deleted_at IS NULL
    List<Periodo> findByDeletedAtIsNull();

    // WHERE deleted_at IS NOT NULL  -> los eliminados lógicamente (para elegir cuál restaurar)
    List<Periodo> findByDeletedAtIsNotNull();
}
