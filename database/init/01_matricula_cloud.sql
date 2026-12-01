-- ============================================================
-- Práctica para la hackatón: caso "Matrícula Cloud 360"
-- Solo para practicar. No afecta al sistema real (ASE252S3_T04-be).
--
-- ESTRUCTURA DEL SCRIPT (el mismo orden sirve para cualquier caso):
--   1) CREATE DATABASE + USE
--   2) Tablas SIN llaves foráneas (sede, estudiantes, carrera, profesor, promotor, periodo)
--   3) Tablas CON llaves foráneas (curso, matricula): se crean DESPUÉS de las tablas a las que apuntan
--   4) Datos de prueba: primero las tablas padre y al final las que tienen FK
--   5) Pruebas de restricciones (deben fallar) y eliminación lógica
--   6) Consultas JOIN
--
-- GUÍA RÁPIDA DE RESTRICCIONES
--   PRIMARY KEY .......... id INT IDENTITY(1,1) PRIMARY KEY            (autoincremental)
--   NOT NULL ............. obligatorio
--   UNIQUE ............... no se repite:  dni CHAR(8) NOT NULL UNIQUE
--   UNIQUE compuesto ..... UNIQUE (estudiante_id, carrera_id, periodo_id)  (no se repite la combinación)
--   DEFAULT .............. valor por defecto:  creditos TINYINT NOT NULL DEFAULT 3
--   CHECK ................ regla del valor:  CHECK (creditos BETWEEN 1 AND 8)
--   FOREIGN KEY .......... CONSTRAINT FK_hija_padre FOREIGN KEY (padre_id) REFERENCES padre (id)
--   Eliminación lógica ... deleted_at DATETIME2 NULL   (NULL = activo)
--
-- TIPOS: texto -> NVARCHAR(n) | DNI -> CHAR(8) | enteros -> INT, SMALLINT, TINYINT
--        fecha -> DATE | fecha y hora -> DATETIME2 | decimales -> DECIMAL(10,2) | sí/no -> BIT
--
-- SI TE FALTA UNA COLUMNA (con la tabla ya creada y con datos):
--   ALTER TABLE matricula ADD deleted_at DATETIME2 NULL;
--   ALTER TABLE matricula ADD fecha DATE NOT NULL CONSTRAINT DF_matricula_fecha DEFAULT CAST(SYSDATETIME() AS DATE);
--   (ALTER TABLE ... ADD va DESPUÉS del CREATE TABLE y no borra los datos existentes)
-- ============================================================

CREATE DATABASE MatriculaCloud;
GO
USE MatriculaCloud;
GO

-- ============================================================
-- 1) TABLAS SIN LLAVES FORÁNEAS
-- ============================================================

CREATE TABLE sede (
    id     INT IDENTITY(1,1) PRIMARY KEY,
    nombre NVARCHAR(80) NOT NULL UNIQUE,
    ciudad NVARCHAR(50) NOT NULL              -- sin UNIQUE: dos sedes pueden estar en la misma ciudad
);

CREATE TABLE estudiantes (
    id         INT IDENTITY(1,1) PRIMARY KEY,
    dni        CHAR(8) NOT NULL UNIQUE,
    correo     NVARCHAR(100) NOT NULL UNIQUE,
    nombres    NVARCHAR(100) NOT NULL,
    apellidos  NVARCHAR(100) NOT NULL,
    deleted_at DATETIME2 NULL                 -- eliminación lógica
);

CREATE TABLE carrera (
    id        INT IDENTITY(1,1) PRIMARY KEY,
    profesion NVARCHAR(100) NOT NULL UNIQUE   -- no hay dos carreras con el mismo nombre
);

CREATE TABLE profesor (
    id        INT IDENTITY(1,1) PRIMARY KEY,
    nombres   NVARCHAR(100) NOT NULL,         -- sin UNIQUE: varias personas pueden llamarse igual
    apellidos NVARCHAR(100) NOT NULL,
    dni       CHAR(8) NOT NULL UNIQUE         -- lo que identifica a la persona es el DNI
);

CREATE TABLE promotor (
    id         INT IDENTITY(1,1) PRIMARY KEY,
    nombre     NVARCHAR(100) NOT NULL,        -- OJO: aquí es "nombre" (singular)
    apellidos  NVARCHAR(100) NOT NULL,
    dni        CHAR(8) NOT NULL UNIQUE,
    deleted_at DATETIME2 NULL
);

