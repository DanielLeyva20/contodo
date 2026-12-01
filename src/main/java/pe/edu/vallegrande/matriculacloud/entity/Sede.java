package pe.edu.vallegrande.matriculacloud.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

/**
 * ENTITY de la tabla sede (explicación completa de las anotaciones en Estudiante.java).
 * Tabla simple, SIN deleted_at -> eliminación física.
 * La entity debe reflejar el SQL: nombre es UNIQUE, ciudad NO (dos sedes pueden estar en la misma ciudad).
 */
@Entity
@Table(name = "sede")
@Data
public class Sede {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 80)    // NVARCHAR(80) NOT NULL UNIQUE
    private String nombre;

    @Column(nullable = false, length = 50)                   // NVARCHAR(50) NOT NULL (sin UNIQUE)
    private String ciudad;
}
