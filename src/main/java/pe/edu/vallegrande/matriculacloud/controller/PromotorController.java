package pe.edu.vallegrande.matriculacloud.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import pe.edu.vallegrande.matriculacloud.entity.Promotor;
import pe.edu.vallegrande.matriculacloud.service.PromotorService;

import java.util.List;

/**
 * CONTROLLER de Promotor (explicación completa en EstudianteController.java).
 * Eliminación lógica: el DELETE llama a service.eliminarLogico().
 * La ruta es /api/promotores (plural en español).
 */
@RestController
@RequestMapping("/api/promotores")
public class PromotorController {

    @Autowired
    private PromotorService service;

    @GetMapping                                   // GET /api/promotores
    public List<Promotor> listar() {
        return service.listarActivos();
    }

    @PostMapping                                  // POST /api/promotores
    public Promotor crear(@RequestBody Promotor promotor) {
        return service.guardar(promotor);
    }

    @PutMapping("/{id}")                          // PUT /api/promotores/{id}
    public Promotor actualizar(@PathVariable Integer id, @RequestBody Promotor promotor) {
        return service.actualizar(id, promotor);
    }

    @DeleteMapping("/{id}")                       // DELETE /api/promotores/{id}
    public Promotor eliminar(@PathVariable Integer id) {
        return service.eliminarLogico(id);
    }

    @GetMapping("/eliminados")                    // GET /api/promotores/eliminados
    public List<Promotor> listarEliminados() {
        return service.listarEliminados();
    }

    @PutMapping("/{id}/restaurar")                // PUT /api/promotores/{id}/restaurar
    public Promotor restaurar(@PathVariable Integer id) {
        return service.restaurar(id);
    }
}
