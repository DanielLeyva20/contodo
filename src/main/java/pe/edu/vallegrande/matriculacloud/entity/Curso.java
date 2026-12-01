package pe.edu.vallegrande.matriculacloud.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * ENTITY de la tabla curso (explicación completa de las anotaciones en Estudiante.java).
 * Primera tabla con LLAVES FORÁNEAS.
 *
 * CÓMO SE MAPEA UNA FK:
 *   SQL:   carrera_id INT NOT NULL  +  FOREIGN KEY (carrera_id) REFERENCES carrera(id)
 *   Java:  un atributo del TIPO de la otra entidad (Carrera), no un Integer.
 *     @ManyToOne                  muchos cursos pertenecen a UNA carrera
 *     optional = false            la FK es NOT NULL (el curso siempre tiene carrera)
 *     @JoinColumn(name = "...")   nombre EXACTO de la columna FK en la tabla curso
 *
 * DESDE SWAGGER la relación se envía como objeto con solo el id:
 *   { "nombre": "Redes", "horas": 4, "carrera": { "id": 1 }, "profesor": { "id": 2 } }
 *
 * Tiene deleted_at -> eliminación LÓGICA.
 */
@Entity
@Table(name = "curso")
@Data
public class Curso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String nombre;

    // SQL: DEFAULT 3. Si el JSON no trae "creditos", se queda en 3 (sin esto se enviaría null y fallaría).
    @Column(nullable = false)
    private Short creditos = 3;

    @Column(nullable = false)
    private Short horas;

    @ManyToOne(optional = false)
    @JoinColumn(name = "carrera_id")          // FK -> carrera(id)
    private Carrera carrera;

    @ManyToOne(optional = false)
    @JoinColumn(name = "profesor_id")         // FK -> profesor(id)
    private Profesor profesor;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
