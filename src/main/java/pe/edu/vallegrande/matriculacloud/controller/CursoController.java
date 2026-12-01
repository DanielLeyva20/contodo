package pe.edu.vallegrande.matriculacloud.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import pe.edu.vallegrande.matriculacloud.entity.Curso;
import pe.edu.vallegrande.matriculacloud.service.CursoService;

import java.util.List;

/**
 * CONTROLLER de Curso (explicación completa en EstudianteController.java).
 * Eliminación lógica: el DELETE llama a service.eliminarLogico().
 * Ejemplo de JSON para crear (las FK se envían como objeto con solo el id):
 *   { "nombre": "Redes", "horas": 4, "carrera": { "id": 1 }, "profesor": { "id": 2 } }
 */
@RestController
@RequestMapping("/api/cursos")
public class CursoController {

    @Autowired
    private CursoService service;

    @GetMapping                                   // GET /api/cursos
    public List<Curso> listar() {
        return service.listarActivos();
    }

    @PostMapping                                  // POST /api/cursos
    public Curso crear(@RequestBody Curso curso) {
        return service.guardar(curso);
    }

    @PutMapping("/{id}")                          // PUT /api/cursos/{id}
    public Curso actualizar(@PathVariable Integer id, @RequestBody Curso curso) {
        return service.actualizar(id, curso);
    }

    @DeleteMapping("/{id}")                       // DELETE /api/cursos/{id}
    public Curso eliminar(@PathVariable Integer id) {
        return service.eliminarLogico(id);
    }

    @GetMapping("/eliminados")                    // GET /api/cursos/eliminados
    public List<Curso> listarEliminados() {
        return service.listarEliminados();
    }

    @PutMapping("/{id}/restaurar")                // PUT /api/cursos/{id}/restaurar
    public Curso restaurar(@PathVariable Integer id) {
        return service.restaurar(id);
    }
}
