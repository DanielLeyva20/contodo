package pe.edu.vallegrande.matriculacloud.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import pe.edu.vallegrande.matriculacloud.entity.Matricula;
import pe.edu.vallegrande.matriculacloud.service.MatriculaService;

import java.util.List;

/**
 * CONTROLLER de Matricula (explicación completa en EstudianteController.java).
 * Eliminación lógica: el DELETE llama a service.eliminarLogico().
 * El GET devuelve cada matrícula con sus 5 relaciones completas (equivale a un JOIN de 5 tablas).
 * Ejemplo de JSON para crear (las FK se envían como objeto con solo el id):
 *   { "estudiante": {"id": 6}, "carrera": {"id": 1}, "periodo": {"id": 1},
 *     "promotor": {"id": 1}, "sede": {"id": 1} }
 */
@RestController
@RequestMapping("/api/matriculas")
public class MatriculaController {

    @Autowired
    private MatriculaService service;

    @GetMapping                                   // GET /api/matriculas
    public List<Matricula> listar() {
        return service.listarActivas();
    }

    @PostMapping                                  // POST /api/matriculas
    public Matricula crear(@RequestBody Matricula matricula) {
        return service.guardar(matricula);
    }

    @PutMapping("/{id}")                          // PUT /api/matriculas/{id}
    public Matricula actualizar(@PathVariable Integer id, @RequestBody Matricula matricula) {
        return service.actualizar(id, matricula);
    }

    @DeleteMapping("/{id}")                       // DELETE /api/matriculas/{id}
    public Matricula eliminar(@PathVariable Integer id) {
        return service.eliminarLogico(id);
    }

    @GetMapping("/eliminadas")                    // GET /api/matriculas/eliminadas
    public List<Matricula> listarEliminadas() {
        return service.listarEliminadas();
    }

    @PutMapping("/{id}/restaurar")                // PUT /api/matriculas/{id}/restaurar
    public Matricula restaurar(@PathVariable Integer id) {
        return service.restaurar(id);
    }
}
