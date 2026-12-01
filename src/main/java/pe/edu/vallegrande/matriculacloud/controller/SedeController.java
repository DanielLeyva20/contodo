package pe.edu.vallegrande.matriculacloud.controller;

import pe.edu.vallegrande.matriculacloud.entity.Sede;
import pe.edu.vallegrande.matriculacloud.service.SedeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CONTROLLER de Sede (explicación completa en EstudianteController.java).
 * Eliminación física: el DELETE llama a service.eliminar().
 */
@RestController
@RequestMapping("/api/sedes")
public class SedeController {

    @Autowired
    private SedeService service;

    @GetMapping                                   // GET /api/sedes
    public List<Sede> listar() {
        return service.listar();
    }

    @PostMapping                                  // POST /api/sedes
    public Sede crear(@RequestBody Sede sede) {
        return service.guardar(sede);
    }

    @PutMapping("/{id}")                          // PUT /api/sedes/{id}
    public Sede actualizar(@PathVariable Integer id, @RequestBody Sede sede) {
        return service.actualizar(id, sede);
    }

    @DeleteMapping("/{id}")                       // DELETE /api/sedes/{id}
    public Sede eliminar(@PathVariable Integer id) {
        return service.eliminar(id);
    }
}
