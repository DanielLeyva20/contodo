package pe.edu.vallegrande.matriculacloud.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import pe.edu.vallegrande.matriculacloud.entity.Promotor;
import pe.edu.vallegrande.matriculacloud.repository.PromotorRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * SERVICE de Promotor (explicación completa en EstudianteService.java).
 * Tiene deleted_at -> eliminación lógica.
 */
@Service
public class PromotorService {

    @Autowired
    private PromotorRepository repository;

    public List<Promotor> listarActivos() {
        return repository.findByDeletedAtIsNull();
    }

    public Promotor guardar(Promotor promotor) {
        return repository.save(promotor);
    }

    // El dni no se actualiza: es el dato de identidad y es UNIQUE
    public Promotor actualizar(Integer id, Promotor datos) {
        Promotor existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Promotor no encontrado"));
        existente.setNombre(datos.getNombre());
        existente.setApellidos(datos.getApellidos());
        return repository.save(existente);
    }

    public Promotor eliminarLogico(Integer id) {
        Promotor existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Promotor no encontrado"));
        existente.setDeletedAt(LocalDateTime.now());
        return repository.save(existente);
    }

    // LISTAR ELIMINADOS: los que tienen deleted_at con fecha (para elegir cuál restaurar)
    public List<Promotor> listarEliminados() {
        return repository.findByDeletedAtIsNotNull();
    }

    // RESTAURAR: lo contrario de eliminarLogico(). deleted_at vuelve a NULL.
    public Promotor restaurar(Integer id) {
        Promotor existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Promotor no encontrado"));
        existente.setDeletedAt(null);
        return repository.save(existente);
    }
}
