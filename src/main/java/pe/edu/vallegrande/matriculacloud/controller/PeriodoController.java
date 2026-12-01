package pe.edu.vallegrande.matriculacloud.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import pe.edu.vallegrande.matriculacloud.entity.Periodo;
import pe.edu.vallegrande.matriculacloud.service.PeriodoService;

import java.util.List;

/**
 * CONTROLLER de Periodo (explicación completa en EstudianteController.java).
 * Eliminación lógica: el DELETE llama a service.eliminarLogico().
 * Ejemplo de JSON para crear:  { "anio": 2027, "ciclo": 1 }
 */
@RestController
@RequestMapping("/api/periodos")
public class PeriodoController {

    @Autowired
    private PeriodoService service;

    @GetMapping                                   // GET /api/periodos
    public List<Periodo> listar() {
        return service.listarActivos();
    }

    @PostMapping                                  // POST /api/periodos
    public Periodo crear(@RequestBody Periodo periodo) {
        return service.guardar(periodo);
    }

    @PutMapping("/{id}")                          // PUT /api/periodos/{id}
    public Periodo actualizar(@PathVariable Integer id, @RequestBody Periodo periodo) {
        return service.actualizar(id, periodo);
    }

    @DeleteMapping("/{id}")                       // DELETE /api/periodos/{id}
    public Periodo eliminar(@PathVariable Integer id) {
        return service.eliminarLogico(id);
    }

    @GetMapping("/eliminados")                    // GET /api/periodos/eliminados
    public List<Periodo> listarEliminados() {
        return service.listarEliminados();
    }

    @PutMapping("/{id}/restaurar")                // PUT /api/periodos/{id}/restaurar
    public Periodo restaurar(@PathVariable Integer id) {
        return service.restaurar(id);
    }
}
