package pe.edu.vallegrande.matriculacloud.controller;

import pe.edu.vallegrande.matriculacloud.entity.Carrera;
import pe.edu.vallegrande.matriculacloud.service.CarreraService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CONTROLLER de Carrera (explicación completa en EstudianteController.java).
 * Eliminación física: el DELETE llama a service.eliminar().
 */
@RestController
@RequestMapping("/api/carreras")
public class CarreraController {

    @Autowired
    private CarreraService service;

    @GetMapping                                   // GET /api/carreras
    public List<Carrera> listar() {
        return service.listar();
    }

    @PostMapping                                  // POST /api/carreras
    public Carrera crear(@RequestBody Carrera carrera) {
        return service.guardar(carrera);
    }

    @PutMapping("/{id}")                          // PUT /api/carreras/{id}
    public Carrera actualizar(@PathVariable Integer id, @RequestBody Carrera carrera) {
        return service.actualizar(id, carrera);
    }

    // El {id} va en la ruta y se recibe con @PathVariable: así se elimina por id
    @DeleteMapping("/{id}")                       // DELETE /api/carreras/{id}
    public Carrera eliminar(@PathVariable Integer id) {
        return service.eliminar(id);
    }
}
