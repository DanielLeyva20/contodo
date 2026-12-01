package pe.edu.vallegrande.matriculacloud.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

/**
 * ENTITY de la tabla profesor (explicación completa de las anotaciones en Estudiante.java).
 * SIN deleted_at -> eliminación física.
 * Solo el dni es UNIQUE: dos profesores pueden compartir nombre o apellido.
 */
@Entity
@Table(name = "profesor")
@Data
public class Profesor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String nombres;

    @Column(nullable = false, length = 100)
    private String apellidos;

    @Column(nullable = false, unique = true, length = 8)     // CHAR(8) NOT NULL UNIQUE
    private String dni;
}
