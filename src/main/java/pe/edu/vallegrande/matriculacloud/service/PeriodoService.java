package pe.edu.vallegrande.matriculacloud.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import pe.edu.vallegrande.matriculacloud.entity.Periodo;
import pe.edu.vallegrande.matriculacloud.repository.PeriodoRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * SERVICE de Periodo (explicación completa en EstudianteService.java).
 * Tiene deleted_at (eliminación lógica) y updated_at (se actualiza al editar).
 */
@Service
public class PeriodoService {

    @Autowired
    private PeriodoRepository repository;

    public List<Periodo> listarActivos() {
        return repository.findByDeletedAtIsNull();
    }

    public Periodo guardar(Periodo periodo) {
        return repository.save(periodo);
    }

    public Periodo actualizar(Integer id, Periodo datos) {
        Periodo existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Periodo no encontrado"));
        existente.setAnio(datos.getAnio());
        existente.setCiclo(datos.getCiclo());
        existente.setUpdatedAt(LocalDateTime.now());     // marca cuándo se editó
        return repository.save(existente);
    }

    // ELIMINAR LÓGICO: pone deleted_at; la fila sigue en la tabla
    public Periodo eliminarLogico(Integer id) {
        Periodo existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Periodo no encontrado"));
        existente.setDeletedAt(LocalDateTime.now());
        return repository.save(existente);
    }

    // LISTAR ELIMINADOS: los que tienen deleted_at con fecha (para elegir cuál restaurar)
    public List<Periodo> listarEliminados() {
        return repository.findByDeletedAtIsNotNull();
    }

    // RESTAURAR: lo contrario de eliminarLogico(). deleted_at vuelve a NULL.
    public Periodo restaurar(Integer id) {
        Periodo existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Periodo no encontrado"));
        existente.setDeletedAt(null);
        return repository.save(existente);
    }
}
