package pe.edu.vallegrande.matriculacloud.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import pe.edu.vallegrande.matriculacloud.entity.Profesor;
import pe.edu.vallegrande.matriculacloud.service.ProfesorService;

import java.util.List;

/**
 * CONTROLLER de Profesor (explicación completa en EstudianteController.java).
 * Eliminación física: el DELETE llama a service.eliminar().
 */
@RestController
@RequestMapping("/api/profesores")
public class ProfesorController {

    @Autowired
    private ProfesorService service;

    @GetMapping                                   // GET /api/profesores
    public List<Profesor> listar() {
        return service.listar();
    }

    @PostMapping                                  // POST /api/profesores
    public Profesor crear(@RequestBody Profesor profesor) {
        return service.guardar(profesor);
    }

    @PutMapping("/{id}")                          // PUT /api/profesores/{id}
    public Profesor actualizar(@PathVariable Integer id, @RequestBody Profesor profesor) {
        return service.actualizar(id, profesor);
    }

    @DeleteMapping("/{id}")                       // DELETE /api/profesores/{id}
    public Profesor eliminar(@PathVariable Integer id) {
        return service.eliminar(id);
    }
}
