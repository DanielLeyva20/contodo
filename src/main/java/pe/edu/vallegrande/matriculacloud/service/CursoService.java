package pe.edu.vallegrande.matriculacloud.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import pe.edu.vallegrande.matriculacloud.entity.Curso;
import pe.edu.vallegrande.matriculacloud.repository.CursoRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * SERVICE de Curso (explicación completa en EstudianteService.java).
 * Tiene deleted_at -> eliminación lógica.
 * Al actualizar también se pueden cambiar las relaciones (carrera y profesor):
 * llegan como objetos con solo el id, por ejemplo "carrera": { "id": 1 }.
 */
@Service
public class CursoService {

    @Autowired
    private CursoRepository repository;

    public List<Curso> listarActivos() {
        return repository.findByDeletedAtIsNull();
    }

    public Curso guardar(Curso curso) {
        return repository.save(curso);
    }

    public Curso actualizar(Integer id, Curso datos) {
        Curso existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Curso no encontrado"));
        existente.setNombre(datos.getNombre());
        existente.setCreditos(datos.getCreditos());
        existente.setHoras(datos.getHoras());
        existente.setCarrera(datos.getCarrera());        // relación (FK)
        existente.setProfesor(datos.getProfesor());      // relación (FK)
        return repository.save(existente);
    }

    public Curso eliminarLogico(Integer id) {
        Curso existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Curso no encontrado"));
        existente.setDeletedAt(LocalDateTime.now());
        return repository.save(existente);
    }

    // LISTAR ELIMINADOS: los que tienen deleted_at con fecha (para elegir cuál restaurar)
    public List<Curso> listarEliminados() {
        return repository.findByDeletedAtIsNotNull();
    }

    // RESTAURAR: lo contrario de eliminarLogico(). deleted_at vuelve a NULL.
    public Curso restaurar(Integer id) {
        Curso existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Curso no encontrado"));
        existente.setDeletedAt(null);
        return repository.save(existente);
    }
}
