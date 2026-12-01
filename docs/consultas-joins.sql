-- ============================================================
-- Práctica hackatón: consultas y vistas con JOIN (MatriculaCloud)
-- Ejecutar DESPUÉS de matricula-cloud.sql. Selecciona un bloque y pulsa F5.
-- Pista: INNER = solo coincidencias · LEFT = todo lo de la izquierda
--        "sin..." = LEFT JOIN + WHERE alias.id IS NULL
--
-- CÓMO ADAPTAR UNA CONSULTA AL CASO DEL EXAMEN
--   1. FROM la tabla principal (la que tiene las FK) con un alias corto:  FROM matricula m
--   2. Un JOIN por cada dato que pidan mostrar:   JOIN carrera c ON c.id = m.carrera_id
--      (siempre  ON tabla_hija.columna_fk = tabla_padre.id)
--   3. SELECT solo las columnas pedidas, con alias legibles:  c.profesion AS carrera
--   4. Filtros en WHERE. En tablas con eliminación lógica agrega:  m.deleted_at IS NULL
--   5. "¿Cuántos?" / "total" -> COUNT / SUM + GROUP BY (agrupa por el id y las columnas mostradas)
--   6. "Sin ..." / "aunque no tengan" -> LEFT JOIN, con el filtro deleted_at dentro del ON
--   Una vista es la misma consulta guardada:  CREATE OR ALTER VIEW vw_nombre AS SELECT ...
-- ============================================================

USE MatriculaCloud;
GO

-- ============================================================
-- 1) INNER JOIN: solo filas que coinciden
-- ============================================================

-- 1. Matrícula completa (5 tablas)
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

-- 2. Cursos con su carrera y su profesor
SELECT cu.nombre AS curso, cu.creditos, cu.horas,
       c.profesion AS carrera,
       pf.nombres + ' ' + pf.apellidos AS profesor
FROM curso cu
JOIN carrera c   ON c.id  = cu.carrera_id
JOIN profesor pf ON pf.id = cu.profesor_id
WHERE cu.deleted_at IS NULL;

-- 3. Historial de un estudiante por DNI
SELECT e.nombres, e.apellidos, c.profesion AS carrera,
       CONCAT(p.anio, '-', p.ciclo) AS periodo, s.nombre AS sede, m.fecha
FROM matricula m
JOIN estudiantes e ON e.id = m.estudiantes_id
JOIN carrera c     ON c.id = m.carrera_id
JOIN periodo p     ON p.id = m.periodo_id
JOIN sede s        ON s.id = m.sede_id
WHERE e.dni = '71000001' AND m.deleted_at IS NULL;

-- 4. Matrículas entre dos fechas
SELECT e.nombres, e.apellidos, c.profesion AS carrera, m.fecha
FROM matricula m
JOIN estudiantes e ON e.id = m.estudiantes_id
JOIN carrera c     ON c.id = m.carrera_id
WHERE m.fecha BETWEEN '2026-01-01' AND '2026-12-31'
  AND m.deleted_at IS NULL;

-- ============================================================
-- 2) INNER JOIN con GROUP BY (siempre agrupar por el id)
-- ============================================================

-- 5. Matriculados por carrera
SELECT c.profesion AS carrera, COUNT(*) AS matriculados
FROM matricula m
JOIN carrera c ON c.id = m.carrera_id
WHERE m.deleted_at IS NULL
GROUP BY c.id, c.profesion
ORDER BY matriculados DESC;

-- 6. Matriculados por sede
SELECT s.nombre AS sede, s.ciudad, COUNT(*) AS matriculados
FROM matricula m
JOIN sede s ON s.id = m.sede_id
WHERE m.deleted_at IS NULL
GROUP BY s.id, s.nombre, s.ciudad;

-- 7. Matriculados por periodo
SELECT CONCAT(p.anio, '-', p.ciclo) AS periodo, COUNT(*) AS matriculados
FROM matricula m
JOIN periodo p ON p.id = m.periodo_id
WHERE m.deleted_at IS NULL
GROUP BY p.id, p.anio, p.ciclo;

-- 8. Promotor con más matrículas
SELECT TOP 1 pr.nombre + ' ' + pr.apellidos AS promotor, COUNT(*) AS total
FROM matricula m
JOIN promotor pr ON pr.id = m.promotor_id
WHERE m.deleted_at IS NULL
GROUP BY pr.id, pr.nombre, pr.apellidos
ORDER BY total DESC;

-- 9. Horas y créditos totales por carrera
SELECT c.profesion AS carrera, COUNT(cu.id) AS cursos,
       SUM(cu.horas) AS total_horas, SUM(cu.creditos) AS total_creditos
