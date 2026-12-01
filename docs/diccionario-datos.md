# Diccionario de datos — Matrícula Cloud 360

Base de datos: `MatriculaCloud` (SQL Server 2022). Estructura leída de la base real.

> **Para el examen:** el criterio pide *identificar tablas maestras, transaccionales, relaciones y diccionario de datos*.
> Esta plantilla se rehace con el caso nuevo: una sección por tabla, con el mismo formato.

## 1. Clasificación de las tablas

| Tipo | Tablas | Qué son |
|---|---|---|
| **Maestras** | `sede`, `estudiantes`, `carrera`, `profesor`, `promotor`, `periodo`, `curso` | Datos de referencia. Se crean una vez y casi no cambian |
| **Transaccional** | `matricula` | Registra un hecho (una matrícula). Une varias tablas maestras y crece con el uso |

Regla para clasificar: si la tabla **nombra algo que existe** (una persona, un lugar, un curso) es maestra; si **registra algo que ocurrió** en una fecha, con varias llaves foráneas, es transaccional.

## 2. Diagrama de relaciones

```mermaid
erDiagram
    CARRERA     ||--o{ CURSO     : "tiene"
    PROFESOR    ||--o{ CURSO     : "dicta"
    ESTUDIANTES ||--o{ MATRICULA : "realiza"
    CARRERA     ||--o{ MATRICULA : "se matricula en"
    PERIODO     ||--o{ MATRICULA : "ocurre en"
    PROMOTOR    ||--o{ MATRICULA : "registra"
    SEDE        ||--o{ MATRICULA : "se atiende en"
```

Lectura: una carrera tiene muchos cursos; un estudiante puede tener muchas matrículas (en distintas carreras o periodos).

## 3. Relaciones (llaves foráneas)

| Tabla hija | Columna FK | Tabla padre | Cardinalidad |
|---|---|---|---|
| `curso` | `carrera_id` | `carrera(id)` | N cursos : 1 carrera |
| `curso` | `profesor_id` | `profesor(id)` | N cursos : 1 profesor |
| `matricula` | `estudiantes_id` | `estudiantes(id)` | N matrículas : 1 estudiante |
| `matricula` | `carrera_id` | `carrera(id)` | N matrículas : 1 carrera |
| `matricula` | `periodo_id` | `periodo(id)` | N matrículas : 1 periodo |
| `matricula` | `promotor_id` | `promotor(id)` | N matrículas : 1 promotor |
| `matricula` | `sede_id` | `sede(id)` | N matrículas : 1 sede |

## 4. Diccionario por tabla

Convenciones: **PK** = llave primaria · **FK** = llave foránea · **UQ** = único · **Nulo** = acepta valor vacío.
`deleted_at` es la columna de **eliminación lógica**: `NULL` = activo, con fecha = eliminado.

### 4.1 `sede` (maestra)
Sedes donde se atiende al estudiante.

| Columna | Tipo | Nulo | Clave | Descripción |
|---|---|---|---|---|
| `id` | INT IDENTITY | No | PK | Identificador autoincremental |
| `nombre` | NVARCHAR(80) | No | UQ | Nombre de la sede |
| `ciudad` | NVARCHAR(50) | No | | Ciudad (varias sedes pueden compartirla) |

### 4.2 `estudiantes` (maestra)
Personas que se matriculan.

| Columna | Tipo | Nulo | Clave | Descripción |
|---|---|---|---|---|
| `id` | INT IDENTITY | No | PK | Identificador autoincremental |
| `dni` | CHAR(8) | No | UQ | Documento de identidad |
| `correo` | NVARCHAR(100) | No | UQ | Correo electrónico |
| `nombres` | NVARCHAR(100) | No | | Nombres |
| `apellidos` | NVARCHAR(100) | No | | Apellidos |
| `deleted_at` | DATETIME2 | Sí | | Fecha de eliminación lógica |

### 4.3 `carrera` (maestra)
Carreras que se ofrecen.

| Columna | Tipo | Nulo | Clave | Descripción |
|---|---|---|---|---|
| `id` | INT IDENTITY | No | PK | Identificador autoincremental |
| `profesion` | NVARCHAR(100) | No | UQ | Nombre de la carrera |

