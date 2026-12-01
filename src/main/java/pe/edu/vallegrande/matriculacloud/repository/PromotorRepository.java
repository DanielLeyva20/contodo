package pe.edu.vallegrande.matriculacloud.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.matriculacloud.entity.Promotor;

import java.util.List;

/**
 * REPOSITORY de Promotor (explicación completa en EstudianteRepository.java).
 * Tiene deleted_at -> necesita el método que lista solo los activos.
 */
public interface PromotorRepository extends JpaRepository<Promotor, Integer> {

    // WHERE deleted_at IS NULL
    List<Promotor> findByDeletedAtIsNull();

    // WHERE deleted_at IS NOT NULL  -> los eliminados lógicamente (para elegir cuál restaurar)
    List<Promotor> findByDeletedAtIsNotNull();
}
