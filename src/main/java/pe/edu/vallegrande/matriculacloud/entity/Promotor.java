package pe.edu.vallegrande.matriculacloud.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * ENTITY de la tabla promotor (explicación completa de las anotaciones en Estudiante.java).
 * Tiene deleted_at -> eliminación LÓGICA.
 * OJO con el nombre de la columna: aquí es "nombre" (singular), no "nombres".
 * Usa siempre el nombre que tenga la tabla en SQL.
 */
@Entity
@Table(name = "promotor")
@Data
public class Promotor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)                  // NVARCHAR(100) NOT NULL
    private String nombre;

    @Column(nullable = false, length = 100)
    private String apellidos;

    @Column(nullable = false, unique = true, length = 8)     // CHAR(8) NOT NULL UNIQUE
    private String dni;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
