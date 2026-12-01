package pe.edu.vallegrande.matriculacloud.controller;

import pe.edu.vallegrande.matriculacloud.entity.Estudiante;
import pe.edu.vallegrande.matriculacloud.service.EstudianteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CONTROLLER = define las URLs (endpoints) que ve Swagger.
 * Solo recibe la petición, llama al Service y devuelve el resultado. Aquí no va lógica.
 *
 *   GET    /api/estudiantes        -> listar
 *   POST   /api/estudiantes        -> crear      (datos en el cuerpo JSON)
 *   PUT    /api/estudiantes/{id}   -> actualizar (id en la URL + datos en el cuerpo)
 *   DELETE /api/estudiantes/{id}   -> eliminar   (id en la URL)
 *   GET    /api/estudiantes/eliminados       -> listar los eliminados (lógicamente)
 *   PUT    /api/estudiantes/{id}/restaurar   -> restaurar un eliminado
 *
 * CÓMO ADAPTARLO A OTRA TABLA (caso del examen):
 *   1. Cambia la ruta de @RequestMapping (en plural: /api/cursos).
 *   2. Cambia la entidad y el service (Estudiante -> la tuya) y los nombres de los métodos que llamas.
 *   3. Si es eliminación física, el service se llama eliminar(); si es lógica, eliminarLogico().
 */
@RestController                          // clase que responde peticiones HTTP y devuelve JSON
@RequestMapping("/api/estudiantes")      // ruta base de todos los endpoints de esta clase
public class EstudianteController {

    @Autowired
    private EstudianteService service;

    @GetMapping                          // GET /api/estudiantes
    public List<Estudiante> listar() {
        return service.listarActivos();
    }

    // @RequestBody: convierte el JSON del cuerpo de la petición en un objeto Estudiante
    @PostMapping                         // POST /api/estudiantes
    public Estudiante crear(@RequestBody Estudiante estudiante) {
        return service.guardar(estudiante);
    }

    // @PathVariable: toma el {id} de la URL (/api/estudiantes/3 -> id = 3)
    @PutMapping("/{id}")                 // PUT /api/estudiantes/{id}
    public Estudiante actualizar(@PathVariable Integer id, @RequestBody Estudiante estudiante) {
        return service.actualizar(id, estudiante);
    }

    @DeleteMapping("/{id}")              // DELETE /api/estudiantes/{id}
    public void eliminar(@PathVariable Integer id) {
        service.eliminarLogico(id);
    }

    // Los eliminados lógicamente (deleted_at con fecha): de aquí se elige cuál restaurar
    @GetMapping("/eliminados")           // GET /api/estudiantes/eliminados
    public List<Estudiante> listarEliminados() {
        return service.listarEliminados();
    }

    // Deshace la eliminación lógica: deleted_at vuelve a NULL y el registro reaparece en el listado
    @PutMapping("/{id}/restaurar")       // PUT /api/estudiantes/{id}/restaurar
    public Estudiante restaurar(@PathVariable Integer id) {
        return service.restaurar(id);
    }
}