CREATE TABLE periodo (
    id         INT IDENTITY(1,1) PRIMARY KEY,
    anio       SMALLINT NOT NULL,
    ciclo      TINYINT NOT NULL,
    created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),   -- la pone SQL Server al insertar
    updated_at DATETIME2 NULL,
    deleted_at DATETIME2 NULL,

    CONSTRAINT CK_periodo_anio  CHECK (anio BETWEEN 2000 AND 2100),
    CONSTRAINT CK_periodo_ciclo CHECK (ciclo IN (1, 2)),
    CONSTRAINT UQ_periodo_anio_ciclo UNIQUE (anio, ciclo)  -- puede repetirse el año, pero no año + ciclo
);

-- ============================================================
-- 2) TABLAS CON LLAVES FORÁNEAS (después de las tablas a las que apuntan)
-- ============================================================

CREATE TABLE curso (
    id          INT IDENTITY(1,1) PRIMARY KEY,
    nombre      NVARCHAR(100) NOT NULL,
    creditos    TINYINT NOT NULL DEFAULT 3,   -- si no se indica, vale 3
    horas       TINYINT NOT NULL,
    carrera_id  INT NOT NULL,                 -- FK: a qué carrera pertenece
    profesor_id INT NOT NULL,                 -- FK: quién lo dicta
    deleted_at  DATETIME2 NULL,

    CONSTRAINT FK_curso_carrera  FOREIGN KEY (carrera_id)  REFERENCES carrera (id),
    CONSTRAINT FK_curso_profesor FOREIGN KEY (profesor_id) REFERENCES profesor (id),
    CONSTRAINT CK_curso_creditos CHECK (creditos BETWEEN 1 AND 8),
    CONSTRAINT UQ_curso_carrera_nombre UNIQUE (carrera_id, nombre)   -- una carrera no repite el nombre de un curso
);

CREATE TABLE matricula (
    id             INT IDENTITY(1,1) PRIMARY KEY,
    estudiantes_id INT NOT NULL,              -- las 5 FK son NOT NULL: toda matrícula tiene todos sus datos
    carrera_id     INT NOT NULL,
    promotor_id    INT NOT NULL,
    sede_id        INT NOT NULL,
    periodo_id     INT NOT NULL,
    fecha          DATE NOT NULL DEFAULT CAST(SYSDATETIME() AS DATE),
    deleted_at     DATETIME2 NULL,

    CONSTRAINT FK_matricula_carrera     FOREIGN KEY (carrera_id)     REFERENCES carrera (id),
    CONSTRAINT FK_matricula_promotor    FOREIGN KEY (promotor_id)    REFERENCES promotor (id),
    CONSTRAINT FK_matricula_sede        FOREIGN KEY (sede_id)        REFERENCES sede (id),
    CONSTRAINT FK_matricula_estudiantes FOREIGN KEY (estudiantes_id) REFERENCES estudiantes (id),
    CONSTRAINT FK_matricula_periodo     FOREIGN KEY (periodo_id)     REFERENCES periodo (id),
    -- Evita la doble matrícula: el mismo estudiante en la misma carrera y periodo
    CONSTRAINT UQ_matricula_estudiante_carrera_periodo UNIQUE (estudiantes_id, carrera_id, periodo_id)
);
GO

-- ============================================================
-- 3) DATOS DE PRUEBA
--    Orden: primero las tablas padre; matricula y curso al final (necesitan que existan sus ids).
--    Los ids son 1, 2, 3... en el orden en que se insertan.
-- ============================================================

INSERT INTO sede (nombre, ciudad) VALUES
(N'Sede Central', N'Lima'),
(N'Sede Norte',   N'Trujillo'),
(N'Sede Sur',     N'Arequipa');

INSERT INTO carrera (profesion) VALUES
(N'Desarrollo de Software'),
(N'Contabilidad'),
(N'Enfermería');

INSERT INTO periodo (anio, ciclo) VALUES (2026, 1), (2026, 2);

INSERT INTO promotor (nombre, apellidos, dni) VALUES
(N'Lucía',  N'Paredes', '70000001'),
(N'Marcos', N'Soto',    '70000002');

INSERT INTO profesor (nombres, apellidos, dni) VALUES
(N'Carlos', N'Ramos',  '40111222'),
(N'Elena',  N'Vargas', '40111333');

