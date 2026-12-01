package pe.edu.vallegrande.matriculacloud.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * ENTITY = una clase Java por cada tabla de SQL Server. Cada atributo es una columna.
 * (Esta es la explicación completa; las demás entidades solo marcan lo propio de su tabla.)
 *
 * CÓMO ADAPTARLA A OTRA TABLA (caso del examen):
 *   1. Cambia el nombre de la clase y @Table(name = "...") por el nombre EXACTO de la tabla en SQL.
 *   2. Deja un atributo por cada columna, con el tipo Java equivalente (tabla de abajo).
 *   3. Traduce las restricciones de SQL a @Column:
 *        NOT NULL -> nullable = false  |  UNIQUE -> unique = true  |  NVARCHAR(100) -> length = 100
 *
 * TIPOS SQL -> JAVA
 *   INT -> Integer            SMALLINT, TINYINT -> Short      BIGINT -> Long
 *   NVARCHAR, VARCHAR, CHAR -> String                         BIT -> Boolean
 *   DECIMAL(10,2) -> BigDecimal                               DATE -> LocalDate
 *   DATETIME2 -> LocalDateTime
 *
 * Las columnas con guion bajo (deleted_at) se escriben en Java en camelCase (deletedAt)
 * y se enlazan con @Column(name = "deleted_at").
 *
 * Tabla con eliminación LÓGICA (tiene deleted_at): el Repository filtra por deletedAt = null.
 */
@Entity                          // esta clase representa una tabla
@Table(name = "estudiantes")     // nombre EXACTO de la tabla en SQL Server (aquí es plural)
@Data                            // Lombok: genera getters, setters, toString... sin escribirlos
public class Estudiante {

    @Id                                                   // llave primaria
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // autoincremental (IDENTITY(1,1) en SQL)
    private Integer id;

    @Column(nullable = false, unique = true, length = 8)     // CHAR(8) NOT NULL UNIQUE
    private String dni;

    @Column(nullable = false, unique = true, length = 100)   // NVARCHAR(100) NOT NULL UNIQUE
    private String correo;

    @Column(nullable = false, length = 100)                  // NVARCHAR(100) NOT NULL
    private String nombres;

    @Column(nullable = false, length = 100)
    private String apellidos;

    // Eliminación lógica: NULL = activo, con fecha = "borrado" (la fila sigue en la tabla).
    // Si la tabla del caso no tiene esta columna, quita este campo.
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
