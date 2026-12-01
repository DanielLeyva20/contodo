package pe.edu.vallegrande.matriculacloud.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import pe.edu.vallegrande.matriculacloud.entity.Profesor;
import pe.edu.vallegrande.matriculacloud.repository.ProfesorRepository;

import java.util.List;

/**
 * SERVICE de Profesor (explicación completa en EstudianteService.java).
 * Sin deleted_at -> el listado trae todo y eliminar() borra la fila de verdad.
 */
@Service
public class ProfesorService {

    @Autowired
    private ProfesorRepository repository;

    public List<Profesor> listar() {
        return repository.findAll();
    }

    public Profesor guardar(Profesor profesor) {
        return repository.save(profesor);
    }

    // El dni no se actualiza: es el dato de identidad y es UNIQUE
    public Profesor actualizar(Integer id, Profesor datos) {
        Profesor existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Profesor no encontrado"));
        existente.setNombres(datos.getNombres());
        existente.setApellidos(datos.getApellidos());
        return repository.save(existente);
    }

    // ELIMINAR FÍSICO: si el profesor dicta cursos, SQL Server lo bloquea (FK).
    public Profesor eliminar(Integer id) {
        Profesor existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Profesor no encontrado"));
        repository.delete(existente);
        return existente;
    }
}
