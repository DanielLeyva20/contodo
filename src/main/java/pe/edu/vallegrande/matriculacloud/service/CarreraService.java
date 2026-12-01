package pe.edu.vallegrande.matriculacloud.service;

import pe.edu.vallegrande.matriculacloud.entity.Carrera;
import pe.edu.vallegrande.matriculacloud.repository.CarreraRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * SERVICE de Carrera (explicación completa en EstudianteService.java).
 * Sin deleted_at -> el listado trae todo (findAll) y eliminar() borra la fila de verdad.
 */
@Service
public class CarreraService {

    @Autowired
    private CarreraRepository repository;

    // LISTAR: todas (la tabla no tiene "activos")
    public List<Carrera> listar() {
        return repository.findAll();
    }

    public Carrera guardar(Carrera carrera) {
        return repository.save(carrera);
    }

    public Carrera actualizar(Integer id, Carrera datos) {
        Carrera existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Carrera no encontrada"));
        existente.setProfesion(datos.getProfesion());
        return repository.save(existente);
    }

    // ELIMINAR FÍSICO: borra la fila. Si la carrera tiene cursos o matrículas, SQL Server lo bloquea (FK).
    public Carrera eliminar(Integer id) {
        Carrera existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Carrera no encontrada"));
        repository.delete(existente);
        return existente;
    }
}
