-- ============================================================
-- Vistas con JOIN (las mismas de hackaton/consultas-joins.sql).
-- Se ejecuta después de 01_matricula_cloud.sql. Cada CREATE VIEW va solo en su lote (por el GO).
-- CAMBIAR AL CASO: reemplaza por las vistas de tu caso.
-- ============================================================

USE MatriculaCloud;
GO

CREATE OR ALTER VIEW vw_matriculas_detalle AS
SELECT m.id,
       e.nombres + ' ' + e.apellidos AS estudiante,
       c.profesion AS carrera,
       CONCAT(p.anio, '-', p.ciclo) AS periodo,
       s.nombre AS sede,
       pr.nombre + ' ' + pr.apellidos AS promotor,
       m.fecha
FROM matricula m
JOIN estudiantes e ON e.id  = m.estudiantes_id
JOIN carrera c     ON c.id  = m.carrera_id
JOIN periodo p     ON p.id  = m.periodo_id
JOIN sede s        ON s.id  = m.sede_id
JOIN promotor pr   ON pr.id = m.promotor_id
WHERE m.deleted_at IS NULL;
GO

CREATE OR ALTER VIEW vw_resumen_carrera AS
SELECT c.id, c.profesion AS carrera, COUNT(m.id) AS matriculados
FROM carrera c
LEFT JOIN matricula m ON m.carrera_id = c.id AND m.deleted_at IS NULL
GROUP BY c.id, c.profesion;
GO

CREATE OR ALTER VIEW vw_cursos_detalle AS
SELECT cu.id, cu.nombre AS curso, cu.creditos, cu.horas,
       c.profesion AS carrera,
       pf.nombres + ' ' + pf.apellidos AS profesor
FROM curso cu
JOIN carrera c   ON c.id  = cu.carrera_id
JOIN profesor pf ON pf.id = cu.profesor_id
WHERE cu.deleted_at IS NULL;
GO
