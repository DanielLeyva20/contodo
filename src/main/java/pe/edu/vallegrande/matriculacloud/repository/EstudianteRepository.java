package pe.edu.vallegrande.matriculacloud.repository;

import pe.edu.vallegrande.matriculacloud.entity.Estudiante;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * REPOSITORY = la capa que habla con la base de datos. Es una INTERFAZ: no se escribe SQL ni implementación.
 *
 * JpaRepository<Estudiante, Integer> = <la entidad, el tipo de su id>. Ya trae gratis:
 *   findAll(), findById(id), save(obj), delete(obj), deleteById(id), count(), existsById(id)
 *
 * CONSULTAS PROPIAS: Spring las crea SOLO a partir del NOMBRE del método.
 * Se usa el nombre del atributo JAVA (deletedAt), no el de la columna SQL (deleted_at).
 *
 * CAMBIAR AL CASO: cambia la entidad y el tipo del id. Declara solo los métodos que necesites.
 *
 * Más ejemplos por si el caso los pide (se declaran igual, sin SQL):
 *   Optional<Estudiante> findByDni(String dni);                          -> WHERE dni = ?
 *   List<Estudiante> findByApellidosContainingIgnoreCase(String texto);  -> LIKE '%texto%'
 *   List<Estudiante> findByDeletedAtIsNullOrderByApellidosAsc();         -> activos, ordenados
 *   long countByDeletedAtIsNull();                                       -> cuántos activos hay
 */
public interface EstudianteRepository extends JpaRepository<Estudiante, Integer> {

    // WHERE deleted_at IS NULL  -> solo los activos (para la eliminación lógica)
    List<Estudiante> findByDeletedAtIsNull();

    // WHERE deleted_at IS NOT NULL  -> los eliminados lógicamente (para elegir cuál restaurar)
    List<Estudiante> findByDeletedAtIsNotNull();

    // true si ya existe alguien con ese dni / correo (lo usa la importación para no duplicar)
    boolean existsByDni(String dni);

    boolean existsByCorreo(String correo);
}
