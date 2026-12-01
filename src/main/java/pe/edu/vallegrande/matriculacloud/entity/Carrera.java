package pe.edu.vallegrande.matriculacloud.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

/**
 * ENTITY de la tabla carrera (explicación completa de las anotaciones en Estudiante.java).
 * Tabla simple: sin llaves foráneas y SIN deleted_at -> se elimina de verdad (eliminación física).
 */
@Entity
@Table(name = "carrera")
@Data
public class Carrera {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 100)   // NVARCHAR(100) NOT NULL UNIQUE
    private String profesion;
}
