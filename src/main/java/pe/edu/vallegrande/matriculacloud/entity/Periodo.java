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
 * ENTITY de la tabla periodo (explicación completa de las anotaciones en Estudiante.java).
 * Novedades de esta tabla:
 *   - SMALLINT y TINYINT se mapean a Short.
 *   - Tiene 3 fechas de control: created_at (la pone SQL), updated_at (la pone el Service) y deleted_at.
 *   - El UNIQUE (anio, ciclo) y el CHECK del ciclo (1 o 2) viven en SQL; Java no los repite.
 */
@Entity
@Table(name = "periodo")
@Data
public class Periodo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)                 // SMALLINT NOT NULL
    private Short anio;

    @Column(nullable = false)                 // TINYINT NOT NULL (CHECK 1 o 2 en SQL)
    private Short ciclo;

    // created_at tiene DEFAULT SYSDATETIME() en SQL. Con insertable = false Hibernate NO envía esta
    // columna al insertar y SQL Server aplica su DEFAULT. Si la enviara como null, fallaría el NOT NULL.
    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    // NULL al crear. PeriodoService.actualizar() le pone la fecha al editar.
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // Eliminación lógica: NULL = activo
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