FROM curso cu
JOIN carrera c ON c.id = cu.carrera_id
WHERE cu.deleted_at IS NULL
GROUP BY c.id, c.profesion;

-- 10. Estudiantes matriculados en más de una carrera (HAVING)
SELECT e.nombres, e.apellidos, COUNT(*) AS carreras
FROM matricula m
JOIN estudiantes e ON e.id = m.estudiantes_id
WHERE m.deleted_at IS NULL
GROUP BY e.id, e.nombres, e.apellidos
HAVING COUNT(*) > 1;

-- ============================================================
-- 3) LEFT JOIN: todo lo de la izquierda, coincida o no
--    El filtro deleted_at va en el ON (si va en el WHERE, el LEFT se vuelve INNER)
-- ============================================================

-- 11. Estudiantes SIN matrícula
SELECT e.id, e.nombres, e.apellidos
FROM estudiantes e
LEFT JOIN matricula m ON m.estudiantes_id = e.id AND m.deleted_at IS NULL
WHERE m.id IS NULL AND e.deleted_at IS NULL;

-- 12. Todas las carreras con su total de matrículas (incluye las de 0)
SELECT c.profesion AS carrera, COUNT(m.id) AS matriculados
FROM carrera c
LEFT JOIN matricula m ON m.carrera_id = c.id AND m.deleted_at IS NULL
GROUP BY c.id, c.profesion;

-- 13. Carreras SIN cursos
SELECT c.profesion
FROM carrera c
LEFT JOIN curso cu ON cu.carrera_id = c.id AND cu.deleted_at IS NULL
WHERE cu.id IS NULL;

-- 14. Profesores SIN cursos asignados
SELECT pf.nombres, pf.apellidos
FROM profesor pf
LEFT JOIN curso cu ON cu.profesor_id = pf.id AND cu.deleted_at IS NULL
WHERE cu.id IS NULL;

-- ============================================================
-- 4) RIGHT, FULL, CROSS y self join
-- ============================================================

-- 15. RIGHT JOIN: todas las carreras, con su curso si lo tienen
SELECT c.profesion AS carrera, cu.nombre AS curso
FROM curso cu
RIGHT JOIN carrera c ON c.id = cu.carrera_id;

-- 16. FULL OUTER JOIN: todas las carreras y todos los cursos, coincidan o no
SELECT c.profesion AS carrera, cu.nombre AS curso
FROM carrera c
FULL OUTER JOIN curso cu ON cu.carrera_id = c.id;

-- 17. CROSS JOIN: todas las combinaciones periodo x sede
SELECT CONCAT(p.anio, '-', p.ciclo) AS periodo, s.nombre AS sede
FROM periodo p
CROSS JOIN sede s;

-- 18. Self join: parejas de compañeros (misma carrera y periodo)
SELECT e1.nombres + ' ' + e1.apellidos AS estudiante_1,
       e2.nombres + ' ' + e2.apellidos AS estudiante_2,
       c.profesion AS carrera
FROM matricula m1
JOIN matricula m2   ON m2.carrera_id = m1.carrera_id
                   AND m2.periodo_id = m1.periodo_id
                   AND m1.estudiantes_id < m2.estudiantes_id
JOIN estudiantes e1 ON e1.id = m1.estudiantes_id
JOIN estudiantes e2 ON e2.id = m2.estudiantes_id
JOIN carrera c      ON c.id  = m1.carrera_id
WHERE m1.deleted_at IS NULL AND m2.deleted_at IS NULL;

-- ============================================================
-- 5) Subconsultas (alternativa a un JOIN)
-- ============================================================

-- 19. Estudiantes de una carrera, con IN
SELECT e.nombres, e.apellidos
FROM estudiantes e
WHERE e.id IN (SELECT m.estudiantes_id FROM matricula m
               WHERE m.carrera_id = 1 AND m.deleted_at IS NULL);

-- 20. Lo mismo con EXISTS
SELECT e.nombres, e.apellidos
FROM estudiantes e
WHERE EXISTS (SELECT 1 FROM matricula m
              WHERE m.estudiantes_id = e.id AND m.carrera_id = 1 AND m.deleted_at IS NULL);
GO

-- ============================================================
-- 6) VISTAS (CREATE OR ALTER: se puede volver a ejecutar)
--    Cada una debe ir sola en su lote, por eso el GO.
-- ============================================================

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

-- Uso de las vistas (se consultan como una tabla)
SELECT * FROM vw_matriculas_detalle;
SELECT * FROM vw_matriculas_detalle WHERE sede = N'Sede Central';
SELECT * FROM vw_resumen_carrera ORDER BY matriculados DESC;
SELECT * FROM vw_cursos_detalle;