### 4.4 `profesor` (maestra)
Docentes que dictan cursos.

| Columna | Tipo | Nulo | Clave | Descripción |
|---|---|---|---|---|
| `id` | INT IDENTITY | No | PK | Identificador autoincremental |
| `nombres` | NVARCHAR(100) | No | | Nombres |
| `apellidos` | NVARCHAR(100) | No | | Apellidos |
| `dni` | CHAR(8) | No | UQ | Documento de identidad (lo que identifica a la persona) |

### 4.5 `promotor` (maestra)
Personal que registra las matrículas.

| Columna | Tipo | Nulo | Clave | Descripción |
|---|---|---|---|---|
| `id` | INT IDENTITY | No | PK | Identificador autoincremental |
| `nombre` | NVARCHAR(100) | No | | Nombres (la columna es singular) |
| `apellidos` | NVARCHAR(100) | No | | Apellidos |
| `dni` | CHAR(8) | No | UQ | Documento de identidad |
| `deleted_at` | DATETIME2 | Sí | | Fecha de eliminación lógica |

### 4.6 `periodo` (maestra)
Periodos académicos (año + ciclo).

| Columna | Tipo | Nulo | Clave | Descripción |
|---|---|---|---|---|
| `id` | INT IDENTITY | No | PK | Identificador autoincremental |
| `anio` | SMALLINT | No | UQ (con `ciclo`) | Año. CHECK entre 2000 y 2100 |
| `ciclo` | TINYINT | No | UQ (con `anio`) | Ciclo. CHECK: solo 1 o 2 |
| `created_at` | DATETIME2 | No | | Fecha de creación. DEFAULT `SYSDATETIME()` |
| `updated_at` | DATETIME2 | Sí | | Fecha de la última modificación |
| `deleted_at` | DATETIME2 | Sí | | Fecha de eliminación lógica |

### 4.7 `curso` (maestra)
Cursos de cada carrera, con su profesor.

| Columna | Tipo | Nulo | Clave | Descripción |
|---|---|---|---|---|
| `id` | INT IDENTITY | No | PK | Identificador autoincremental |
| `nombre` | NVARCHAR(100) | No | UQ (con `carrera_id`) | Nombre del curso |
| `creditos` | TINYINT | No | | Créditos. DEFAULT 3. CHECK entre 1 y 8 |
| `horas` | TINYINT | No | | Horas del curso |
| `carrera_id` | INT | No | FK → `carrera` | Carrera a la que pertenece |
| `profesor_id` | INT | No | FK → `profesor` | Profesor que lo dicta |
| `deleted_at` | DATETIME2 | Sí | | Fecha de eliminación lógica |

### 4.8 `matricula` (transaccional)
Registro de la matrícula de un estudiante.

| Columna | Tipo | Nulo | Clave | Descripción |
|---|---|---|---|---|
| `id` | INT IDENTITY | No | PK | Identificador autoincremental |
| `estudiantes_id` | INT | No | FK → `estudiantes`; UQ (con `carrera_id`, `periodo_id`) | Estudiante matriculado |
| `carrera_id` | INT | No | FK → `carrera` | Carrera elegida |
| `periodo_id` | INT | No | FK → `periodo` | Periodo académico |
| `promotor_id` | INT | No | FK → `promotor` | Promotor que registró |
| `sede_id` | INT | No | FK → `sede` | Sede de atención |
| `fecha` | DATE | No | | Fecha de matrícula. DEFAULT hoy |
| `deleted_at` | DATETIME2 | Sí | | Fecha de eliminación lógica |

## 5. Restricciones de integridad

| Tabla | Restricción | Regla de negocio |
|---|---|---|
| `periodo` | `UQ (anio, ciclo)` | No se repite el mismo periodo |
| `periodo` | `CHECK` anio 2000–2100, ciclo 1 o 2 | Valores válidos |
| `curso` | `UQ (carrera_id, nombre)` | Una carrera no repite el nombre de un curso |
| `curso` | `CHECK` creditos 1–8 | Créditos válidos |
| `matricula` | `UQ (estudiantes_id, carrera_id, periodo_id)` | **No hay doble matrícula** |
| `matricula` | 5 FK `NOT NULL` | Toda matrícula tiene estudiante, carrera, periodo, promotor y sede |
