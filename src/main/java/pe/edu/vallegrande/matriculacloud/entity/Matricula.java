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

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * ENTITY de la tabla matricula: la tabla central del caso, con 5 llaves foráneas.
 * (Las anotaciones están explicadas en Estudiante.java y las FK en Curso.java.)
 *
 * Al listar matrículas, Hibernate trae también el estudiante, la carrera, el periodo, el promotor
 * y la sede completos: equivale a un JOIN de 5 tablas sin escribir SQL.
 *
 * DESDE SWAGGER se envía cada relación como objeto con solo el id:
 *   { "estudiante": {"id": 6}, "carrera": {"id": 1}, "periodo": {"id": 1},
 *     "promotor": {"id": 1}, "sede": {"id": 1} }
 *
 * La regla UNIQUE (estudiante, carrera, periodo) está en SQL: una matrícula repetida falla en la base.
 * Tiene deleted_at -> eliminación LÓGICA.
 *
 * CAMBIAR AL CASO: agrega o quita un @ManyToOne por cada FK que tenga la tabla.
 */
@Entity
@Table(name = "matricula")
@Data
public class Matricula {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "estudiantes_id")      // OJO: así se llama la columna FK en SQL (plural)
    private Estudiante estudiante;

    @ManyToOne(optional = false)
    @JoinColumn(name = "carrera_id")
    private Carrera carrera;

    @ManyToOne(optional = false)
    @JoinColumn(name = "periodo_id")
    private Periodo periodo;

    @ManyToOne(optional = false)
    @JoinColumn(name = "promotor_id")
    private Promotor promotor;

    @ManyToOne(optional = false)
    @JoinColumn(name = "sede_id")
    private Sede sede;

    // SQL: DATE NOT NULL DEFAULT hoy. Si el JSON no trae "fecha", se usa la de hoy.
    @Column(nullable = false)
    private LocalDate fecha = LocalDate.now();

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
