package pe.edu.vallegrande.matriculacloud.service;

import pe.edu.vallegrande.matriculacloud.entity.Estudiante;
import pe.edu.vallegrande.matriculacloud.repository.EstudianteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * SERVICE = la lógica del negocio. Está entre el Controller (que recibe la petición)
 * y el Repository (que habla con la base de datos).
 *
 * CÓMO ADAPTARLO A OTRA TABLA (caso del examen):
 *   1. Cambia la entidad y el repository (Estudiante -> la tuya).
 *   2. En actualizar(), copia SOLO los campos que se pueden editar (el dni no se cambia).
 *   3. Si la tabla tiene deleted_at -> eliminarLogico() (pone la fecha).
 *      Si no la tiene -> eliminar() con repository.delete(existente) (borra la fila).
 *
 * Los 4 métodos de siempre: listar, guardar, actualizar y eliminar.
 */
@Service                                   // Spring crea y administra esta clase
public class EstudianteService {

    @Autowired                             // Spring entrega el repository ya creado
    private EstudianteRepository repository;

    // LISTAR: solo los activos (deleted_at IS NULL)
    public List<Estudiante> listarActivos() {
        return repository.findByDeletedAtIsNull();
    }

    // CREAR: save() hace INSERT cuando el objeto no tiene id
    public Estudiante guardar(Estudiante estudiante) {
        return repository.save(estudiante);
    }

    // ACTUALIZAR: busca por id, cambia los campos editables y guarda (save() hace UPDATE cuando ya hay id)
    public Estudiante actualizar(Integer id, Estudiante datos) {
        Estudiante existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Estudiante no encontrado"));   // si no existe, error
        existente.setCorreo(datos.getCorreo());
        existente.setNombres(datos.getNombres());
        existente.setApellidos(datos.getApellidos());
        return repository.save(existente);
    }

    // ELIMINAR LÓGICO: no borra la fila, solo marca la fecha en deleted_at.
    // Por eso luego desaparece del listado pero sigue en la tabla.
    public void eliminarLogico(Integer id) {
        Estudiante existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Estudiante no encontrado"));
        existente.setDeletedAt(LocalDateTime.now());
        repository.save(existente);
    }

    // LISTAR ELIMINADOS: los que tienen deleted_at con fecha (para elegir cuál restaurar)
    public List<Estudiante> listarEliminados() {
        return repository.findByDeletedAtIsNotNull();
    }

    // RESTAURAR: lo contrario de eliminarLogico(). deleted_at vuelve a NULL y el registro reaparece en el listado.
    public Estudiante restaurar(Integer id) {
        Estudiante existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Estudiante no encontrado"));
        existente.setDeletedAt(null);
        return repository.save(existente);
    }
}
