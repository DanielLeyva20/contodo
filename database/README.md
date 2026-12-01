# Guía de bases de datos (SQL Server) — aprender `CREATE TABLE`, llaves foráneas, restricciones, JOINs y vistas

Guía práctica para aprender **SQL Server (T-SQL)** de cero a lo que pide la hackatón: crear y borrar tablas, llaves primarias y foráneas, restricciones, insertar, modificar y eliminar (también lógicamente), `JOIN`s, vistas, y más.

- **Todos los ejemplos se ejecutaron en un SQL Server 2022 real**, y los **resultados que ves son la salida verdadera**, no inventada.
- Se aprende sobre una base de práctica llamada **`PracticaSQL`**, que se construye **paso a paso**: sigue las secciones **en orden** y copia cada recuadro a SSMS.
- Al final tienes ejercicios con solución, una hoja de referencia rápida y una plantilla para un caso nuevo.

> Los recuadros **`Resultado`** muestran lo que devuelve cada consulta. Los marcados como **error esperado** fallan a propósito: es la forma de ver cómo se comporta una restricción. Los mensajes de error se muestran **en inglés** porque así los devuelve este SQL Server; en tu SSMS pueden aparecer en español.

## Contenido

0. [Cómo practicar](#0-cómo-practicar) · 1. [Conceptos](#1-conceptos-en-2-minutos) · 2. [Tipos de datos](#2-tipos-de-datos-más-usados) · 3. [Crear la base](#3-crear-y-borrar-una-base-de-datos) · 4. [CREATE TABLE](#4-create-table)
5. [Restricciones](#5-restricciones-constraints) · 6. [Llaves foráneas](#6-llaves-foráneas) · 7. [INSERT, UPDATE, DELETE, SELECT](#7-insert-update-delete-y-select) · 8. [ALTER TABLE](#8-alter-table) · 9. [DROP y TRUNCATE](#9-drop-table-y-truncate)
10. [JOINs](#10-joins) · 11. [Vistas](#11-vistas) · 12. [Funciones útiles](#12-funciones-útiles) · 13. [Transacciones](#13-transacciones-y-trycatch) · 14. [Índices](#14-índices) · 15. [Procedimientos](#15-procedimientos-almacenados)
16. [Errores frecuentes](#16-errores-frecuentes-y-cómo-se-arreglan) · 17. [Hoja de referencia](#17-hoja-de-referencia-rápida) · 18. [Caso nuevo](#18-cómo-armar-la-base-de-un-caso-nuevo) · 19. [Ejercicios](#19-ejercicios-con-solución) · 20. [Limpieza](#20-limpieza)

---

## 0. Cómo practicar

**Necesitas un SQL Server y un programa para escribir consultas** (SSMS).

| Opción | Cómo |
|---|---|
| **Con Docker** (la que usa este proyecto) | `docker run -d --name sqlserver-practica -e ACCEPT_EULA=Y -e MSSQL_SA_PASSWORD=Admin12345 -p 1450:1433 mcr.microsoft.com/mssql/server:2022-latest` |
| Con el proyecto completo | En la carpeta del proyecto: `docker compose up -d sqlserver db-init` (ya trae la base `MatriculaCloud`) |

**Conectar desde SSMS:** Servidor `localhost,1450` · Autenticación *SQL Server* · usuario `sa` · contraseña `Admin12345` · en *Opciones → Propiedades de conexión* marca **Confiar en el certificado del servidor**.

**Cómo ejecutar:** escribe o pega el código, **selecciónalo** con el mouse y pulsa **F5** (si no seleccionas nada, ejecuta todo el archivo). Reglas básicas:

| Regla | Ejemplo |
|---|---|
| Los textos van entre **comillas simples** | `'hola'` |
| Para textos con tildes o ñ, antepón **`N`** y usa `NVARCHAR` | `N'Enfermería'` |
| Comentario de una línea / de varias | `-- texto` · `/* texto */` |
| `GO` separa **lotes** (no es SQL, lo entiende SSMS). Algunas sentencias, como `CREATE VIEW`, deben ir solas en su lote | `GO` |
| Las fechas se escriben en formato **`'AAAA-MM-DD'`** (funciona en cualquier idioma) | `'2026-03-14'` |
| Mayúsculas y minúsculas en las palabras clave no importan; por orden se escriben en mayúscula | `SELECT`, `FROM` |

---

## 1. Conceptos en 2 minutos

| Palabra | Qué es | Ejemplo |
|---|---|---|
| **Base de datos** | Un contenedor con todas las tablas de un sistema | `PracticaSQL` |
| **Tabla** | Una lista de cosas del mismo tipo | `estudiante` |
| **Fila / registro** | Un elemento de la tabla | Ana Díaz |
| **Columna / campo** | Un dato de cada fila | `correo` |
| **Llave primaria (PK)** | Columna que **identifica** cada fila: no se repite ni queda vacía | `id` |
| **Llave foránea (FK)** | Columna que **apunta** a la llave primaria de otra tabla | `curso.carrera_id` |
| **Restricción (constraint)** | Regla que la base hace cumplir sola | `UNIQUE`, `CHECK`... |
| **Vista** | Una consulta guardada con nombre, que se usa como una tabla | `vw_matriculas_detalle` |
| **`NULL`** | "Sin valor" (no es 0 ni texto vacío) | `nota` sin poner |

> Se oye decir "contracciones" para las **restricciones**: el término correcto en español es *restricciones* (en inglés, *constraints*).

**Relaciones entre tablas**

| Tipo | Significa | Ejemplo | Cómo se arma |
|---|---|---|---|
| **1 a N** | Una fila de A se relaciona con muchas de B | una carrera tiene muchos cursos | FK en la tabla "muchos" (`curso.carrera_id`) |
| **N a N** | Muchas de A con muchas de B | un estudiante cursa muchos cursos y un curso tiene muchos estudiantes | Una **tabla intermedia** con dos FK (`matricula`) |

**Tablas maestras y transaccionales:** las **maestras** nombran cosas que existen (`estudiante`, `curso`, `carrera`); la **transaccional** registra algo que ocurrió en una fecha y une varias maestras (`matricula`).

**La base de práctica que vamos a construir:**

```text
carrera 1───N curso N───1 profesor
                  │
                  N
               matricula N───1 estudiante          (matricula = tabla intermedia, N a N)
```

---

## 2. Tipos de datos más usados

| Tipo | Para qué | Ejemplo |
|---|---|---|
| `INT` | Números enteros (hasta ~2 mil millones) | `id`, cantidades |
| `SMALLINT` / `TINYINT` | Enteros pequeños (hasta 32 767 / de 0 a 255) | año, ciclo, créditos, nota |
| `BIGINT` | Enteros muy grandes | contadores enormes |
| `DECIMAL(10,2)` | Números con decimales exactos (10 dígitos, 2 decimales) | precios, promedios |
| `BIT` | Verdadero / falso (`1` / `0`) | `activo` |
| `CHAR(n)` | Texto de largo **fijo** | DNI `CHAR(8)` |
| `VARCHAR(n)` | Texto de largo variable, sin tildes especiales | códigos |
| `NVARCHAR(n)` | Texto de largo variable **con tildes, ñ y cualquier idioma** | nombres, correos |
| `DATE` | Solo fecha | `'2026-03-14'` |
| `DATETIME2` | Fecha y hora | `deleted_at` |

Regla práctica: nombres y textos en `NVARCHAR`, el DNI en `CHAR(8)`, identificadores en `INT`, fechas en `DATE` o `DATETIME2`.

---

## 3. Crear y borrar una base de datos

```sql
CREATE DATABASE PracticaSQL;
GO
```

`USE` cambia a esa base. **Todo lo que sigue se ejecuta dentro de `PracticaSQL`**, así que empieza tu archivo con:

```sql
USE PracticaSQL;
GO
SELECT DB_NAME() AS base_actual;
```

**Resultado:**

```text
base_actual
-----------
PracticaSQL

(1 fila)
```

- Si intentas crear una base que **ya existe**, da error:

```sql
CREATE DATABASE PracticaSQL;
```

**Resultado (error esperado):**

```text
Msg 1801, Level 16, State 3, Line 1
Database 'PracticaSQL' already exists. Choose a different database name.
```

- Para **borrar** una base: `DROP DATABASE PracticaSQL;` (se hace al final de esta guía, en la sección 20). No puedes borrar la base en la que estás: primero `USE master;`.
- Si dice *"cannot drop database because it is currently in use"* hay otra conexión abierta (por ejemplo otra pestaña): ver la sección 20.

---

## 4. CREATE TABLE

La forma general:

```sql
CREATE TABLE nombre_tabla (
    columna1  TIPO  [restricciones de la columna],
    columna2  TIPO  [restricciones de la columna],
    [CONSTRAINT nombre  RESTRICCIÓN  (columnas)]      -- restricciones de la tabla
);
```

Empezamos con la tabla más simple, **`carrera`**:

```sql
CREATE TABLE carrera (
    id     INT IDENTITY(1,1) PRIMARY KEY,
    nombre NVARCHAR(100) NOT NULL
);
```

| Parte | Qué hace |
|---|---|
| `id INT` | Columna de números enteros |
| `IDENTITY(1,1)` | **Autonumérica**: empieza en 1 y suma 1 con cada fila. No la escribes al insertar |
| `PRIMARY KEY` | Es la llave primaria: identifica cada fila |
| `nombre NVARCHAR(100)` | Texto de hasta 100 caracteres |
| `NOT NULL` | Es obligatoria: no puede quedar vacía |

Para ver cómo quedó la tabla:

```sql
SELECT COLUMN_NAME AS columna, DATA_TYPE AS tipo, CHARACTER_MAXIMUM_LENGTH AS largo, IS_NULLABLE AS acepta_null
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_NAME = 'carrera'
ORDER BY ORDINAL_POSITION;
```

**Resultado:**

```text
columna | tipo     | largo | acepta_null
--------+----------+-------+------------
id      | int      |  NULL | NO
nombre  | nvarchar |   100 | NO

(2 filas)
```

Insertamos las primeras filas y las miramos:

```sql
INSERT INTO carrera (nombre) VALUES
    (N'Desarrollo de Software'),
    (N'Contabilidad'),
    (N'Enfermería');

SELECT * FROM carrera;
```

**Resultado:**

```text
id | nombre
---+-----------------------
 1 | Desarrollo de Software
 2 | Contabilidad
 3 | Enfermería

(3 filas)
```

> **`IDENTITY`**: el número sigue contando aunque borres filas (no se "reutilizan" ids) e incluso aunque un `INSERT` **falle**: por eso a veces verás huecos (1, 2, 5...). Es normal.

---

## 5. Restricciones (constraints)

Son **reglas que la base de datos hace cumplir sola**, sin que el programa tenga que revisar nada.

| Restricción | Regla | Ejemplo |
|---|---|---|
| `PRIMARY KEY` | Identifica la fila: único y obligatorio | `id` |
| `NOT NULL` | La columna no puede quedar vacía | `nombres` |
| `UNIQUE` | El valor no se repite en la tabla | `dni`, `correo` |
| `CHECK` | El valor debe cumplir una condición | `creditos BETWEEN 1 AND 8` |
| `DEFAULT` | Valor que se pone si no se indica ninguno | `creditos` = 3 |
| `FOREIGN KEY` | El valor debe existir en otra tabla | `carrera_id` |

**Ponles nombre** con `CONSTRAINT nombre` (`PK_`, `UQ_`, `CK_`, `DF_`, `FK_` + tabla + columna): así el mensaje de error dice cuál se rompió y puedes borrarla después.

### 5.1 `UNIQUE`: agregarla a una tabla que ya existe

`carrera` se creó sin `UNIQUE`. Con `ALTER TABLE` se agrega:

```sql
ALTER TABLE carrera ADD CONSTRAINT UQ_carrera_nombre UNIQUE (nombre);
```

Ahora no se pueden repetir carreras:

```sql
INSERT INTO carrera (nombre) VALUES (N'Contabilidad');
```

**Resultado (error esperado):**

```text
Msg 2627, Level 14, State 1, Line 1
Violation of UNIQUE KEY constraint 'UQ_carrera_nombre'. Cannot insert duplicate key in object 'dbo.carrera'. The duplicate key value is (Contabilidad).
The statement has been terminated.
```

### 5.2 Una tabla con varias restricciones: `estudiante`

```sql
CREATE TABLE estudiante (
    id               INT IDENTITY(1,1) PRIMARY KEY,
    dni              CHAR(8)       NOT NULL,
    nombres          NVARCHAR(100) NOT NULL,
    apellidos        NVARCHAR(100) NOT NULL,
    correo           NVARCHAR(100) NOT NULL,
    fecha_nacimiento DATE          NULL,
    deleted_at       DATETIME2     NULL,          -- eliminación lógica: NULL = activo

    CONSTRAINT UQ_estudiante_dni    UNIQUE (dni),
    CONSTRAINT UQ_estudiante_correo UNIQUE (correo),
    CONSTRAINT CK_estudiante_dni    CHECK (dni NOT LIKE '%[^0-9]%' AND LEN(dni) = 8)
);
```

El `CHECK` dice: el DNI no puede tener ningún carácter que **no** sea un dígito (`NOT LIKE '%[^0-9]%'`) y debe medir 8. Insertamos 6 estudiantes:

```sql
INSERT INTO estudiante (dni, nombres, apellidos, correo, fecha_nacimiento) VALUES
    ('71000001', N'Ana',   N'Díaz Rojas',  'ana.diaz@mail.com',     '2005-03-14'),
    ('71000002', N'Luis',  N'Pérez Soto',  'luis.perez@mail.com',   '2004-07-02'),
    ('71000003', N'Marta', N'López Vega',  'marta.lopez@mail.com',  '2006-11-30'),
    ('71000004', N'José',  N'Ríos León',   'jose.rios@mail.com',    NULL),
    ('71000005', N'Sofía', N'Mena Cruz',   'sofia.mena@mail.com',   '2005-01-21'),
    ('71000006', N'Diego', N'Torres Gil',  'diego.torres@mail.com', '2003-09-09');

SELECT id, dni, nombres, apellidos, fecha_nacimiento FROM estudiante;
```

**Resultado:**

```text
id | dni      | nombres | apellidos  | fecha_nacimiento
---+----------+---------+------------+-----------------
 1 | 71000001 | Ana     | Díaz Rojas | 2005-03-14
 2 | 71000002 | Luis    | Pérez Soto | 2004-07-02
 3 | 71000003 | Marta   | López Vega | 2006-11-30
 4 | 71000004 | José    | Ríos León  | NULL
 5 | 71000005 | Sofía   | Mena Cruz  | 2005-01-21
 6 | 71000006 | Diego   | Torres Gil | 2003-09-09

(6 filas)
```

Ahora **rompemos las reglas a propósito**, una por una.

**`NOT NULL`** — falta el correo, que es obligatorio:

```sql
INSERT INTO estudiante (dni, nombres, apellidos) VALUES ('71000099', N'Sin', N'Correo');
```

**Resultado (error esperado):**

```text
Msg 515, Level 16, State 2, Line 1
Cannot insert the value NULL into column 'correo', table 'PracticaSQL.dbo.estudiante'; column does not allow nulls. INSERT fails.
The statement has been terminated.
```

**`UNIQUE`** — el DNI ya existe:

```sql
INSERT INTO estudiante (dni, nombres, apellidos, correo) VALUES ('71000001', N'Otro', N'Ana', 'otra@mail.com');
```

**Resultado (error esperado):**

```text
Msg 2627, Level 14, State 1, Line 1
Violation of UNIQUE KEY constraint 'UQ_estudiante_dni'. Cannot insert duplicate key in object 'dbo.estudiante'. The duplicate key value is (71000001).
The statement has been terminated.
```

**`CHECK`** — el DNI trae letras:

```sql
INSERT INTO estudiante (dni, nombres, apellidos, correo) VALUES ('ABC12345', N'Letras', N'Mal', 'letras@mail.com');
```

**Resultado (error esperado):**

```text
Msg 547, Level 16, State 1, Line 1
The INSERT statement conflicted with the CHECK constraint "CK_estudiante_dni". The conflict occurred in database "PracticaSQL", table "dbo.estudiante", column 'dni'.
The statement has been terminated.
```

> Fíjate en que los tres errores los lanza **la base de datos**, aunque el programa no valide nada. Por eso las restricciones son tan importantes.

### 5.3 `profesor` y una `UNIQUE` en línea

```sql
CREATE TABLE profesor (
    id        INT IDENTITY(1,1) PRIMARY KEY,
    nombres   NVARCHAR(100) NOT NULL,
    apellidos NVARCHAR(100) NOT NULL,
    dni       CHAR(8)       NOT NULL UNIQUE
);

INSERT INTO profesor (nombres, apellidos, dni) VALUES
    (N'Carlos', N'Ramos',  '40111222'),
    (N'Elena',  N'Vargas', '40111333'),
    (N'Mario',  N'Quispe', '40111444');

SELECT * FROM profesor;
```

**Resultado:**

```text
id | nombres | apellidos | dni
---+---------+-----------+---------
 1 | Carlos  | Ramos     | 40111222
 2 | Elena   | Vargas    | 40111333
 3 | Mario   | Quispe    | 40111444

(3 filas)
```

> Aquí `UNIQUE` va **sin nombre** (en la misma línea de la columna): funciona, pero SQL Server le inventa un nombre largo e ilegible (algo como `UQ__profesor__` seguido de letras y números al azar). Con `CONSTRAINT nombre` es más fácil de leer y de borrar.

---

## 6. Llaves foráneas

Una **llave foránea** hace que una columna solo acepte valores que **existan** en otra tabla. Así no puede haber un curso de una carrera que no existe.

```sql
CONSTRAINT FK_curso_carrera  FOREIGN KEY (carrera_id)  REFERENCES carrera (id)
--         nombre             columna de ESTA tabla      tabla y columna a la que apunta
```

**Regla de orden:** la tabla a la que apuntas debe existir **antes**. Se crean primero las tablas padre (`carrera`, `profesor`) y después las hijas (`curso`).

### 6.1 `curso`: dos llaves foráneas, `CHECK`, `DEFAULT` y `UNIQUE` compuesta

```sql
CREATE TABLE curso (
    id          INT IDENTITY(1,1) PRIMARY KEY,
    nombre      NVARCHAR(100) NOT NULL,
    creditos    TINYINT       NOT NULL CONSTRAINT DF_curso_creditos DEFAULT 3,
    carrera_id  INT           NOT NULL,                 -- obligatoria: todo curso tiene carrera
    profesor_id INT           NULL,                     -- opcional: puede no tener profesor aún

    CONSTRAINT FK_curso_carrera  FOREIGN KEY (carrera_id)  REFERENCES carrera (id),
    CONSTRAINT FK_curso_profesor FOREIGN KEY (profesor_id) REFERENCES profesor (id),
    CONSTRAINT CK_curso_creditos CHECK (creditos BETWEEN 1 AND 8),
    CONSTRAINT UQ_curso_carrera_nombre UNIQUE (carrera_id, nombre)   -- UNIQUE COMPUESTA
);
```

- `profesor_id INT NULL` → la relación es **opcional**; `carrera_id INT NOT NULL` → es **obligatoria**.
- `UNIQUE (carrera_id, nombre)`: lo que no se repite es la **pareja**: dos carreras pueden tener un curso con el mismo nombre, pero una carrera no.

Insertamos cursos (el tercero no indica `creditos`: toma el `DEFAULT` 3):

```sql
INSERT INTO curso (nombre, creditos, carrera_id, profesor_id) VALUES
    (N'Base de Datos', 4, 1, 1),
    (N'Programación',  5, 1, 2);

INSERT INTO curso (nombre, carrera_id, profesor_id) VALUES (N'Contabilidad I', 2, 2);   -- creditos = 3 por el DEFAULT

INSERT INTO curso (nombre, creditos, carrera_id, profesor_id) VALUES
    (N'Costos', 4, 2, NULL),                                                             -- sin profesor
    (N'Redes',  4, 1, 1);

SELECT id, nombre, creditos, carrera_id, profesor_id FROM curso;
```

**Resultado:**

```text
id | nombre         | creditos | carrera_id | profesor_id
---+----------------+----------+------------+------------
 1 | Base de Datos  |        4 |          1 |           1
 2 | Programación   |        5 |          1 |           2
 3 | Contabilidad I |        3 |          2 |           2
 4 | Costos         |        4 |          2 |        NULL
 5 | Redes          |        4 |          1 |           1

(5 filas)
```

Probamos que las reglas funcionan:

**`FOREIGN KEY`** — la carrera 99 no existe:

```sql
INSERT INTO curso (nombre, carrera_id) VALUES (N'Curso fantasma', 99);
```

**Resultado (error esperado):**

```text
Msg 547, Level 16, State 1, Line 1
The INSERT statement conflicted with the FOREIGN KEY constraint "FK_curso_carrera". The conflict occurred in database "PracticaSQL", table "dbo.carrera", column 'id'.
The statement has been terminated.
```

**`CHECK`** — 12 créditos están fuera del rango 1 a 8:

```sql
INSERT INTO curso (nombre, creditos, carrera_id) VALUES (N'Curso enorme', 12, 1);
```

**Resultado (error esperado):**

```text
Msg 547, Level 16, State 1, Line 1
The INSERT statement conflicted with the CHECK constraint "CK_curso_creditos". The conflict occurred in database "PracticaSQL", table "dbo.curso", column 'creditos'.
The statement has been terminated.
```

**`UNIQUE` compuesta** — "Redes" ya existe en la carrera 1:

```sql
INSERT INTO curso (nombre, carrera_id) VALUES (N'Redes', 1);
```

**Resultado (error esperado):**

```text
Msg 2627, Level 14, State 1, Line 1
Violation of UNIQUE KEY constraint 'UQ_curso_carrera_nombre'. Cannot insert duplicate key in object 'dbo.curso'. The duplicate key value is (1, Redes).
The statement has been terminated.
```

**La llave foránea también protege al borrar:** no puedes borrar una carrera que tiene cursos.

```sql
DELETE FROM carrera WHERE id = 1;
```

**Resultado (error esperado):**

```text
Msg 547, Level 16, State 1, Line 1
The DELETE statement conflicted with the REFERENCE constraint "FK_curso_carrera". The conflict occurred in database "PracticaSQL", table "dbo.curso", column 'carrera_id'.
The statement has been terminated.
```

### 6.2 `matricula`: la tabla intermedia (relación N a N)

Un estudiante cursa varios cursos y un curso tiene varios estudiantes. La tabla `matricula` guarda **cada pareja** y lleva sus propios datos (fecha y nota):

```sql
CREATE TABLE matricula (
    id            INT IDENTITY(1,1) PRIMARY KEY,
    estudiante_id INT  NOT NULL,
    curso_id      INT  NOT NULL,
    fecha         DATE NOT NULL CONSTRAINT DF_matricula_fecha DEFAULT CAST(SYSDATETIME() AS DATE),
    nota          TINYINT NULL,
    deleted_at    DATETIME2 NULL,

    CONSTRAINT FK_matricula_estudiante FOREIGN KEY (estudiante_id) REFERENCES estudiante (id),
    CONSTRAINT FK_matricula_curso      FOREIGN KEY (curso_id)      REFERENCES curso (id),
    CONSTRAINT CK_matricula_nota       CHECK (nota BETWEEN 0 AND 20),
    CONSTRAINT UQ_matricula_estudiante_curso UNIQUE (estudiante_id, curso_id)   -- nadie se matricula dos veces en el mismo curso
);
```

```sql
INSERT INTO matricula (estudiante_id, curso_id, fecha, nota) VALUES
    (1, 1, '2026-03-01', 15),
    (1, 2, '2026-03-01', 18),
    (2, 1, '2026-03-02', 12),
    (2, 3, '2026-03-02', NULL),
    (3, 3, '2026-03-03', 16),
    (3, 4, '2026-03-03', 14),
    (4, 1, '2026-03-04', 9),
    (5, 2, '2026-03-05', NULL);

SELECT * FROM matricula;
```

**Resultado:**

```text
id | estudiante_id | curso_id | fecha      | nota | deleted_at
---+---------------+----------+------------+------+-----------
 1 |             1 |        1 | 2026-03-01 |   15 | NULL
 2 |             1 |        2 | 2026-03-01 |   18 | NULL
 3 |             2 |        1 | 2026-03-02 |   12 | NULL
 4 |             2 |        3 | 2026-03-02 | NULL | NULL
 5 |             3 |        3 | 2026-03-03 |   16 | NULL
 6 |             3 |        4 | 2026-03-03 |   14 | NULL
 7 |             4 |        1 | 2026-03-04 |    9 | NULL
 8 |             5 |        2 | 2026-03-05 | NULL | NULL

(8 filas)
```

Diego (estudiante 6) queda **sin matrículas** y "Redes" (curso 5) **sin matriculados**: nos servirán para los `JOIN`.

**`UNIQUE` compuesta** — Ana ya está matriculada en el curso 1:

```sql
INSERT INTO matricula (estudiante_id, curso_id) VALUES (1, 1);
```

**Resultado (error esperado):**

```text
Msg 2627, Level 14, State 1, Line 1
Violation of UNIQUE KEY constraint 'UQ_matricula_estudiante_curso'. Cannot insert duplicate key in object 'dbo.matricula'. The duplicate key value is (1, 1).
The statement has been terminated.
```

**`CHECK`** — la nota máxima es 20:

```sql
INSERT INTO matricula (estudiante_id, curso_id, nota) VALUES (6, 5, 25);
```

**Resultado (error esperado):**

```text
Msg 547, Level 16, State 1, Line 1
The INSERT statement conflicted with the CHECK constraint "CK_matricula_nota". The conflict occurred in database "PracticaSQL", table "dbo.matricula", column 'nota'.
The statement has been terminated.
```

### 6.3 `ON DELETE`: qué hacer con las filas hijas

Por defecto (`NO ACTION`) la base **impide** borrar un padre que tiene hijos (lo vimos con `DELETE FROM carrera`). Se puede cambiar:

| Opción | Al borrar la fila padre... |
|---|---|
| `NO ACTION` (por defecto) | Da error si tiene hijos |
| `ON DELETE CASCADE` | **Borra también** las filas hijas |
| `ON DELETE SET NULL` | Pone `NULL` en la FK de los hijos (la columna debe aceptar `NULL`) |

Lo vemos con dos tablas pequeñas de ejemplo (`autor` y `libro`):

```sql
CREATE TABLE autor (
    id     INT IDENTITY(1,1) PRIMARY KEY,
    nombre NVARCHAR(50) NOT NULL
);

CREATE TABLE libro (
    id       INT IDENTITY(1,1) PRIMARY KEY,
    titulo   NVARCHAR(80) NOT NULL,
    autor_id INT NOT NULL,
    CONSTRAINT FK_libro_autor FOREIGN KEY (autor_id) REFERENCES autor (id) ON DELETE CASCADE
);
```

```sql
INSERT INTO autor (nombre) OUTPUT INSERTED.id AS id_generado VALUES (N'Gabriel García Márquez');

INSERT INTO libro (titulo, autor_id) VALUES (N'Cien años de soledad', 1), (N'El coronel no tiene quien le escriba', 1);

SELECT COUNT(*) AS libros_antes FROM libro;
DELETE FROM autor WHERE id = 1;                     -- borra al autor... y, por el CASCADE, a sus libros
SELECT COUNT(*) AS libros_despues FROM libro;
```

**Resultado:**

```text
id_generado
-----------
          1

(1 fila)

libros_antes
------------
           2

(1 fila)

libros_despues
--------------
             0

(1 fila)
```

> `OUTPUT INSERTED.id` devuelve el `id` que la base acaba de generar.

---

## 7. INSERT, UPDATE, DELETE y SELECT

### 7.1 INSERT

| Forma | Ejemplo |
|---|---|
| Una fila | `INSERT INTO carrera (nombre) VALUES (N'Marketing');` |
| Varias filas | `INSERT INTO carrera (nombre) VALUES (N'A'), (N'B');` |
| Desde otra consulta | `INSERT INTO destino (col) SELECT col FROM origen;` |
| Valor por defecto | omite la columna (como `creditos` arriba) |

Ejemplo de copiar filas con `INSERT ... SELECT`:

```sql
CREATE TABLE estudiante_copia (dni CHAR(8), nombres NVARCHAR(100));

INSERT INTO estudiante_copia (dni, nombres)
SELECT dni, nombres FROM estudiante WHERE id <= 3;

SELECT * FROM estudiante_copia;
```

**Resultado:**

```text
dni      | nombres
---------+--------
71000001 | Ana
71000002 | Luis
71000003 | Marta

(3 filas)
```

### 7.2 UPDATE

**Siempre con `WHERE`**: sin él se modifican **todas** las filas de la tabla.

```sql
UPDATE matricula SET nota = 17 WHERE estudiante_id = 2 AND curso_id = 3;

SELECT estudiante_id, curso_id, nota FROM matricula WHERE estudiante_id = 2;
```

**Resultado:**

```text
estudiante_id | curso_id | nota
--------------+----------+-----
            2 |        1 |   12
            2 |        3 |   17

(2 filas)
```

> Truco de seguridad: antes de un `UPDATE` o `DELETE`, escribe el mismo `WHERE` en un `SELECT` y comprueba qué filas toca.

### 7.3 DELETE (físico)

Borra la fila **de verdad**. Funciona si ninguna otra tabla depende de ella:

```sql
DELETE FROM estudiante_copia WHERE dni = '71000003';

SELECT * FROM estudiante_copia;
```

**Resultado:**

```text
dni      | nombres
---------+--------
71000001 | Ana
71000002 | Luis

(2 filas)
```

### 7.4 Eliminación lógica (la que pide el examen)

En vez de borrar la fila, se **marca** como eliminada con una columna `deleted_at`: `NULL` = activo, con fecha = eliminado. La fila sigue en la tabla y se puede **restaurar**.

**Eliminar** a José lógicamente y listar solo los activos:

```sql
UPDATE estudiante SET deleted_at = SYSDATETIME() WHERE id = 4;

SELECT id, nombres, apellidos FROM estudiante WHERE deleted_at IS NULL;
```

**Resultado:**

```text
id | nombres | apellidos
---+---------+-----------
 1 | Ana     | Díaz Rojas
 2 | Luis    | Pérez Soto
 3 | Marta   | López Vega
 5 | Sofía   | Mena Cruz
 6 | Diego   | Torres Gil

(5 filas)
```

**Ver los eliminados** y **restaurar**:

```sql
SELECT id, nombres, apellidos FROM estudiante WHERE deleted_at IS NOT NULL;

UPDATE estudiante SET deleted_at = NULL WHERE id = 4;       -- restaurar

SELECT COUNT(*) AS activos FROM estudiante WHERE deleted_at IS NULL;
```

**Resultado:**

```text
id | nombres | apellidos
---+---------+----------
 4 | José    | Ríos León

(1 fila)

activos
-------
      6

(1 fila)
```

> Se usa `IS NULL` / `IS NOT NULL`, **nunca** `= NULL` (no funciona: `NULL` no es igual a nada).

### 7.5 SELECT: filtrar, ordenar y limitar

| Quiero | Ejemplo |
|---|---|
| Algunas columnas, con otro nombre (alias) | `SELECT nombres AS nombre FROM estudiante` |
| Filtrar | `WHERE creditos >= 4` |
| Varias condiciones | `WHERE a = 1 AND b = 2`  ·  `OR`  ·  `NOT` |
| Dentro de una lista | `WHERE id IN (1, 3, 5)` |
| Dentro de un rango | `WHERE fecha BETWEEN '2026-03-01' AND '2026-03-31'` |
| Texto que empieza, termina o contiene | `LIKE N'D%'`  ·  `LIKE N'%z'`  ·  `LIKE N'%o%'` |
| Vacío / no vacío | `IS NULL`  ·  `IS NOT NULL` |
| Ordenar | `ORDER BY apellidos ASC` (`DESC` = de mayor a menor) |
| Solo las primeras N filas | `SELECT TOP 3 ...` |
| Sin repetidos | `SELECT DISTINCT carrera_id ...` |

```sql
SELECT TOP 3 nombres, apellidos, fecha_nacimiento
FROM estudiante
WHERE apellidos LIKE N'%o%' AND fecha_nacimiento IS NOT NULL
ORDER BY fecha_nacimiento DESC;
```

**Resultado:**

```text
nombres | apellidos  | fecha_nacimiento
--------+------------+-----------------
Ana     | Díaz Rojas | 2005-03-14
Luis    | Pérez Soto | 2004-07-02
Diego   | Torres Gil | 2003-09-09

(3 filas)
```

```sql
SELECT DISTINCT carrera_id FROM curso ORDER BY carrera_id;
```

**Resultado:**

```text
carrera_id
----------
         1
         2

(2 filas)
```

---

## 8. ALTER TABLE

Cambia la estructura de una tabla que **ya existe** (y ya tiene datos), sin borrarla.

**Agregar una columna** (que acepta `NULL`, o con `DEFAULT` si es `NOT NULL`):

```sql
ALTER TABLE estudiante ADD telefono CHAR(9) NULL;
ALTER TABLE curso ADD horas TINYINT NOT NULL CONSTRAINT DF_curso_horas DEFAULT 4;
GO

SELECT id, nombre, creditos, horas FROM curso;
```

**Resultado:**

```text
id | nombre         | creditos | horas
---+----------------+----------+------
 1 | Base de Datos  |        4 |     4
 2 | Programación   |        5 |     4
 3 | Contabilidad I |        3 |     4
 4 | Costos         |        4 |     4
 5 | Redes          |        4 |     4

(5 filas)
```

Las filas que ya existían reciben el `DEFAULT` en la columna nueva.

> **Importante: pon un `GO` después de `ALTER TABLE ... ADD`.** SQL Server revisa **todo el lote antes de ejecutarlo**: si en el mismo lote usas la columna recién agregada, falla con `Invalid column name` porque en ese momento todavía no existe. Sin el `GO`, el `SELECT` de arriba daría error y el `ALTER` ni siquiera se ejecutaría.

**Agregar una restricción** y probarla:

```sql
ALTER TABLE estudiante ADD CONSTRAINT CK_estudiante_telefono
    CHECK (telefono IS NULL OR telefono LIKE '9[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]');
```

```sql
UPDATE estudiante SET telefono = '12345' WHERE id = 1;
```

**Resultado (error esperado):**

```text
Msg 547, Level 16, State 1, Line 1
The UPDATE statement conflicted with the CHECK constraint "CK_estudiante_telefono". The conflict occurred in database "PracticaSQL", table "dbo.estudiante", column 'telefono'.
The statement has been terminated.
```

```sql
UPDATE estudiante SET telefono = '987654321' WHERE id = 1;
```

**Cambiar el tipo de una columna.** Si una restricción depende de ella, primero se borra la restricción:

```sql
ALTER TABLE estudiante DROP CONSTRAINT CK_estudiante_telefono;
ALTER TABLE estudiante ALTER COLUMN telefono VARCHAR(12) NULL;
```

**Renombrar una columna** (se usa un procedimiento del sistema, no `ALTER`):

```sql
EXEC sp_rename 'estudiante.telefono', 'celular', 'COLUMN';
```

**Borrar una columna:**

```sql
ALTER TABLE estudiante DROP COLUMN celular;
```

| Quiero | Sentencia |
|---|---|
| Agregar columna | `ALTER TABLE t ADD columna TIPO [NULL \| NOT NULL]` |
| Cambiar tipo | `ALTER TABLE t ALTER COLUMN columna NUEVO_TIPO [NULL \| NOT NULL]` |
| Borrar columna | `ALTER TABLE t DROP COLUMN columna` (antes, sus restricciones) |
| Agregar restricción | `ALTER TABLE t ADD CONSTRAINT nombre ...` |
| Borrar restricción | `ALTER TABLE t DROP CONSTRAINT nombre` |
| Renombrar columna / tabla | `EXEC sp_rename 'tabla.col', 'nuevo', 'COLUMN'` · `EXEC sp_rename 'viejo', 'nuevo'` |

---

## 9. DROP TABLE y TRUNCATE

`DROP TABLE` borra la tabla **completa** (estructura y datos). No se puede deshacer.

**Una tabla a la que apuntan otras no se puede borrar** mientras exista la llave foránea:

```sql
DROP TABLE carrera;
```

**Resultado (error esperado):**

```text
Msg 3726, Level 16, State 1, Line 1
Could not drop object 'carrera' because it is referenced by a FOREIGN KEY constraint.
```

Por eso se borra en **orden inverso al de creación**: primero las tablas hijas y al final las padre.

```text
Crear:   carrera → profesor → estudiante → curso → matricula
Borrar:  matricula → curso → estudiante → profesor → carrera
```

Las tablas de ejemplo `libro` y `autor` sí se pueden borrar (primero la hija):

```sql
DROP TABLE libro;
DROP TABLE autor;
DROP TABLE estudiante_copia;
```

`IF EXISTS` evita el error si la tabla ya no está (muy útil en scripts que se repiten):

```sql
DROP TABLE IF EXISTS libro;
```

### TRUNCATE frente a DELETE

| | `DELETE FROM t` | `TRUNCATE TABLE t` |
|---|---|---|
| Qué borra | Las filas (admite `WHERE`) | **Todas** las filas, sin `WHERE` |
| Contador `IDENTITY` | **Sigue** donde iba | Vuelve a **empezar en 1** |
| Si otra tabla la referencia | Funciona si no hay hijos | **No funciona** |

```sql
CREATE TABLE log_demo (id INT IDENTITY(1,1) PRIMARY KEY, texto NVARCHAR(50));
INSERT INTO log_demo (texto) VALUES (N'a'), (N'b'), (N'c');

DELETE FROM log_demo;
INSERT INTO log_demo (texto) VALUES (N'd');
SELECT id, texto FROM log_demo;               -- el id siguió contando: 4

TRUNCATE TABLE log_demo;
INSERT INTO log_demo (texto) VALUES (N'e');
SELECT id, texto FROM log_demo;               -- el id volvió a 1

DROP TABLE log_demo;
```

**Resultado:**

```text
id | texto
---+------
 4 | d

(1 fila)

id | texto
---+------
 1 | e

(1 fila)
```

```sql
TRUNCATE TABLE carrera;
```

**Resultado (error esperado):**

```text
Msg 4712, Level 16, State 1, Line 1
Cannot truncate table 'carrera' because it is being referenced by a FOREIGN KEY constraint.
```

---

## 10. JOINs

Un **`JOIN`** une filas de dos o más tablas usando la llave foránea. La condición va en el **`ON`**, siempre así:

```text
ON  tabla_hija.columna_fk  =  tabla_padre.id
```

| JOIN | Solo en A | En A y en B | Solo en B | Cuándo usarlo |
|---|---|---|---|---|
| `INNER JOIN` | ✗ | ✔ | ✗ | Solo lo que **coincide** (lo más común) |
| `LEFT JOIN` | ✔ | ✔ | ✗ | Todo lo de A, **tenga o no** coincidencia ("estudiantes **sin** matrícula") |
| `RIGHT JOIN` | ✗ | ✔ | ✔ | Lo mismo pero con B como principal (se prefiere escribir un `LEFT`) |
| `FULL OUTER JOIN` | ✔ | ✔ | ✔ | Todo de los dos lados |
| `CROSS JOIN` | — | — | — | **Todas las combinaciones** (A × B), sin `ON` |

> **Pregunta → JOIN.** "Muestra X con su Y" → `INNER`. "Los X **sin** Y" o "**todos** los X, aunque no tengan Y" → `LEFT`, y para "sin" se agrega `WHERE y.id IS NULL`.

### 10.1 INNER JOIN

Cada matrícula con el nombre del estudiante y del curso:

```sql
SELECT e.nombres, e.apellidos, c.nombre AS curso, m.fecha, m.nota
FROM matricula m
JOIN estudiante e ON e.id = m.estudiante_id
JOIN curso c      ON c.id = m.curso_id
ORDER BY e.apellidos, c.nombre;
```

**Resultado:**

```text
nombres | apellidos  | curso          | fecha      | nota
--------+------------+----------------+------------+-----
Ana     | Díaz Rojas | Base de Datos  | 2026-03-01 |   15
Ana     | Díaz Rojas | Programación   | 2026-03-01 |   18
Marta   | López Vega | Contabilidad I | 2026-03-03 |   16
Marta   | López Vega | Costos         | 2026-03-03 |   14
Sofía   | Mena Cruz  | Programación   | 2026-03-05 | NULL
Luis    | Pérez Soto | Base de Datos  | 2026-03-02 |   12
Luis    | Pérez Soto | Contabilidad I | 2026-03-02 |   17
José    | Ríos León  | Base de Datos  | 2026-03-04 |    9

(8 filas)
```

- `m`, `e`, `c` son **alias** de las tablas: acortan el código y evitan ambigüedades.
- Se pueden encadenar **tantos `JOIN` como tablas** haga falta: cada uno con su `ON`.

Con cuatro tablas (y un `LEFT JOIN` al profesor, porque algunos cursos no tienen):

```sql
SELECT e.nombres + N' ' + e.apellidos AS estudiante,
       c.nombre  AS curso,
       ca.nombre AS carrera,
       p.apellidos AS profesor
FROM matricula m
JOIN estudiante e ON e.id  = m.estudiante_id
JOIN curso c      ON c.id  = m.curso_id
JOIN carrera ca   ON ca.id = c.carrera_id
LEFT JOIN profesor p ON p.id = c.profesor_id
ORDER BY estudiante, curso;
```

**Resultado:**

```text
estudiante       | curso          | carrera                | profesor
-----------------+----------------+------------------------+---------
Ana Díaz Rojas   | Base de Datos  | Desarrollo de Software | Ramos
Ana Díaz Rojas   | Programación   | Desarrollo de Software | Vargas
José Ríos León   | Base de Datos  | Desarrollo de Software | Ramos
Luis Pérez Soto  | Base de Datos  | Desarrollo de Software | Ramos
Luis Pérez Soto  | Contabilidad I | Contabilidad           | Vargas
Marta López Vega | Contabilidad I | Contabilidad           | Vargas
Marta López Vega | Costos         | Contabilidad           | NULL
Sofía Mena Cruz  | Programación   | Desarrollo de Software | Vargas

(8 filas)
```

El curso "Costos" no tiene profesor, y aun así aparece (con `NULL`) gracias al `LEFT JOIN`. Con un `INNER JOIN` esas filas **desaparecerían**.

### 10.2 LEFT JOIN: "los que no tienen..."

**Estudiantes sin matrícula:**

```sql
SELECT e.id, e.nombres, e.apellidos
FROM estudiante e
LEFT JOIN matricula m ON m.estudiante_id = e.id
WHERE m.id IS NULL;
```

**Resultado:**

```text
id | nombres | apellidos
---+---------+-----------
 6 | Diego   | Torres Gil

(1 fila)
```

**Profesores sin cursos:**

```sql
SELECT p.nombres, p.apellidos
FROM profesor p
LEFT JOIN curso c ON c.profesor_id = p.id
WHERE c.id IS NULL;
```

**Resultado:**

```text
nombres | apellidos
--------+----------
Mario   | Quispe

(1 fila)
```

**Todos los cursos con su cantidad de matriculados** (incluso los de 0):

```sql
SELECT c.nombre AS curso, COUNT(m.id) AS matriculados
FROM curso c
LEFT JOIN matricula m ON m.curso_id = c.id
GROUP BY c.id, c.nombre
ORDER BY matriculados DESC, curso;
```

**Resultado:**

```text
curso          | matriculados
---------------+-------------
Base de Datos  |            3
Contabilidad I |            2
Programación   |            2
Costos         |            1
Redes          |            0

(5 filas)
```

> `COUNT(m.id)` cuenta solo las filas que **sí** tienen matrícula. `COUNT(*)` contaría también la fila vacía y daría 1 en "Redes". Y se agrupa por `c.id`, no solo por el nombre, para que dos cursos con el mismo nombre no se mezclen.

**Trampa clásica: `ON` frente a `WHERE` en un `LEFT JOIN`.** Para contar las matrículas **con nota** por estudiante, sin perder a los que no tienen ninguna:

```sql
-- CORRECTO: la condición va en el ON y se conservan todos los estudiantes
SELECT e.nombres, COUNT(m.id) AS matriculas_con_nota
FROM estudiante e
LEFT JOIN matricula m ON m.estudiante_id = e.id AND m.nota IS NOT NULL
GROUP BY e.id, e.nombres
ORDER BY e.id;
```

**Resultado:**

```text
nombres | matriculas_con_nota
--------+--------------------
Ana     |                   2
Luis    |                   2
Marta   |                   2
José    |                   1
Sofía   |                   0
Diego   |                   0

(6 filas)
```

```sql
-- INCORRECTO: el WHERE descarta las filas sin nota y el LEFT JOIN se comporta como INNER (Diego desaparece)
SELECT e.nombres, COUNT(m.id) AS matriculas_con_nota
FROM estudiante e
LEFT JOIN matricula m ON m.estudiante_id = e.id
WHERE m.nota IS NOT NULL
GROUP BY e.id, e.nombres
ORDER BY e.id;
```

**Resultado:**

```text
nombres | matriculas_con_nota
--------+--------------------
Ana     |                   2
Luis    |                   2
Marta   |                   2
José    |                   1

(4 filas)
```

### 10.3 RIGHT JOIN

Es un `LEFT JOIN` con las tablas al revés. Todos los cursos, hayan tenido matrícula o no:

```sql
SELECT c.nombre AS curso, m.estudiante_id
FROM matricula m
RIGHT JOIN curso c ON c.id = m.curso_id
ORDER BY c.nombre;
```

**Resultado:**

```text
curso          | estudiante_id
---------------+--------------
Base de Datos  |             1
Base de Datos  |             2
Base de Datos  |             4
Contabilidad I |             2
Contabilidad I |             3
Costos         |             3
Programación   |             1
Programación   |             5
Redes          |          NULL

(9 filas)
```

### 10.4 FULL OUTER JOIN

Todo de los dos lados: aparecen el profesor sin curso **y** el curso sin profesor.

```sql
SELECT p.apellidos AS profesor, c.nombre AS curso
FROM profesor p
FULL OUTER JOIN curso c ON c.profesor_id = p.id
ORDER BY profesor, curso;
```

**Resultado:**

```text
profesor | curso
---------+---------------
NULL     | Costos
Quispe   | NULL
Ramos    | Base de Datos
Ramos    | Redes
Vargas   | Contabilidad I
Vargas   | Programación

(6 filas)
```

### 10.5 CROSS JOIN

Todas las combinaciones posibles (3 carreras × 3 profesores = 9 filas). No lleva `ON`:

```sql
SELECT ca.nombre AS carrera, p.apellidos AS profesor
FROM carrera ca
CROSS JOIN profesor p
ORDER BY carrera, profesor;
```

**Resultado:**

```text
carrera                | profesor
-----------------------+---------
Contabilidad           | Quispe
Contabilidad           | Ramos
Contabilidad           | Vargas
Desarrollo de Software | Quispe
Desarrollo de Software | Ramos
Desarrollo de Software | Vargas
Enfermería             | Quispe
Enfermería             | Ramos
Enfermería             | Vargas

(9 filas)
```

### 10.6 Self join (una tabla con ella misma)

Se une una tabla consigo misma usando **dos alias**. Parejas de estudiantes que nacieron el mismo año:

```sql
SELECT a.nombres AS estudiante_1, b.nombres AS estudiante_2, YEAR(a.fecha_nacimiento) AS anio
FROM estudiante a
JOIN estudiante b ON YEAR(a.fecha_nacimiento) = YEAR(b.fecha_nacimiento)
                 AND a.id < b.id;
```

**Resultado:**

```text
estudiante_1 | estudiante_2 | anio
-------------+--------------+-----
Ana          | Sofía        | 2005

(1 fila)
```

`a.id < b.id` evita que un estudiante se empareje consigo mismo y que cada pareja salga dos veces. Lo mismo con compañeros del mismo curso:

```sql
SELECT c.nombre AS curso, e1.nombres AS estudiante_1, e2.nombres AS estudiante_2
FROM matricula m1
JOIN matricula m2   ON m2.curso_id = m1.curso_id AND m1.estudiante_id < m2.estudiante_id
JOIN estudiante e1  ON e1.id = m1.estudiante_id
JOIN estudiante e2  ON e2.id = m2.estudiante_id
JOIN curso c        ON c.id  = m1.curso_id
ORDER BY c.nombre, e1.nombres;
```

**Resultado:**

```text
curso          | estudiante_1 | estudiante_2
---------------+--------------+-------------
Base de Datos  | Ana          | Luis
Base de Datos  | Ana          | José
Base de Datos  | Luis         | José
Contabilidad I | Luis         | Marta
Programación   | Ana          | Sofía

(5 filas)
```

### 10.7 Agrupar: `GROUP BY` y `HAVING`

`GROUP BY` junta filas en grupos; las funciones `COUNT`, `SUM`, `AVG`, `MIN`, `MAX` calculan sobre cada grupo. **`WHERE` filtra filas antes de agrupar; `HAVING` filtra grupos después.**

```sql
SELECT ca.nombre AS carrera,
       COUNT(m.id) AS matriculas,
       AVG(CAST(m.nota AS DECIMAL(5,2))) AS promedio
FROM carrera ca
JOIN curso c      ON c.carrera_id = ca.id
JOIN matricula m  ON m.curso_id   = c.id
GROUP BY ca.id, ca.nombre
HAVING COUNT(m.id) >= 2
ORDER BY promedio DESC;
```

**Resultado:**

```text
carrera                | matriculas | promedio
-----------------------+------------+----------
Contabilidad           |          3 | 15.666666
Desarrollo de Software |          5 | 13.500000

(2 filas)
```

> Regla de `GROUP BY`: toda columna del `SELECT` que **no** esté dentro de una función de agregación debe estar en el `GROUP BY` (si no, error 8120: ver la sección 16). Se agrupa por el `id` y se añaden las demás columnas.

### 10.8 Subconsultas

Una consulta dentro de otra. Estudiantes **con** al menos una matrícula (`IN` / `EXISTS`):

```sql
SELECT nombres, apellidos
FROM estudiante
WHERE id IN (SELECT estudiante_id FROM matricula);
```

**Resultado:**

```text
nombres | apellidos
--------+-----------
Ana     | Díaz Rojas
Luis    | Pérez Soto
Marta   | López Vega
José    | Ríos León
Sofía   | Mena Cruz

(5 filas)
```

```sql
SELECT nombres, apellidos
FROM estudiante e
WHERE NOT EXISTS (SELECT 1 FROM matricula m WHERE m.estudiante_id = e.id);
```

**Resultado:**

```text
nombres | apellidos
--------+-----------
Diego   | Torres Gil

(1 fila)
```

Notas **por encima del promedio** general (subconsulta que devuelve un solo valor):

```sql
SELECT e.nombres, c.nombre AS curso, m.nota
FROM matricula m
JOIN estudiante e ON e.id = m.estudiante_id
JOIN curso c      ON c.id = m.curso_id
WHERE m.nota > (SELECT AVG(CAST(nota AS DECIMAL(5,2))) FROM matricula)
ORDER BY m.nota DESC;
```

**Resultado:**

```text
nombres | curso          | nota
--------+----------------+-----
Ana     | Programación   |   18
Luis    | Contabilidad I |   17
Marta   | Contabilidad I |   16
Ana     | Base de Datos  |   15

(4 filas)
```

### 10.9 UNION

Junta los resultados de dos consultas **con las mismas columnas**. `UNION` quita repetidos; `UNION ALL` los conserva (y es más rápido).

```sql
SELECT nombres, apellidos, N'estudiante' AS rol FROM estudiante
UNION ALL
SELECT nombres, apellidos, N'profesor' FROM profesor
ORDER BY apellidos;
```

**Resultado:**

```text
nombres | apellidos  | rol
--------+------------+-----------
Ana     | Díaz Rojas | estudiante
Marta   | López Vega | estudiante
Sofía   | Mena Cruz  | estudiante
Luis    | Pérez Soto | estudiante
Mario   | Quispe     | profesor
Carlos  | Ramos      | profesor
José    | Ríos León  | estudiante
Diego   | Torres Gil | estudiante
Elena   | Vargas     | profesor

(9 filas)
```

---

## 11. Vistas

Una **vista** es una consulta guardada con un nombre: se usa como si fuera una tabla, pero **no guarda datos**, solo la consulta. Sirve para no repetir un `JOIN` largo y para dar a otros solo las columnas que deben ver.

**`CREATE VIEW` debe ser la primera sentencia de su lote**, por eso va entre `GO`:

```sql
GO
CREATE VIEW vw_matriculas_detalle AS
SELECT m.id,
       e.nombres + N' ' + e.apellidos AS estudiante,
       c.nombre  AS curso,
       ca.nombre AS carrera,
       m.fecha,
       m.nota
FROM matricula m
JOIN estudiante e ON e.id  = m.estudiante_id
JOIN curso c      ON c.id  = m.curso_id
JOIN carrera ca   ON ca.id = c.carrera_id
WHERE m.deleted_at IS NULL AND e.deleted_at IS NULL;      -- solo los registros activos
GO
```

Se consulta como una tabla, con sus propios `WHERE` y `ORDER BY`:

```sql
SELECT * FROM vw_matriculas_detalle WHERE carrera = N'Desarrollo de Software' ORDER BY estudiante, curso;
```

**Resultado:**

```text
id | estudiante      | curso         | carrera                | fecha      | nota
---+-----------------+---------------+------------------------+------------+-----
 1 | Ana Díaz Rojas  | Base de Datos | Desarrollo de Software | 2026-03-01 |   15
 2 | Ana Díaz Rojas  | Programación  | Desarrollo de Software | 2026-03-01 |   18
 7 | José Ríos León  | Base de Datos | Desarrollo de Software | 2026-03-04 |    9
 3 | Luis Pérez Soto | Base de Datos | Desarrollo de Software | 2026-03-02 |   12
 8 | Sofía Mena Cruz | Programación  | Desarrollo de Software | 2026-03-05 | NULL

(5 filas)
```

Una vista con **agrupación** (cursos con su cantidad de matriculados y su promedio):

```sql
GO
CREATE VIEW vw_resumen_curso AS
SELECT c.id, c.nombre AS curso,
       COUNT(m.id) AS matriculados,
       AVG(CAST(m.nota AS DECIMAL(5,2))) AS promedio
FROM curso c
LEFT JOIN matricula m ON m.curso_id = c.id AND m.deleted_at IS NULL
GROUP BY c.id, c.nombre;
GO
```

```sql
SELECT curso, matriculados, promedio FROM vw_resumen_curso WHERE matriculados > 0 ORDER BY promedio DESC;
```

**Resultado:**

```text
curso          | matriculados | promedio
---------------+--------------+----------
Programación   |            2 | 18.000000
Contabilidad I |            2 | 16.500000
Costos         |            1 | 14.000000
Base de Datos  |            3 | 12.000000

(4 filas)
```

**Modificar y borrar una vista:**

| Quiero | Sentencia |
|---|---|
| Crearla, o cambiarla si ya existe | `CREATE OR ALTER VIEW nombre AS ...` |
| Cambiarla | `ALTER VIEW nombre AS ...` |
| Borrarla | `DROP VIEW nombre;` · `DROP VIEW IF EXISTS nombre;` |
| Ver las que existen | `SELECT name FROM sys.views;` |

```sql
GO
CREATE OR ALTER VIEW vw_resumen_curso AS
SELECT c.id, c.nombre AS curso, c.creditos,                 -- ahora también muestra los créditos
       COUNT(m.id) AS matriculados,
       AVG(CAST(m.nota AS DECIMAL(5,2))) AS promedio
FROM curso c
LEFT JOIN matricula m ON m.curso_id = c.id AND m.deleted_at IS NULL
GROUP BY c.id, c.nombre, c.creditos;
GO
SELECT name AS vista FROM sys.views ORDER BY name;
```

**Resultado:**

```text
vista
---------------------
vw_matriculas_detalle
vw_resumen_curso

(2 filas)
```

**Limitación:** dentro de una vista no se puede usar `ORDER BY` (salvo con `TOP`). El orden se pone al **consultar** la vista:

```sql
CREATE VIEW vw_carreras_ordenadas AS SELECT nombre FROM carrera ORDER BY nombre;
```

**Resultado (error esperado):**

```text
Msg 1033, Level 15, State 1, Procedure vw_carreras_ordenadas, Line 1
The ORDER BY clause is invalid in views, inline functions, derived tables, subqueries, and common table expressions, unless TOP, OFFSET or FOR XML is also specified.
```

---

## 12. Funciones útiles

**Agregación** (resumen de varias filas):

```sql
SELECT COUNT(*)  AS total_filas,
       COUNT(nota) AS con_nota,
       MIN(nota) AS minima,
       MAX(nota) AS maxima,
       AVG(CAST(nota AS DECIMAL(5,2))) AS promedio,
       SUM(CAST(nota AS INT)) AS suma
FROM matricula;
```

**Resultado:**

```text
total_filas | con_nota | minima | maxima | promedio  | suma
------------+----------+--------+--------+-----------+-----
          8 |        7 |      9 |     18 | 14.428571 |  101

(1 fila)
```

> `COUNT(*)` cuenta filas (8); `COUNT(nota)` cuenta solo las que **no** son `NULL` (7). Las funciones de agregación (`AVG`, `SUM`, `MIN`, `MAX`) **ignoran** los `NULL`. En SSMS, la pestaña *Mensajes* lo avisa con *"Null value is eliminated by an aggregate or other SET operation"*: es normal, no es un error.

**Texto:**

```sql
SELECT UPPER(nombres)                      AS mayusculas,
       LEN(apellidos)                      AS largo,
       LEFT(dni, 4)                        AS primeros_4,
       CONCAT(nombres, N' ', apellidos)    AS completo,
       REPLACE(correo, 'mail.com', 'vallegrande.edu.pe') AS institucional
FROM estudiante WHERE id = 1;
```

**Resultado:**

```text
mayusculas | largo | primeros_4 | completo       | institucional
-----------+-------+------------+----------------+----------------------------
ANA        |    10 |       7100 | Ana Díaz Rojas | ana.diaz@vallegrande.edu.pe

(1 fila)
```

**Fechas** (con fechas fijas para que el resultado no cambie; con `SYSDATETIME()` o `GETDATE()` obtienes la fecha de hoy):

```sql
SELECT DATEADD(DAY, 30, CAST('2026-03-01' AS DATE))          AS mas_30_dias,
       DATEDIFF(YEAR, fecha_nacimiento, '2026-12-01')        AS edad_aproximada,
       YEAR(fecha_nacimiento) AS anio,
       FORMAT(fecha_nacimiento, 'dd/MM/yyyy')                AS formato_peruano
FROM estudiante WHERE id = 1;
```

**Resultado:**

```text
mas_30_dias | edad_aproximada | anio | formato_peruano
------------+-----------------+------+----------------
2026-03-31  |              21 | 2005 | 14/03/2005

(1 fila)
```

**`NULL` y condiciones:**

| Función | Qué hace |
|---|---|
| `ISNULL(x, 0)` | Si `x` es `NULL`, devuelve `0` |
| `COALESCE(a, b, c)` | El primero que **no** sea `NULL` |
| `CASE WHEN ... THEN ... ELSE ... END` | Un "si / entonces / si no" dentro de la consulta |

```sql
SELECT e.nombres, m.nota, ISNULL(m.nota, 0) AS nota_o_cero,
       CASE WHEN m.nota IS NULL THEN N'sin nota'
            WHEN m.nota >= 11   THEN N'aprobado'
            ELSE N'desaprobado' END AS estado
FROM matricula m
JOIN estudiante e ON e.id = m.estudiante_id
ORDER BY e.nombres, m.id;
```

**Resultado:**

```text
nombres | nota | nota_o_cero | estado
--------+------+-------------+------------
Ana     |   15 |          15 | aprobado
Ana     |   18 |          18 | aprobado
José    |    9 |           9 | desaprobado
Luis    |   12 |          12 | aprobado
Luis    |   17 |          17 | aprobado
Marta   |   16 |          16 | aprobado
Marta   |   14 |          14 | aprobado
Sofía   | NULL |           0 | sin nota

(8 filas)
```

---

## 13. Transacciones y TRY/CATCH

Una **transacción** agrupa varias sentencias: o se aplican **todas** (`COMMIT`) o **ninguna** (`ROLLBACK`). Es como probar un cambio y poder arrepentirse.

```sql
BEGIN TRANSACTION;

UPDATE m SET m.nota = 20
FROM matricula m
JOIN curso c ON c.id = m.curso_id
WHERE c.nombre = N'Base de Datos';                    -- UPDATE con JOIN

SELECT estudiante_id, curso_id, nota FROM matricula WHERE curso_id = 1;     -- dentro de la transacción: todas en 20

ROLLBACK TRANSACTION;                                  -- deshace el cambio

SELECT estudiante_id, curso_id, nota FROM matricula WHERE curso_id = 1;     -- vuelven los valores originales
```

**Resultado:**

```text
estudiante_id | curso_id | nota
--------------+----------+-----
            1 |        1 |   20
            2 |        1 |   20
            4 |        1 |   20

(3 filas)
estudiante_id | curso_id | nota
--------------+----------+-----
            1 |        1 |   15
            2 |        1 |   12
            4 |        1 |    9

(3 filas)
```

`BEGIN TRY ... END TRY` / `BEGIN CATCH ... END CATCH` atrapa un error en vez de detener el script, y te dice cuál fue:

```sql
BEGIN TRY
    INSERT INTO carrera (nombre) VALUES (N'Contabilidad');
END TRY
BEGIN CATCH
    SELECT ERROR_NUMBER() AS numero, ERROR_MESSAGE() AS mensaje;
END CATCH;
```

**Resultado:**

```text
numero | mensaje
-------+--------------------------------------------------------------------------------------------------------------------------------------------------------
  2627 | Violation of UNIQUE KEY constraint 'UQ_carrera_nombre'. Cannot insert duplicate key in object 'dbo.carrera'. The duplicate key value is (Contabilidad).

(1 fila)
```

---

## 14. Índices

Un **índice** acelera las búsquedas por una columna, como el índice de un libro. La `PRIMARY KEY` y la `UNIQUE` **ya crean uno**. SQL Server **no** crea índices automáticamente para las llaves foráneas: si vas a buscar o unir mucho por una FK, conviene crearlo.

```sql
CREATE INDEX IX_matricula_curso ON matricula (curso_id);
```

```sql
EXEC sp_helpindex 'matricula';
```

**Resultado:**

```text
index_name                     | index_description                                   | index_keys
-------------------------------+-----------------------------------------------------+------------------------
IX_matricula_curso             | nonclustered located on PRIMARY                     | curso_id
PK__matricul__3213E83FFDB09ABE | clustered, unique, primary key located on PRIMARY   | id
UQ_matricula_estudiante_curso  | nonclustered, unique, unique key located on PRIMARY | estudiante_id, curso_id
```

Para borrarlo: `DROP INDEX IX_matricula_curso ON matricula;`. Regla práctica: indexa las columnas que usas en `JOIN` y `WHERE`, pero no todas (cada índice hace más lentos los `INSERT` y `UPDATE`).

```sql
DROP INDEX IX_matricula_curso ON matricula;
```

---

## 15. Procedimientos almacenados

Un **procedimiento almacenado** es un bloque de SQL guardado en la base con un nombre y **parámetros**, que se ejecuta con `EXEC`.

```sql
GO
CREATE OR ALTER PROCEDURE sp_matriculas_de_estudiante
    @dni CHAR(8)                                   -- parámetro de entrada
AS
BEGIN
    SET NOCOUNT ON;
    SELECT c.nombre AS curso, m.fecha, m.nota
    FROM matricula m
    JOIN estudiante e ON e.id = m.estudiante_id
    JOIN curso c      ON c.id = m.curso_id
    WHERE e.dni = @dni
    ORDER BY c.nombre;
END;
GO
```

```sql
EXEC sp_matriculas_de_estudiante @dni = '71000001';
```

**Resultado:**

```text
curso         | fecha      | nota
--------------+------------+-----
Base de Datos | 2026-03-01 |   15
Programación  | 2026-03-01 |   18
```

Para borrarlo: `DROP PROCEDURE sp_matriculas_de_estudiante;`

---

## 16. Errores frecuentes y cómo se arreglan

Los siguientes mensajes son **los reales** de SQL Server. Cada uno se provocó a propósito.

**El nombre ya existe** — `CREATE TABLE` de una tabla que ya está creada:

```sql
CREATE TABLE carrera (id INT);
```

**Resultado (error esperado):**

```text
Msg 2714, Level 16, State 6, Line 1
There is already an object named 'carrera' in the database.
```

**Nombre de tabla mal escrito:**

```sql
SELECT * FROM carreras;
```

**Resultado (error esperado):**

```text
Msg 208, Level 16, State 1, Line 1
Invalid object name 'carreras'.
```

**Nombre de columna mal escrito** (la columna se llama `apellidos`):

```sql
SELECT apellido FROM estudiante;
```

**Resultado (error esperado):**

```text
Msg 207, Level 16, State 1, Line 1
Invalid column name 'apellido'.
```

**Texto demasiado largo** para la columna:

```sql
INSERT INTO carrera (nombre) VALUES (REPLICATE(N'x', 150));
```

**Resultado (error esperado):**

```text
Msg 2628, Level 16, State 1, Line 1
String or binary data would be truncated in table 'PracticaSQL.dbo.carrera', column 'nombre'. Truncated value: 'xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx'.
The statement has been terminated.
```

**Mezclar tipos** al comparar:

```sql
SELECT * FROM estudiante WHERE id = 'abc';
```

**Resultado (error esperado):**

```text
Msg 245, Level 16, State 1, Line 1
Conversion failed when converting the varchar value 'abc' to data type int.
```

**`GROUP BY` incompleto** (`nombre` no está agrupado ni agregado):

```sql
SELECT carrera_id, nombre, COUNT(*) FROM curso GROUP BY carrera_id;
```

**Resultado (error esperado):**

```text
Msg 8120, Level 16, State 1, Line 1
Column 'curso.nombre' is invalid in the select list because it is not contained in either an aggregate function or the GROUP BY clause.
```

| Número | Qué significa | Cómo se arregla |
|---|---|---|
| `2627` | Violación de `UNIQUE` o `PRIMARY KEY` (valor repetido) | Usa otro valor, o revisa si ya existe |
| `515` | Columna `NOT NULL` sin valor | Agrega el dato que falta |
| `547` | Violación de `FOREIGN KEY` o de `CHECK` | El padre no existe, o el valor no cumple la regla. El mensaje dice cuál |
| `3726` | Se intentó borrar una tabla a la que apuntan otras | Borra primero las tablas hijas |
| `4712` | `TRUNCATE` de una tabla referenciada | Usa `DELETE`, o borra antes las hijas |
| `2714` | El objeto ya existe | `DROP TABLE IF EXISTS` antes, o cambia el nombre |
| `208` | Nombre de objeto (tabla o vista) inválido | Revisa el nombre y que estés en la base correcta (`USE`) |
| `207` | Nombre de columna inválido | Revisa cómo se escribe la columna. Si la acabas de agregar con `ALTER TABLE ... ADD`, falta un `GO` antes de usarla (sección 8) |
| `2628` | Texto demasiado largo para la columna (en versiones antiguas: `8152`) | Acorta el dato o ensancha la columna con `ALTER COLUMN` |
| `245` | No se pudo convertir un valor de tipo | Compara cada columna con un valor de su mismo tipo |
| `8120` | Columna del `SELECT` sin agrupar | Agrégala al `GROUP BY` o envuélvela en una función de agregación |
| `1033` | `ORDER BY` dentro de una vista | Quítalo y ordena al consultar la vista |
| `1801` | La base de datos ya existe | Usa otro nombre o bórrala antes |
| `3702` | No se puede borrar una base en uso | `USE master;` y cierra las demás conexiones (ver la sección 20) |

---

## 17. Hoja de referencia rápida

```sql
-- BASE DE DATOS
CREATE DATABASE nombre;            USE nombre;            DROP DATABASE nombre;

-- TABLAS
CREATE TABLE t (
    id        INT IDENTITY(1,1) PRIMARY KEY,
    texto     NVARCHAR(100) NOT NULL,
    numero    TINYINT       NOT NULL CONSTRAINT DF_t_numero DEFAULT 3,
    fk_id     INT           NOT NULL,
    deleted_at DATETIME2    NULL,
    CONSTRAINT UQ_t_texto   UNIQUE (texto),
    CONSTRAINT CK_t_numero  CHECK (numero BETWEEN 1 AND 8),
    CONSTRAINT FK_t_padre   FOREIGN KEY (fk_id) REFERENCES padre (id)
);
ALTER TABLE t ADD columna TIPO NULL;      ALTER TABLE t DROP COLUMN columna;
ALTER TABLE t ADD CONSTRAINT nombre ...;  ALTER TABLE t DROP CONSTRAINT nombre;
DROP TABLE t;   DROP TABLE IF EXISTS t;   TRUNCATE TABLE t;

-- DATOS
INSERT INTO t (a, b) VALUES (1, N'x'), (2, N'y');
UPDATE t SET a = 5 WHERE id = 1;
DELETE FROM t WHERE id = 1;                          -- físico
UPDATE t SET deleted_at = SYSDATETIME() WHERE id = 1; -- lógico
UPDATE t SET deleted_at = NULL WHERE id = 1;          -- restaurar

-- CONSULTAS
SELECT TOP 10 DISTINCT a AS alias FROM t WHERE x = 1 AND y IN (1,2) AND z LIKE N'A%' ORDER BY a DESC;
SELECT a, COUNT(*) FROM t GROUP BY a HAVING COUNT(*) > 1;

-- JOINS
FROM hija h  JOIN padre p ON p.id = h.padre_id            -- INNER
FROM padre p LEFT JOIN hija h ON h.padre_id = p.id         -- todos los padres
 ... WHERE h.id IS NULL                                    -- los padres SIN hijas
FROM a FULL OUTER JOIN b ON ...                            -- todo de los dos lados
FROM a CROSS JOIN b                                        -- todas las combinaciones

-- VISTAS Y PROCEDIMIENTOS
GO  CREATE OR ALTER VIEW vw_x AS SELECT ... ;  GO          DROP VIEW IF EXISTS vw_x;
GO  CREATE OR ALTER PROCEDURE sp_x @p INT AS BEGIN ... END; GO     EXEC sp_x @p = 1;

-- TRANSACCIONES
BEGIN TRANSACTION;  ...  COMMIT;   --  o   ROLLBACK;
```

---

## 18. Cómo armar la base de un caso nuevo

Cuando el examen traiga un caso (por ejemplo, una tienda), sigue **siempre el mismo orden**:

| # | Paso | Cómo |
|---|---|---|
| 1 | **Identifica las tablas** | Los sustantivos del caso: cliente, producto, pedido... |
| 2 | **Sepáralas en maestras y transaccionales** | Maestras: cliente, producto. Transaccional: pedido (con fecha y varias FK) |
| 3 | **Define columnas y tipos** | Una columna por dato; `NVARCHAR` para textos, `DECIMAL` para dinero |
| 4 | **Ponles restricciones** | `UNIQUE` a lo que no se repite (dni, correo), `CHECK` a los rangos, `NOT NULL` a lo obligatorio |
| 5 | **Dibuja las relaciones** | 1 a N: la FK va en la tabla "muchos". N a N: tabla intermedia |
| 6 | **Crea primero las tablas padre** | Sin llaves foráneas; después las que las usan |
| 7 | **Agrega `deleted_at`** | En las tablas que pidan eliminación lógica |
| 8 | **Inserta datos de prueba** | Primero las padre, al final las hijas (mínimo 10 en la maestra principal) |
| 9 | **Prueba las restricciones** | Un `INSERT` que viole cada una, para demostrarlas |
| 10 | **Escribe los JOIN y las vistas** | Una consulta por cada pregunta del caso |

Plantilla del script (el orden importa):

```sql
CREATE DATABASE MiCaso;
GO
USE MiCaso;
GO
-- 1) tablas SIN llaves foráneas
CREATE TABLE cliente  ( ... );
CREATE TABLE producto ( ... );
-- 2) tablas CON llaves foráneas
CREATE TABLE pedido   ( ..., CONSTRAINT FK_pedido_cliente FOREIGN KEY (cliente_id) REFERENCES cliente (id) );
-- 3) datos: padres primero
INSERT INTO cliente ...;
INSERT INTO pedido ...;
-- 4) vistas
GO
CREATE VIEW vw_pedidos_detalle AS SELECT ... ;
GO
```

**El proyecto real** (`MatriculaCloud`) sigue exactamente esta estructura:
[`init/01_matricula_cloud.sql`](init/01_matricula_cloud.sql) crea las 8 tablas con sus restricciones y datos, e [`init/02_vistas.sql`](init/02_vistas.sql) las vistas. Las consultas están en [`../docs/consultas-joins.sql`](../docs/consultas-joins.sql) y la explicación de cada tabla en [`../docs/diccionario-datos.md`](../docs/diccionario-datos.md).

---

## 19. Ejercicios con solución

Resuélvelos **tú primero** y abre la solución para comparar. Todos usan la base `PracticaSQL` de esta guía.

**1.** Lista los estudiantes **activos**, ordenados por apellido.

<details>
<summary>Ver solución</summary>

```sql
SELECT nombres, apellidos FROM estudiante WHERE deleted_at IS NULL ORDER BY apellidos;
```

**Resultado:**

```text
nombres | apellidos
--------+-----------
Ana     | Díaz Rojas
Marta   | López Vega
Sofía   | Mena Cruz
Luis    | Pérez Soto
José    | Ríos León
Diego   | Torres Gil

(6 filas)
```

</details>

**2.** Muestra cada **curso con su carrera y su profesor**, incluyendo los cursos **sin profesor**.

<details>
<summary>Ver solución</summary>

```sql
SELECT c.nombre AS curso, ca.nombre AS carrera, p.apellidos AS profesor
FROM curso c
JOIN carrera ca      ON ca.id = c.carrera_id
LEFT JOIN profesor p ON p.id  = c.profesor_id
ORDER BY c.nombre;
```

**Resultado:**

```text
curso          | carrera                | profesor
---------------+------------------------+---------
Base de Datos  | Desarrollo de Software | Ramos
Contabilidad I | Contabilidad           | Vargas
Costos         | Contabilidad           | NULL
Programación   | Desarrollo de Software | Vargas
Redes          | Desarrollo de Software | Ramos

(5 filas)
```

</details>

**3.** ¿Qué **carreras no tienen ningún curso**?

<details>
<summary>Ver solución</summary>

```sql
SELECT ca.nombre AS carrera
FROM carrera ca
LEFT JOIN curso c ON c.carrera_id = ca.id
WHERE c.id IS NULL;
```

**Resultado:**

```text
carrera
----------
Enfermería

(1 fila)
```

</details>

**4.** Para cada carrera, el **total de estudiantes distintos matriculados** (incluye las carreras con 0).

<details>
<summary>Ver solución</summary>

```sql
SELECT ca.nombre AS carrera, COUNT(DISTINCT m.estudiante_id) AS estudiantes
FROM carrera ca
LEFT JOIN curso c     ON c.carrera_id = ca.id
LEFT JOIN matricula m ON m.curso_id   = c.id
GROUP BY ca.id, ca.nombre
ORDER BY estudiantes DESC, carrera;
```

**Resultado:**

```text
carrera                | estudiantes
-----------------------+------------
Desarrollo de Software |           4
Contabilidad           |           2
Enfermería             |           0

(3 filas)
```

</details>

**5.** Estudiantes con **más de una matrícula**, con la cantidad.

<details>
<summary>Ver solución</summary>

```sql
SELECT e.nombres, e.apellidos, COUNT(*) AS matriculas
FROM estudiante e
JOIN matricula m ON m.estudiante_id = e.id
GROUP BY e.id, e.nombres, e.apellidos
HAVING COUNT(*) > 1
ORDER BY matriculas DESC, e.nombres;
```

**Resultado:**

```text
nombres | apellidos  | matriculas
--------+------------+-----------
Ana     | Díaz Rojas |          2
Luis    | Pérez Soto |          2
Marta   | López Vega |          2

(3 filas)
```

</details>

**6.** Crea una **vista** `vw_aprobados` con los estudiantes que tienen nota **de 11 o más**, y consúltala.

<details>
<summary>Ver solución</summary>

```sql
GO
CREATE VIEW vw_aprobados AS
SELECT e.nombres + N' ' + e.apellidos AS estudiante, c.nombre AS curso, m.nota
FROM matricula m
JOIN estudiante e ON e.id = m.estudiante_id
JOIN curso c      ON c.id = m.curso_id
WHERE m.nota >= 11;
GO
```

```sql
SELECT * FROM vw_aprobados ORDER BY nota DESC, estudiante;
```

**Resultado:**

```text
estudiante       | curso          | nota
-----------------+----------------+-----
Ana Díaz Rojas   | Programación   |   18
Luis Pérez Soto  | Contabilidad I |   17
Marta López Vega | Contabilidad I |   16
Ana Díaz Rojas   | Base de Datos  |   15
Marta López Vega | Costos         |   14
Luis Pérez Soto  | Base de Datos  |   12

(6 filas)
```

</details>

**7.** Agrega a `curso` la columna `modalidad` (obligatoria, por defecto `'presencial'`, solo se admite `'presencial'` o `'virtual'`). Marca "Redes" como virtual y prueba que `'mixta'` falla.

<details>
<summary>Ver solución</summary>

```sql
ALTER TABLE curso ADD modalidad NVARCHAR(15) NOT NULL
    CONSTRAINT DF_curso_modalidad DEFAULT N'presencial'
    CONSTRAINT CK_curso_modalidad CHECK (modalidad IN (N'presencial', N'virtual'));
GO                                                     -- GO antes de usar la columna nueva

UPDATE curso SET modalidad = N'virtual' WHERE nombre = N'Redes';
```

```sql
SELECT nombre, modalidad FROM curso ORDER BY id;
```

**Resultado:**

```text
nombre         | modalidad
---------------+-----------
Base de Datos  | presencial
Programación   | presencial
Contabilidad I | presencial
Costos         | presencial
Redes          | virtual

(5 filas)
```

```sql
UPDATE curso SET modalidad = N'mixta' WHERE nombre = N'Redes';
```

**Resultado (error esperado):**

```text
Msg 547, Level 16, State 1, Line 1
The UPDATE statement conflicted with the CHECK constraint "CK_curso_modalidad". The conflict occurred in database "PracticaSQL", table "dbo.curso", column 'modalidad'.
The statement has been terminated.
```

</details>

**8.** Elimina **lógicamente** a Sofía y comprueba que ya no aparece en la vista `vw_matriculas_detalle`. Luego **restáurala**.

<details>
<summary>Ver solución</summary>

```sql
UPDATE estudiante SET deleted_at = SYSDATETIME() WHERE nombres = N'Sofía';
SELECT COUNT(*) AS matriculas_de_sofia_en_la_vista FROM vw_matriculas_detalle WHERE estudiante LIKE N'Sofía%';

UPDATE estudiante SET deleted_at = NULL WHERE nombres = N'Sofía';
SELECT COUNT(*) AS matriculas_de_sofia_tras_restaurar FROM vw_matriculas_detalle WHERE estudiante LIKE N'Sofía%';
```

**Resultado:**

```text
matriculas_de_sofia_en_la_vista
-------------------------------
                              0

(1 fila)

matriculas_de_sofia_tras_restaurar
----------------------------------
                                 1

(1 fila)
```

</details>

---

## 20. Limpieza

Para borrar toda la base de práctica, **sal de ella** (`USE master`) y bórrala:

```sql
USE master;
GO
DROP DATABASE PracticaSQL;
GO
```

Si dice *"cannot drop database ... because it is currently in use"* (hay otra pestaña o conexión abierta), fuerza el cierre de las demás conexiones y bórrala:

```sql
USE master;
GO
ALTER DATABASE PracticaSQL SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
DROP DATABASE PracticaSQL;
GO
```

Ahora ya sabes lo que pide la rúbrica de base de datos: **diseñar tablas maestras y transaccionales con sus relaciones, crear las restricciones, insertar, modificar, listar y eliminar lógicamente, y consultar con `JOIN` y vistas.** Practícalo con un caso distinto: sigue la sección 18 con la tienda, el hospital o el gimnasio, y vuelve a esta guía cuando algo falle (sección 16).
