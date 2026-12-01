package pe.edu.vallegrande.matriculacloud.service;

import pe.edu.vallegrande.matriculacloud.entity.Sede;
import pe.edu.vallegrande.matriculacloud.repository.SedeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * SERVICE de Sede (explicación completa en EstudianteService.java).
 * Sin deleted_at -> el listado trae todo (findAll) y eliminar() borra la fila de verdad.
 */
@Service
public class SedeService {

    @Autowired
    private SedeRepository repository;

    public List<Sede> listar() {
        return repository.findAll();
    }

    public Sede guardar(Sede sede) {
        return repository.save(sede);
    }

    public Sede actualizar(Integer id, Sede datos) {
        Sede existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Sede no encontrada"));
        existente.setNombre(datos.getNombre());
        existente.setCiudad(datos.getCiudad());
        return repository.save(existente);
    }

    // ELIMINAR FÍSICO: si la sede tiene matrículas, SQL Server lo bloquea (FK).
    public Sede eliminar(Integer id) {
        Sede existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Sede no encontrada"));
        repository.delete(existente);
        return existente;
    }
}
