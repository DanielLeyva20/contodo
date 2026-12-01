package pe.edu.vallegrande.matriculacloud.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.matriculacloud.entity.Carrera;

/**
 * REPOSITORY de Carrera (explicación completa en EstudianteRepository.java).
 * Sin métodos propios: findAll, save, findById y delete ya vienen en JpaRepository.
 * No tiene deleted_at, por eso no hay findByDeletedAtIsNull().
 */
public interface CarreraRepository extends JpaRepository<Carrera, Integer> {

}