-- curso: carrera_id y profesor_id deben existir ya (1 = Desarrollo de Software, profesor 1 = Carlos...)
INSERT INTO curso (nombre, horas, carrera_id, profesor_id) VALUES
(N'Base de Datos',  4, 1, 1),
(N'Programación',   6, 1, 2),
(N'Contabilidad I', 4, 2, 2);

-- Los 10 estudiantes (el DNI y el correo no se pueden repetir)
INSERT INTO estudiantes (dni, correo, nombres, apellidos) VALUES
('71000001', N'ana.diaz@mail.com',     N'Ana',    N'Díaz Rojas'),
('71000002', N'luis.perez@mail.com',   N'Luis',   N'Pérez Soto'),
('71000003', N'marta.lopez@mail.com',  N'Marta',  N'López Vega'),
('71000004', N'jose.rios@mail.com',    N'José',   N'Ríos León'),
('71000005', N'sofia.mena@mail.com',   N'Sofía',  N'Mena Cruz'),
('71000006', N'diego.torres@mail.com', N'Diego',  N'Torres Gil'),
('71000007', N'paula.cano@mail.com',   N'Paula',  N'Cano Ruiz'),
('71000008', N'raul.vega@mail.com',    N'Raúl',   N'Vega Salas'),
('71000009', N'carla.ortiz@mail.com',  N'Carla',  N'Ortiz Luna'),
('71000010', N'pablo.diaz@mail.com',   N'Pablo',  N'Díaz Paz');

-- matricula: (estudiante, carrera, periodo, promotor, sede) -> la fecha se llena sola con el DEFAULT
INSERT INTO matricula (estudiantes_id, carrera_id, periodo_id, promotor_id, sede_id) VALUES
(1, 1, 1, 1, 1),
(2, 1, 1, 1, 1),
(3, 2, 1, 2, 2),
(4, 3, 2, 2, 3),
(5, 1, 2, 1, 1);

-- ============================================================
-- 4) PRUEBAS DE RESTRICCIONES (deben fallar). Descomenta y ejecuta una a una.
-- ============================================================

-- UNIQUE: el estudiante 1 ya está en esa carrera y periodo
-- INSERT INTO matricula (estudiantes_id, carrera_id, periodo_id, promotor_id, sede_id) VALUES (1, 1, 1, 2, 2);

-- FK: la sede 99 no existe
-- INSERT INTO matricula (estudiantes_id, carrera_id, periodo_id, promotor_id, sede_id) VALUES (6, 1, 1, 1, 99);

-- CHECK: el ciclo solo puede ser 1 o 2
-- INSERT INTO periodo (anio, ciclo) VALUES (2027, 3);

-- ============================================================
-- 5) ACTUALIZAR / ELIMINACIÓN LÓGICA
--    Lógica = no se borra la fila, solo se marca deleted_at. Los listados filtran deleted_at IS NULL.
-- ============================================================

-- UPDATE estudiantes SET correo = N'ana.nuevo@mail.com' WHERE id = 1;
-- UPDATE matricula SET deleted_at = SYSDATETIME() WHERE id = 5;          -- eliminar lógico
-- UPDATE matricula SET deleted_at = NULL WHERE id = 5;                   -- restaurar
-- SELECT COUNT(*) FROM matricula WHERE deleted_at IS NULL;               -- solo las activas
-- DELETE FROM carrera WHERE id = 99;                                     -- eliminación física (borra la fila)

-- ============================================================
-- 6) JOIN (más consultas y vistas en consultas-joins.sql)
--    Regla: se une cada tabla por su FK -> ON tabla_hija.fk = tabla_padre.id
-- ============================================================

SELECT e.nombres, e.apellidos, c.profesion AS carrera, p.anio, p.ciclo,
       s.nombre AS sede, pr.nombre AS promotor, m.fecha
FROM matricula m
JOIN estudiantes e ON e.id  = m.estudiantes_id
JOIN carrera c     ON c.id  = m.carrera_id
JOIN promotor pr   ON pr.id = m.promotor_id
JOIN sede s        ON s.id  = m.sede_id
JOIN periodo p     ON p.id  = m.periodo_id
WHERE m.deleted_at IS NULL;

-- Cantidad de matriculados por carrera (GROUP BY por el id)
SELECT c.profesion, COUNT(m.id) AS matriculados
FROM carrera c
LEFT JOIN matricula m ON m.carrera_id = c.id
GROUP BY c.id, c.profesion;
