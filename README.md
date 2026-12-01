# Matrícula Cloud 360 — proyecto de práctica para la hackatón

Sistema completo de 3 capas, hecho como **plantilla reutilizable**: base de datos SQL Server, backend Spring Boot (Swagger) y frontend Angular, todo en Docker y desplegable en 3 instancias de AWS.
Todo el código lleva comentarios en español; las marcas **`CAMBIAR AL CASO`** indican qué tocar cuando el caso sea otro.

```text
Navegador ──► Frontend (Angular + nginx :80) ──/api──► Backend (Spring Boot :8080) ──► Base de datos (SQL Server :1433)
```

## Mapa de documentos

| Documento | Para qué |
|---|---|
| **este README** | Visión general y qué cambiar con el caso nuevo |
| [`BACKEND.md`](BACKEND.md) | **Backend**: cómo ejecutarlo, todo el código explicado, los 46 endpoints, ejemplos reales, la plantilla para una tabla nueva y los errores frecuentes |
| [`database/README.md`](database/README.md) | **Guía de SQL Server para aprender**: `CREATE`/`DROP TABLE`, llaves foráneas, restricciones, `JOIN`s, vistas y más, con resultados reales y ejercicios |
| [`frontend/README.md`](frontend/README.md) | Frontend: ejecutar, estructura, **todo el código explicado** y cómo adaptarlo |
| [`DOCKER.md`](DOCKER.md) | Docker y los 4 archivos compose |
| [`MANUAL-AWS.md`](MANUAL-AWS.md) | **Paso a paso para desplegar en AWS** (3 instancias, sin VPC propia, clonando el repositorio) |
| [`docs/`](docs/) | Diccionario de datos, consultas con JOIN y los archivos de ejemplo para importar (CSV y Excel, 10 estudiantes) |

## Estructura

```text
matricula-cloud/
├── pom.xml, mvnw, Dockerfile        <- BACKEND (Spring Boot 4, Java 25) y su imagen
├── src/main/java/.../matriculacloud/
│   ├── entity/                      <- una clase por tabla de SQL
│   ├── repository/                  <- acceso a la base (interfaces)
│   ├── service/                     <- lógica del negocio (+ EstudianteArchivoService: importar/exportar)
│   ├── controller/                  <- endpoints que se ven en Swagger
│   └── config/CorsConfig.java       <- permisos CORS para el frontend
├── src/main/resources/application.properties   <- conexión a la base (con variables de entorno)
├── database/                        <- BASE DE DATOS: Dockerfile.db + init-db.sh + init/*.sql
├── frontend/                        <- FRONTEND (Angular 19) y su Dockerfile con nginx
├── docker-compose.yml + .env        <- TODO EN UNO, en tu PC
├── deploy-aws/                      <- un compose por instancia de AWS (db, be, fe) + .env.example
├── docs/                            <- diccionario de datos, consultas JOIN y archivos de ejemplo para importar
├── DOCKER.md, MANUAL-AWS.md         <- guías
└── README.md                        <- este archivo
```

## Arranque rápido (en tu PC)

Necesitas Docker Desktop. Desde esta carpeta:

```bash
docker compose up -d --build
```

| Servicio | Dirección |
|---|---|
| Frontend | http://localhost:4200 |
| Swagger (backend) | http://localhost:8080/swagger-ui.html |
| SQL Server (SSMS) | `localhost,1450` · usuario `sa` · contraseña `Admin12345` |

Apagar: `docker compose down` (conserva los datos) · `docker compose down -v` (los borra).

Para programar sin Docker: base en Docker (`docker compose up -d sqlserver db-init`), backend con `.\mvnw.cmd spring-boot:run` y frontend con `cd frontend && npm start`.

## Qué cambiar cuando el caso sea otro

Para ver **todos** los puntos a adaptar, en VS Code pulsa `Ctrl+Shift+F` y busca **`CAMBIAR AL CASO`** (y también **`CÓMO ADAPTAR`**: son las cabeceras de cada capa con los pasos numerados). Las demás clases de la misma capa dicen "explicación completa en ..." y remiten al archivo de referencia (`Estudiante.java`, `EstudianteService.java`, `EstudianteController.java`, `estudiante.service.ts`...).

| Capa | Qué cambiar | Dónde |
|---|---|---|
| **Base de datos** | Reemplazar los scripts por los del caso | `database/init/01_...sql`, `02_...sql` |
| | Nombre de la base | `.env` → `DB_NAME` y el `CREATE DATABASE` del `01` (deben coincidir) |
| **Backend** | Una **entity** por tabla, con las mismas columnas y tipos | `entity/` (guía de tipos en `Estudiante.java`) |
| | Su **repository**, **service** y **controller** | copiar los de una tabla parecida y cambiar el nombre |
| | Conexión a la base | `application.properties` (nombre de la base por defecto) |
| | Importar / exportar | `EstudianteArchivoService` (`COLUMNAS`, `procesarFila`) |
| **Frontend** | Modelo, service y pantalla por tabla | `frontend/README.md` → sección 6 |
| | Rutas y menú | `app.routes.ts`, `app.component.html` |
| **Docker** | Si cambia la versión de Java | `Dockerfile` (`FROM eclipse-temurin:XX`) y `java.version` del `pom.xml` |
| **AWS** | Solo las variables | `deploy-aws/.env` en cada instancia |

**Orden recomendado para una tabla nueva:** SQL → entity → repository → service → controller → probar en Swagger → modelo → service → pantalla → probar en el navegador.

## Qué cubre de la rúbrica

| Criterio | Dónde |
|---|---|
| Diseño físico, tablas maestras y transaccionales, diccionario de datos | `docs/diccionario-datos.md` |
| Consultas y vistas con JOIN | `docs/consultas-joins.sql`, `database/init/02_vistas.sql` |
| Base con restricciones, 10 registros, modificar, listar y eliminación lógica | `database/init/01_matricula_cloud.sql` |
| Registrar, editar, eliminar y restaurar (Swagger) | `controller/` (`PUT /{id}/restaurar`, `GET /eliminados`) |
| Importar CSV / Excel, exportar PDF y Excel (Swagger) | `EstudianteArchivoController` |
| Angular: services, listar, CRUD, validación, reportes | `frontend/` |
| Despliegue en 3 instancias con Docker y BD aislada con túnel SSH | `MANUAL-AWS.md` |

## Reglas de este proyecto

- **Eliminación lógica:** las tablas con `deleted_at` no borran la fila: la marcan. `GET .../eliminados` lista los marcados y `PUT .../{id}/restaurar` los recupera.
- **Errores de restricción:** si SQL Server rechaza un dato (UNIQUE, FK, CHECK), el backend responde **500** y el frontend muestra un mensaje.
- **Los PDF no llevan `Content-Disposition`:** Chrome entrega vacío un PDF que trae esa cabecera cuando lo pide Angular. El frontend pone el nombre del archivo.
- **nginx no reenvía `Origin`:** si no, Spring responde 403 (CORS) a los POST, PUT y DELETE del navegador.
