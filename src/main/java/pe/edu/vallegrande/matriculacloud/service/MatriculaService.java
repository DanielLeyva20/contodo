package pe.edu.vallegrande.matriculacloud.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import pe.edu.vallegrande.matriculacloud.entity.Matricula;
import pe.edu.vallegrande.matriculacloud.repository.MatriculaRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * SERVICE de Matricula (explicación completa en EstudianteService.java).
 * Tiene deleted_at -> eliminación lógica.
 * No valida a mano que no se repita la matrícula: de eso se encarga el UNIQUE de SQL Server
 * (estudiante + carrera + periodo); si se repite, la base rechaza el guardado.
 */
@Service
public class MatriculaService {

    @Autowired
    private MatriculaRepository repository;

    public List<Matricula> listarActivas() {
        return repository.findByDeletedAtIsNull();
    }

    public Matricula guardar(Matricula matricula) {
        return repository.save(matricula);
    }

    // Se pueden cambiar las 5 relaciones y la fecha. Cada relación llega como objeto con solo el id.
    public Matricula actualizar(Integer id, Matricula datos) {
        Matricula existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Matrícula no encontrada"));
        existente.setEstudiante(datos.getEstudiante());
        existente.setCarrera(datos.getCarrera());
        existente.setPeriodo(datos.getPeriodo());
        existente.setPromotor(datos.getPromotor());
        existente.setSede(datos.getSede());
        existente.setFecha(datos.getFecha());
        return repository.save(existente);
    }

    public Matricula eliminarLogico(Integer id) {
        Matricula existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Matrícula no encontrada"));
        existente.setDeletedAt(LocalDateTime.now());
        return repository.save(existente);
    }

    // LISTAR ELIMINADAS: las que tienen deleted_at con fecha (para elegir cuál restaurar)
    public List<Matricula> listarEliminadas() {
        return repository.findByDeletedAtIsNotNull();
    }

    // RESTAURAR: lo contrario de eliminarLogico(). deleted_at vuelve a NULL.
    public Matricula restaurar(Integer id) {
        Matricula existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Matrícula no encontrada"));
        existente.setDeletedAt(null);
        return repository.save(existente);
    }
}
