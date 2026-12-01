# Backend — Matrícula Cloud (Spring Boot 4 · Java 25 · SQL Server)

API REST con **CRUD de 8 tablas, eliminación lógica y restaurar, importar (CSV / Excel), exportar (PDF / Excel) y Swagger**. Es la **plantilla para la hackatón**: todo el código lleva comentarios en español y las marcas **`CAMBIAR AL CASO`** / **`CÓMO ADAPTAR`** indican qué tocar cuando el caso sea otro.

- Los **ejemplos de peticiones, respuestas y mensajes de error** de este documento son **reales**: se capturaron ejecutando este mismo backend contra SQL Server.
- La **plantilla para una tabla nueva** (sección 10) se probó de punta a punta antes de incluirla.

> Documentos hermanos: [`README.md`](README.md) (visión general) · [`database/README.md`](database/README.md) (SQL) · [`frontend/README.md`](frontend/README.md) (Angular) · [`DOCKER.md`](DOCKER.md) · [`MANUAL-AWS.md`](MANUAL-AWS.md).

## Contenido

1. [Qué incluye](#1-qué-incluye) · 2. [Rúbrica](#2-qué-cubre-de-la-rúbrica) · 3. [Cómo ejecutarlo](#3-cómo-ejecutarlo) · 4. [Estructura](#4-estructura-y-flujo) · 5. [Cómo se creó](#5-cómo-se-creó-el-proyecto)
6. [El código](#6-el-código-archivo-por-archivo) · 7. [Endpoints](#7-endpoints) · 8. [Ejemplos reales](#8-ejemplos-reales-de-peticiones-y-respuestas) · 9. [Swagger y Postman](#9-probar-con-swagger-y-postman)
10. [Tabla nueva](#10-agregar-una-tabla-nueva-o-adaptarlo-al-caso) · 11. [Errores](#11-errores-frecuentes) · 12. [Emergencias](#12-comandos-de-emergencia) · 13. [Checklist](#13-checklist-de-prueba)

---

## 1. Qué incluye

| Tecnología | Versión | Para qué |
|---|---|---|
| **Spring Boot** | 4.2.0 (Spring Framework 7, Hibernate 7, Tomcat 11) | Base del proyecto y servidor web |
| **Java** | **25** (`java.version` del `pom.xml`) | Lenguaje |
| Spring Data JPA | incluido en Boot | Acceso a la base sin escribir SQL |
| Driver `mssql-jdbc` | 13.x | Conexión a SQL Server |
| **springdoc-openapi** | 2.8.9 | **Swagger** en `/swagger-ui.html` |
| Apache POI (`poi-ooxml`) | 5.3.0 | Leer y escribir **Excel** |
| OpenPDF | 2.0.5 | Generar **PDF** |
| Lombok | incluido | `@Data` genera getters y setters |

**Qué hace:** 8 tablas con CRUD (`estudiantes`, `carrera`, `sede`, `periodo`, `promotor`, `profesor`, `curso`, `matricula`), eliminación **lógica** (y **restaurar**) en las que tienen `deleted_at`, importar y exportar estudiantes, CORS para el frontend y configuración por variables de entorno (lista para Docker y AWS).

---

## 2. Qué cubre de la rúbrica

| Criterio | Dónde está |
|---|---|
| Registrar y editar un registro (Swagger / Postman) | `POST /api/{recurso}` y `PUT /api/{recurso}/{id}` |
| Eliminar y **restaurar** un registro | `DELETE /api/{recurso}/{id}` y `PUT /api/{recurso}/{id}/restaurar` |
| Importar CSV o Excel (mínimo 10 registros) | `POST /api/estudiantes/importar/csv` y `.../importar` |
| Exportar PDF y Excel (mínimo 10 registros) | `GET /api/estudiantes/exportar/pdf` y `.../exportar/excel` |
| Base con restricciones y **eliminación lógica** | Las aplica SQL Server; el backend solo marca `deleted_at` |
| Conexión a la base de datos | `application.properties` (con variables de entorno) |

---

## 3. Cómo ejecutarlo

**Requisitos:** **JDK 25** (`java -version` debe decir `25`), **Docker Desktop** (para la base de datos) y nada más: Maven ya viene en el proyecto (`mvnw`).

### A) La base de datos (en Docker)

Desde la carpeta del proyecto:

```bash
docker compose up -d sqlserver db-init
```

Crea SQL Server en el puerto **1450** de tu PC y carga la base `MatriculaCloud` con sus tablas y datos (`docker compose logs db-init` debe terminar con `Base MatriculaCloud lista.`). Si ya tienes un SQL Server corriendo en el 1450 (por ejemplo, tu contenedor de práctica), usa ese.

### B) El backend

```bash
# Windows (PowerShell)
.\mvnw.cmd spring-boot:run

# Linux / Mac
./mvnw spring-boot:run
```

Espera a que aparezca **`Started MatriculaCloudApplication`** (unos 10 segundos; la primera vez descarga dependencias). También puedes abrir `MatriculaCloudApplication.java` en tu editor y pulsar **Run**.

| Qué | Dirección |
|---|---|
| **Swagger** (probar los endpoints) | http://localhost:8080/swagger-ui.html |
| Definición OpenAPI (JSON) | http://localhost:8080/v3/api-docs |
| Una ruta de la API | http://localhost:8080/api/carreras |

**Si el puerto 8080 está ocupado** (otro proyecto): cambia el puerto con la variable `PORT`:

```powershell
$env:PORT = "8081"
.\mvnw.cmd spring-boot:run
```

### C) Todo en Docker (base + backend + frontend)

```bash
docker compose up -d --build
```

### D) Generar el `.jar` y ejecutarlo

```powershell
.\mvnw.cmd clean package -DskipTests
java -jar target\matricula-cloud-0.0.1-SNAPSHOT.jar
```

### Variables de entorno

Todo se configura **sin tocar el código**. Si no defines nada, se usan los valores por defecto (los de tu PC):

| Variable | Por defecto | Para qué |
|---|---|---|
| `PORT` | `8080` | Puerto del backend |
| `DB_URL` | `jdbc:sqlserver://localhost:1450;databaseName=MatriculaCloud;encrypt=true;trustServerCertificate=true` | Dónde está la base de datos |
| `DB_USER` | `sa` | Usuario de SQL Server |
| `DB_PASSWORD` | `Admin12345` | Contraseña |
| `CORS_ORIGINS` | `http://localhost:4200` | Origen del frontend que puede llamar a la API (varios, separados por coma) |

PowerShell: `$env:DB_PASSWORD = "otra"` · Linux: `DB_PASSWORD=otra ./mvnw spring-boot:run`. En Docker o AWS se pasan con `-e` o en el `.env` del compose.

---

## 4. Estructura y flujo

```text
matricula-cloud/
├── pom.xml                      <- dependencias y versión de Java
├── mvnw, mvnw.cmd, .mvn/        <- Maven incluido (no hay que instalarlo)
├── Dockerfile                   <- imagen del backend
└── src/main/
    ├── resources/application.properties        <- conexión a la base y puerto
    └── java/pe/edu/vallegrande/matriculacloud/
        ├── MatriculaCloudApplication.java      <- arranque (botón Run)
        ├── entity/        <- una clase por tabla de SQL
        ├── repository/    <- acceso a la base (interfaces, sin SQL)
        ├── service/       <- lógica (+ EstudianteArchivoService: importar/exportar)
        ├── controller/    <- las URL que se ven en Swagger
        └── config/        <- CorsConfig (permisos para el frontend)
```

**Una petición siempre recorre el mismo camino:**

```text
Swagger / Postman / Angular ──► Controller ──► Service ──► Repository ──► SQL Server
                                  la URL        la lógica    el acceso      la base
                             (@RestController)  (@Service)  (JpaRepository)  (Entity = tabla)
```

| Capa | Hace | No hace |
|---|---|---|
| **Entity** | Describe la tabla: un atributo por columna | No tiene lógica |
| **Repository** | Lee y guarda (`findAll`, `save`...) | No decide nada |
| **Service** | Aplica la lógica: busca, cambia campos, marca `deleted_at` | No conoce las URL |
| **Controller** | Recibe la petición, llama al service, devuelve JSON | No tiene lógica |

---

## 5. Cómo se creó el proyecto

En **https://start.spring.io** con estos valores:

| Campo | Valor |
|---|---|
| Project / Language | **Maven** / **Java** |
| Spring Boot | **4.2.0** |
| Group / Artifact | `pe.edu.vallegrande` / `matricula-cloud` |
| Packaging / Configuration | Jar / Properties |
| Java | **25** |
| **Dependencies** | **Spring Web** · **Spring Data JPA** · **MS SQL Server Driver** · **Lombok** · **Validation** |

Después, **a mano en el `pom.xml`** (no están en el Initializr): `springdoc-openapi-starter-webmvc-ui` (Swagger), `poi-ooxml` (Excel) y `openpdf` (PDF). El `pom.xml` completo está en la sección 6.

Luego se crean las carpetas `entity`, `repository`, `service`, `controller` y `config` dentro del paquete principal, y se escribe `application.properties`.

**Orden para cada tabla:** SQL → Entity → Repository → Service → Controller → probar en Swagger.

---

## 6. El código, archivo por archivo

Cada bloque es el **contenido real** del archivo. Los largos van plegados: pulsa para abrir.

### 6.1 Configuración

`src/main/resources/application.properties`

```properties
# ============================================================
# CONFIGURACIÓN DEL BACKEND
# Cada valor es ${VARIABLE:valor_por_defecto}:
#   - En tu PC no defines nada y se usa el valor por defecto (el de después de los dos puntos).
#   - En Docker / AWS se define la variable de entorno y esa tiene prioridad (sin tocar este archivo).
# CAMBIAR AL CASO: el puerto de SQL Server (1450), el nombre de la base y la contraseña.
# ============================================================

spring.application.name=matricula-cloud

# Puerto donde corre el backend. Swagger: http://localhost:8080/swagger-ui.html
# Si el 8080 está ocupado (otro proyecto en Docker) usa 8081  ->  variable PORT
server.port=${PORT:8080}

# ---- Conexión a SQL Server ----
# localhost:1450        -> puerto de tu PC mapeado al contenedor (docker run ... -p 1450:1433)
# databaseName          -> la base que creaste en SSMS
# encrypt / trustServerCertificate -> aceptar el certificado propio del contenedor (sin esto falla la conexión)
# En AWS la variable DB_URL apunta a la IP PRIVADA de la instancia de la base de datos:
#   DB_URL=jdbc:sqlserver://10.0.2.10:1433;databaseName=MatriculaCloud;encrypt=true;trustServerCertificate=true
spring.datasource.url=${DB_URL:jdbc:sqlserver://localhost:1450;databaseName=MatriculaCloud;encrypt=true;trustServerCertificate=true}
spring.datasource.username=${DB_USER:sa}
spring.datasource.password=${DB_PASSWORD:Admin12345}
spring.datasource.driver-class-name=com.microsoft.sqlserver.jdbc.SQLServerDriver

# ---- JPA / Hibernate ----
# none = Hibernate NO crea ni modifica tablas: las tablas las creas tú con el script SQL.
spring.jpa.hibernate.ddl-auto=none
# Muestra en la terminal el SQL que ejecuta cada endpoint (útil para entender y depurar)
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
```

<details>
<summary><code>pom.xml</code> — ver código</summary>

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
	xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
	<modelVersion>4.0.0</modelVersion>
	<parent>
		<groupId>org.springframework.boot</groupId>
		<artifactId>spring-boot-starter-parent</artifactId>
		<version>4.2.0</version>
		<relativePath/> <!-- lookup parent from repository -->
	</parent>
	<groupId>pe.edu.vallegrande</groupId>
	<artifactId>matricula-cloud</artifactId>
	<version>0.0.1-SNAPSHOT</version>
	<name/>
	<description/>
	<url/>
	<licenses>
		<license/>
	</licenses>
	<developers>
		<developer/>
	</developers>
	<scm>
		<connection/>
		<developerConnection/>
		<tag/>
		<url/>
	</scm>
	<properties>
		<java.version>25</java.version>
	</properties>
	<dependencies>
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-data-jpa</artifactId>
			<!-- JPA + Hibernate: convierte las clases @Entity en consultas SQL (Repository) -->
		</dependency>
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-validation</artifactId>
			<!-- Validaciones con anotaciones (@NotBlank, @Size...), por si el caso las pide -->
		</dependency>
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-webmvc</artifactId>
			<!-- Spring Web: @RestController, endpoints REST y servidor Tomcat embebido -->
		</dependency>

		<dependency>
			<groupId>com.microsoft.sqlserver</groupId>
			<artifactId>mssql-jdbc</artifactId>
			<!-- DRIVER de SQL Server: sin esto no hay conexión a la base (se configura en application.properties) -->
			<scope>runtime</scope>
		</dependency>
		<dependency>
			<groupId>org.springdoc</groupId>
			<artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
			<!-- SWAGGER: pantalla para probar los endpoints en http://localhost:8080/swagger-ui.html -->
			<version>2.8.9</version>
		</dependency>
		<dependency>
			<groupId>org.apache.poi</groupId>
			<artifactId>poi-ooxml</artifactId>
			<!-- EXCEL (.xlsx): leer y escribir archivos para importar y exportar. El CSV no necesita librería -->
			<version>5.3.0</version>
		</dependency>
		<dependency>
			<groupId>com.github.librepdf</groupId>
			<artifactId>openpdf</artifactId>
			<!-- PDF: generar el reporte PDF al exportar -->
			<version>2.0.5</version>
		</dependency>
		<dependency>
			<groupId>org.projectlombok</groupId>
			<artifactId>lombok</artifactId>
			<optional>true</optional>
			<!-- LOMBOK: genera getters y setters con @Data. Si marca error rojo, falta la extensión Lombok en el IDE -->
		</dependency>
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-data-jpa-test</artifactId>
			<scope>test</scope>
		</dependency>
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-validation-test</artifactId>
			<scope>test</scope>
		</dependency>
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-webmvc-test</artifactId>
			<scope>test</scope>
		</dependency>
	</dependencies>

	<build>
		<plugins>
			<plugin>
				<groupId>org.springframework.boot</groupId>
				<artifactId>spring-boot-maven-plugin</artifactId>
			</plugin>
			<plugin>
				<groupId>org.apache.maven.plugins</groupId>
				<artifactId>maven-compiler-plugin</artifactId>
				<executions>
					<execution>
						<id>default-compile</id>
						<phase>compile</phase>
						<goals>
							<goal>compile</goal>
						</goals>
						<configuration>
							<annotationProcessorPaths>
								<path>
									<groupId>org.projectlombok</groupId>
									<artifactId>lombok</artifactId>
								</path>
							</annotationProcessorPaths>
						</configuration>
					</execution>
					<execution>
						<id>default-testCompile</id>
						<phase>test-compile</phase>
						<goals>
							<goal>testCompile</goal>
						</goals>
						<configuration>
							<annotationProcessorPaths>
								<path>
									<groupId>org.projectlombok</groupId>
									<artifactId>lombok</artifactId>
								</path>
							</annotationProcessorPaths>
						</configuration>
					</execution>
				</executions>
			</plugin>
		</plugins>
	</build>

</project>
```

</details>

`src/main/java/pe/edu/vallegrande/matriculacloud/MatriculaCloudApplication.java`

```java
package pe.edu.vallegrande.matriculacloud;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de arranque. Se ejecuta esta clase (botón Run) para levantar el backend.
 *
 * @SpringBootApplication busca automáticamente los @Entity, @Repository, @Service y @RestController
 * que estén en este paquete y en los de abajo (entity, repository, service, controller).
 * Por eso TODAS las clases deben quedar dentro de pe.edu.vallegrande.matriculacloud.
 *
 * ESTRUCTURA DEL PROYECTO (una capa por carpeta):
 *   entity      -> una clase por tabla de SQL
 *   repository  -> acceso a la base de datos (interfaces)
 *   service     -> lógica del negocio
 *   controller  -> endpoints que se ven en Swagger
 *
 * ORDEN PARA AGREGAR UNA TABLA NUEVA: Entity -> Repository -> Service -> Controller.
 * Swagger: http://localhost:8080/swagger-ui.html
 */
@SpringBootApplication
public class MatriculaCloudApplication {

	public static void main(String[] args) {
		SpringApplication.run(MatriculaCloudApplication.class, args);
	}

}
```

### 6.2 Entity: una clase por tabla

`Estudiante` es la referencia (trae la tabla de tipos SQL → Java). `Carrera` no tiene `deleted_at`; `Curso` y `Matricula` muestran las **llaves foráneas** con `@ManyToOne`.

`src/main/java/pe/edu/vallegrande/matriculacloud/entity/Estudiante.java`

```java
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
```

<details>
<summary><code>src/main/java/pe/edu/vallegrande/matriculacloud/entity/Carrera.java</code> — ver código</summary>

```java
package pe.edu.vallegrande.matriculacloud.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

/**
 * ENTITY de la tabla carrera (explicación completa de las anotaciones en Estudiante.java).
 * Tabla simple: sin llaves foráneas y SIN deleted_at -> se elimina de verdad (eliminación física).
 */
@Entity
@Table(name = "carrera")
@Data
public class Carrera {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 100)   // NVARCHAR(100) NOT NULL UNIQUE
    private String profesion;
}
```

</details>

<details>
<summary><code>src/main/java/pe/edu/vallegrande/matriculacloud/entity/Curso.java</code> — ver código</summary>

```java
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
```

</details>

<details>
<summary><code>src/main/java/pe/edu/vallegrande/matriculacloud/entity/Matricula.java</code> — ver código</summary>

```java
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
```

</details>

### 6.3 Repository

`src/main/java/pe/edu/vallegrande/matriculacloud/repository/EstudianteRepository.java`

```java
package pe.edu.vallegrande.matriculacloud.repository;

import pe.edu.vallegrande.matriculacloud.entity.Estudiante;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * REPOSITORY = la capa que habla con la base de datos. Es una INTERFAZ: no se escribe SQL ni implementación.
 *
 * JpaRepository<Estudiante, Integer> = <la entidad, el tipo de su id>. Ya trae gratis:
 *   findAll(), findById(id), save(obj), delete(obj), deleteById(id), count(), existsById(id)
 *
 * CONSULTAS PROPIAS: Spring las crea SOLO a partir del NOMBRE del método.
 * Se usa el nombre del atributo JAVA (deletedAt), no el de la columna SQL (deleted_at).
 *
 * CAMBIAR AL CASO: cambia la entidad y el tipo del id. Declara solo los métodos que necesites.
 *
 * Más ejemplos por si el caso los pide (se declaran igual, sin SQL):
 *   Optional<Estudiante> findByDni(String dni);                          -> WHERE dni = ?
 *   List<Estudiante> findByApellidosContainingIgnoreCase(String texto);  -> LIKE '%texto%'
 *   List<Estudiante> findByDeletedAtIsNullOrderByApellidosAsc();         -> activos, ordenados
 *   long countByDeletedAtIsNull();                                       -> cuántos activos hay
 */
public interface EstudianteRepository extends JpaRepository<Estudiante, Integer> {

    // WHERE deleted_at IS NULL  -> solo los activos (para la eliminación lógica)
    List<Estudiante> findByDeletedAtIsNull();

    // WHERE deleted_at IS NOT NULL  -> los eliminados lógicamente (para elegir cuál restaurar)
    List<Estudiante> findByDeletedAtIsNotNull();

    // true si ya existe alguien con ese dni / correo (lo usa la importación para no duplicar)
    boolean existsByDni(String dni);

    boolean existsByCorreo(String correo);
}
```

<details>
<summary><code>src/main/java/pe/edu/vallegrande/matriculacloud/repository/CarreraRepository.java</code> — ver código</summary>

```java
package pe.edu.vallegrande.matriculacloud.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.matriculacloud.entity.Carrera;

/**
 * REPOSITORY de Carrera (explicación completa en EstudianteRepository.java).
 * Sin métodos propios: findAll, save, findById y delete ya vienen en JpaRepository.
 * No tiene deleted_at, por eso no hay findByDeletedAtIsNull().
 */
public interface CarreraRepository extends JpaRepository<Carrera, Integer> {

}
```

</details>

### 6.4 Service

`src/main/java/pe/edu/vallegrande/matriculacloud/service/EstudianteService.java`

```java
package pe.edu.vallegrande.matriculacloud.service;

import pe.edu.vallegrande.matriculacloud.entity.Estudiante;
import pe.edu.vallegrande.matriculacloud.repository.EstudianteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * SERVICE = la lógica del negocio. Está entre el Controller (que recibe la petición)
 * y el Repository (que habla con la base de datos).
 *
 * CÓMO ADAPTARLO A OTRA TABLA (caso del examen):
 *   1. Cambia la entidad y el repository (Estudiante -> la tuya).
 *   2. En actualizar(), copia SOLO los campos que se pueden editar (el dni no se cambia).
 *   3. Si la tabla tiene deleted_at -> eliminarLogico() (pone la fecha).
 *      Si no la tiene -> eliminar() con repository.delete(existente) (borra la fila).
 *
 * Los 4 métodos de siempre: listar, guardar, actualizar y eliminar.
 */
@Service                                   // Spring crea y administra esta clase
public class EstudianteService {

    @Autowired                             // Spring entrega el repository ya creado
    private EstudianteRepository repository;

    // LISTAR: solo los activos (deleted_at IS NULL)
    public List<Estudiante> listarActivos() {
        return repository.findByDeletedAtIsNull();
    }

    // CREAR: save() hace INSERT cuando el objeto no tiene id
    public Estudiante guardar(Estudiante estudiante) {
        return repository.save(estudiante);
    }

    // ACTUALIZAR: busca por id, cambia los campos editables y guarda (save() hace UPDATE cuando ya hay id)
    public Estudiante actualizar(Integer id, Estudiante datos) {
        Estudiante existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Estudiante no encontrado"));   // si no existe, error
        existente.setCorreo(datos.getCorreo());
        existente.setNombres(datos.getNombres());
        existente.setApellidos(datos.getApellidos());
        return repository.save(existente);
    }

    // ELIMINAR LÓGICO: no borra la fila, solo marca la fecha en deleted_at.
    // Por eso luego desaparece del listado pero sigue en la tabla.
    public void eliminarLogico(Integer id) {
        Estudiante existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Estudiante no encontrado"));
        existente.setDeletedAt(LocalDateTime.now());
        repository.save(existente);
    }

    // LISTAR ELIMINADOS: los que tienen deleted_at con fecha (para elegir cuál restaurar)
    public List<Estudiante> listarEliminados() {
        return repository.findByDeletedAtIsNotNull();
    }

    // RESTAURAR: lo contrario de eliminarLogico(). deleted_at vuelve a NULL y el registro reaparece en el listado.
    public Estudiante restaurar(Integer id) {
        Estudiante existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Estudiante no encontrado"));
        existente.setDeletedAt(null);
        return repository.save(existente);
    }
}
```

<details>
<summary><code>src/main/java/pe/edu/vallegrande/matriculacloud/service/CarreraService.java</code> — ver código</summary>

```java
package pe.edu.vallegrande.matriculacloud.service;

import pe.edu.vallegrande.matriculacloud.entity.Carrera;
import pe.edu.vallegrande.matriculacloud.repository.CarreraRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * SERVICE de Carrera (explicación completa en EstudianteService.java).
 * Sin deleted_at -> el listado trae todo (findAll) y eliminar() borra la fila de verdad.
 */
@Service
public class CarreraService {

    @Autowired
    private CarreraRepository repository;

    // LISTAR: todas (la tabla no tiene "activos")
    public List<Carrera> listar() {
        return repository.findAll();
    }

    public Carrera guardar(Carrera carrera) {
        return repository.save(carrera);
    }

    public Carrera actualizar(Integer id, Carrera datos) {
        Carrera existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Carrera no encontrada"));
        existente.setProfesion(datos.getProfesion());
        return repository.save(existente);
    }

    // ELIMINAR FÍSICO: borra la fila. Si la carrera tiene cursos o matrículas, SQL Server lo bloquea (FK).
    public Carrera eliminar(Integer id) {
        Carrera existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Carrera no encontrada"));
        repository.delete(existente);
        return existente;
    }
}
```

</details>

### 6.5 Controller

`src/main/java/pe/edu/vallegrande/matriculacloud/controller/EstudianteController.java`

```java
package pe.edu.vallegrande.matriculacloud.controller;

import pe.edu.vallegrande.matriculacloud.entity.Estudiante;
import pe.edu.vallegrande.matriculacloud.service.EstudianteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CONTROLLER = define las URLs (endpoints) que ve Swagger.
 * Solo recibe la petición, llama al Service y devuelve el resultado. Aquí no va lógica.
 *
 *   GET    /api/estudiantes        -> listar
 *   POST   /api/estudiantes        -> crear      (datos en el cuerpo JSON)
 *   PUT    /api/estudiantes/{id}   -> actualizar (id en la URL + datos en el cuerpo)
 *   DELETE /api/estudiantes/{id}   -> eliminar   (id en la URL)
 *   GET    /api/estudiantes/eliminados       -> listar los eliminados (lógicamente)
 *   PUT    /api/estudiantes/{id}/restaurar   -> restaurar un eliminado
 *
 * CÓMO ADAPTARLO A OTRA TABLA (caso del examen):
 *   1. Cambia la ruta de @RequestMapping (en plural: /api/cursos).
 *   2. Cambia la entidad y el service (Estudiante -> la tuya) y los nombres de los métodos que llamas.
 *   3. Si es eliminación física, el service se llama eliminar(); si es lógica, eliminarLogico().
 */
@RestController                          // clase que responde peticiones HTTP y devuelve JSON
@RequestMapping("/api/estudiantes")      // ruta base de todos los endpoints de esta clase
public class EstudianteController {

    @Autowired
    private EstudianteService service;

    @GetMapping                          // GET /api/estudiantes
    public List<Estudiante> listar() {
        return service.listarActivos();
    }

    // @RequestBody: convierte el JSON del cuerpo de la petición en un objeto Estudiante
    @PostMapping                         // POST /api/estudiantes
    public Estudiante crear(@RequestBody Estudiante estudiante) {
        return service.guardar(estudiante);
    }

    // @PathVariable: toma el {id} de la URL (/api/estudiantes/3 -> id = 3)
    @PutMapping("/{id}")                 // PUT /api/estudiantes/{id}
    public Estudiante actualizar(@PathVariable Integer id, @RequestBody Estudiante estudiante) {
        return service.actualizar(id, estudiante);
    }

    @DeleteMapping("/{id}")              // DELETE /api/estudiantes/{id}
    public void eliminar(@PathVariable Integer id) {
        service.eliminarLogico(id);
    }

    // Los eliminados lógicamente (deleted_at con fecha): de aquí se elige cuál restaurar
    @GetMapping("/eliminados")           // GET /api/estudiantes/eliminados
    public List<Estudiante> listarEliminados() {
        return service.listarEliminados();
    }

    // Deshace la eliminación lógica: deleted_at vuelve a NULL y el registro reaparece en el listado
    @PutMapping("/{id}/restaurar")       // PUT /api/estudiantes/{id}/restaurar
    public Estudiante restaurar(@PathVariable Integer id) {
        return service.restaurar(id);
    }
}
```

<details>
<summary><code>src/main/java/pe/edu/vallegrande/matriculacloud/controller/CarreraController.java</code> — ver código</summary>

```java
package pe.edu.vallegrande.matriculacloud.controller;

import pe.edu.vallegrande.matriculacloud.entity.Carrera;
import pe.edu.vallegrande.matriculacloud.service.CarreraService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CONTROLLER de Carrera (explicación completa en EstudianteController.java).
 * Eliminación física: el DELETE llama a service.eliminar().
 */
@RestController
@RequestMapping("/api/carreras")
public class CarreraController {

    @Autowired
    private CarreraService service;

    @GetMapping                                   // GET /api/carreras
    public List<Carrera> listar() {
        return service.listar();
    }

    @PostMapping                                  // POST /api/carreras
    public Carrera crear(@RequestBody Carrera carrera) {
        return service.guardar(carrera);
    }

    @PutMapping("/{id}")                          // PUT /api/carreras/{id}
    public Carrera actualizar(@PathVariable Integer id, @RequestBody Carrera carrera) {
        return service.actualizar(id, carrera);
    }

    // El {id} va en la ruta y se recibe con @PathVariable: así se elimina por id
    @DeleteMapping("/{id}")                       // DELETE /api/carreras/{id}
    public Carrera eliminar(@PathVariable Integer id) {
        return service.eliminar(id);
    }
}
```

</details>

### 6.6 Importar y exportar

<details>
<summary><code>src/main/java/pe/edu/vallegrande/matriculacloud/service/EstudianteArchivoService.java</code> — ver código</summary>

```java
package pe.edu.vallegrande.matriculacloud.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import pe.edu.vallegrande.matriculacloud.entity.Estudiante;
import pe.edu.vallegrande.matriculacloud.repository.EstudianteRepository;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * IMPORTAR / EXPORTAR estudiantes: Excel (.xlsx), CSV y PDF.
 *
 * ESTRUCTURA DEL ARCHIVO (en este orden de columnas):
 *   DNI | Correo | Nombres | Apellidos      (fila 1 = encabezado, los datos empiezan en la fila 2)
 *
 * CÓMO ADAPTARLO A OTRA TABLA (caso del examen):
 *   1. Cambia COLUMNAS por los títulos de tu tabla.
 *   2. Cambia las 4 lecturas de columna (c[0], c[1]... / getCell(0), getCell(1)...) por tus campos.
 *   3. Cambia las validaciones y el guardado dentro de procesarFila().
 *   Excel y CSV comparten procesarFila(): la validación se escribe UNA sola vez.
 */
@Service
public class EstudianteArchivoService {

    // Títulos de las columnas. Se usan al exportar (Excel y PDF) y documentan el formato al importar.
    private static final String[] COLUMNAS = {"DNI", "Correo", "Nombres", "Apellidos"};

    @Autowired
    private EstudianteRepository repository;

    // ============================================================
    // IMPORTAR
    // Devuelve {"importados": N, "errores": ["Fila 3: ...", ...]}
    // Una fila mala NO detiene la carga: se anota el error y se sigue con la siguiente.
    // ============================================================

    // ---- Importar desde EXCEL (.xlsx) ----
    public Map<String, Object> importarExcel(MultipartFile archivo) throws IOException {
        List<String> errores = new ArrayList<>();
        int importados = 0;
        DataFormatter formato = new DataFormatter();   // lee cada celda como texto (un DNI numérico no sale como 7200001.0)

        try (Workbook libro = WorkbookFactory.create(archivo.getInputStream())) {
            Sheet hoja = libro.getSheetAt(0);          // primera hoja del libro

            // Fila 0 = encabezado, por eso se empieza en 1
            for (int i = 1; i <= hoja.getLastRowNum(); i++) {
                Row fila = hoja.getRow(i);
                if (fila == null) {
                    continue;                          // fila vacía
                }

                // Columna 0 = DNI, 1 = Correo, 2 = Nombres, 3 = Apellidos
                String dni = formato.formatCellValue(fila.getCell(0)).trim();
                String correo = formato.formatCellValue(fila.getCell(1)).trim();
                String nombres = formato.formatCellValue(fila.getCell(2)).trim();
                String apellidos = formato.formatCellValue(fila.getCell(3)).trim();

                // i + 1 = número de fila tal como la ve el usuario en Excel (empieza en 1)
                if (procesarFila(dni, correo, nombres, apellidos, i + 1, errores)) {
                    importados++;
                }
            }
        }
        return Map.of("importados", importados, "errores", errores);
    }

    // ---- Importar desde CSV (texto plano, sin librerías extra) ----
    // Excel en español guarda los CSV con ";" y otros programas con ",": se aceptan los dos.
    public Map<String, Object> importarCsv(MultipartFile archivo) throws IOException {
        List<String> errores = new ArrayList<>();
        int importados = 0;

        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(archivo.getInputStream(), StandardCharsets.UTF_8))) {

            lector.readLine();                         // salta la línea del encabezado
            String linea;
            int numeroFila = 1;                        // la línea 1 fue el encabezado
            while ((linea = lector.readLine()) != null) {
                numeroFila++;
                if (linea.isBlank()) {
                    continue;                          // ignora líneas vacías
                }

                // El -1 conserva las columnas vacías del final (por ejemplo "a,b,c," sigue teniendo 4)
                String[] c = linea.split("[,;]", -1);
                if (c.length < 4) {
                    errores.add("Fila " + numeroFila + ": faltan columnas (se esperan 4)");
                    continue;
                }

                // c[0] = DNI, c[1] = Correo, c[2] = Nombres, c[3] = Apellidos
                if (procesarFila(c[0].trim(), c[1].trim(), c[2].trim(), c[3].trim(), numeroFila, errores)) {
                    importados++;
                }
            }
        }
        return Map.of("importados", importados, "errores", errores);
    }

    // ---- Validación y guardado de UNA fila (la usan Excel y CSV) ----
    // Devuelve true si guardó al estudiante; false si anotó un error en la lista.
    // CAMBIAR AL CASO: aquí van las reglas de tu tabla y los setX() de tu entidad.
    private boolean procesarFila(String dni, String correo, String nombres, String apellidos,
                                 int numeroFila, List<String> errores) {
        if (!dni.matches("\\d{8}")) {                              // exactamente 8 dígitos
            errores.add("Fila " + numeroFila + ": el DNI debe tener 8 dígitos");
        } else if (correo.isEmpty() || !correo.contains("@")) {
            errores.add("Fila " + numeroFila + ": correo inválido");
        } else if (nombres.isEmpty() || apellidos.isEmpty()) {
            errores.add("Fila " + numeroFila + ": nombres y apellidos son obligatorios");
        } else if (repository.existsByDni(dni)) {                  // respeta el UNIQUE de la tabla
            errores.add("Fila " + numeroFila + ": el DNI " + dni + " ya existe");
        } else if (repository.existsByCorreo(correo)) {            // respeta el UNIQUE de la tabla
            errores.add("Fila " + numeroFila + ": el correo " + correo + " ya existe");
        } else {
            Estudiante estudiante = new Estudiante();
            estudiante.setDni(dni);
            estudiante.setCorreo(correo);
            estudiante.setNombres(nombres);
            estudiante.setApellidos(apellidos);
            repository.save(estudiante);
            return true;
        }
        return false;
    }

    // ============================================================
    // EXPORTAR
    // Devuelven los bytes del archivo; el Controller los envía como descarga.
    // Solo se exportan los estudiantes activos (deleted_at IS NULL).
    // ============================================================

    // ---- Exportar a EXCEL ----
    public byte[] exportarExcel() throws IOException {
        List<Estudiante> estudiantes = repository.findByDeletedAtIsNull();

        try (Workbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Sheet hoja = libro.createSheet("Estudiantes");     // nombre de la pestaña

            // Fila 0: encabezados
            Row cabecera = hoja.createRow(0);
            for (int c = 0; c < COLUMNAS.length; c++) {
                cabecera.createCell(c).setCellValue(COLUMNAS[c]);
            }

            // Filas siguientes: un estudiante por fila (mismo orden que COLUMNAS)
            int numeroFila = 1;
            for (Estudiante e : estudiantes) {
                Row fila = hoja.createRow(numeroFila++);
                fila.createCell(0).setCellValue(e.getDni());
                fila.createCell(1).setCellValue(e.getCorreo());
                fila.createCell(2).setCellValue(e.getNombres());
                fila.createCell(3).setCellValue(e.getApellidos());
            }

            // Ajusta el ancho de cada columna a su contenido
            for (int c = 0; c < COLUMNAS.length; c++) {
                hoja.autoSizeColumn(c);
            }

            libro.write(salida);
            return salida.toByteArray();
        }
    }

    // ---- Exportar a PDF (OpenPDF) ----
    public byte[] exportarPdf() throws IOException {
        List<Estudiante> estudiantes = repository.findByDeletedAtIsNull();

        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Document documento = new Document();
            PdfWriter.getInstance(documento, salida);
            documento.open();

            documento.add(new Paragraph("Listado de estudiantes"));    // título del PDF
            documento.add(new Paragraph(" "));                         // línea en blanco

            // Tabla con tantas columnas como títulos (la primera fila son los encabezados)
            PdfPTable tabla = new PdfPTable(COLUMNAS.length);
            tabla.setWidthPercentage(100);
            for (String columna : COLUMNAS) {
                tabla.addCell(columna);
            }
            for (Estudiante e : estudiantes) {
                tabla.addCell(e.getDni());
                tabla.addCell(e.getCorreo());
                tabla.addCell(e.getNombres());
                tabla.addCell(e.getApellidos());
            }
            documento.add(tabla);

            documento.close();
            return salida.toByteArray();
        } catch (DocumentException e) {
            throw new IOException("No se pudo generar el PDF", e);
        }
    }
}
```

</details>

<details>
<summary><code>src/main/java/pe/edu/vallegrande/matriculacloud/controller/EstudianteArchivoController.java</code> — ver código</summary>

```java
package pe.edu.vallegrande.matriculacloud.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import pe.edu.vallegrande.matriculacloud.service.EstudianteArchivoService;

import java.io.IOException;
import java.util.Map;

/**
 * ENDPOINTS de importar y exportar estudiantes (la lógica está en EstudianteArchivoService).
 *
 *   POST /api/estudiantes/importar        -> sube un Excel (.xlsx)
 *   POST /api/estudiantes/importar/csv    -> sube un CSV
 *   GET  /api/estudiantes/exportar/excel  -> descarga estudiantes.xlsx
 *   GET  /api/estudiantes/exportar/pdf    -> descarga estudiantes.pdf
 *
 * Comparte la ruta base con EstudianteController sin chocar: las subrutas son distintas.
 * CAMBIAR AL CASO: la ruta base y el service que se llama.
 */
@RestController
@RequestMapping("/api/estudiantes")
public class EstudianteArchivoController {

    @Autowired
    private EstudianteArchivoService service;

    // Subir archivo: consumes = multipart/form-data. En Swagger aparece el botón "Choose File".
    // @RequestParam("archivo") = nombre del campo del formulario donde viaja el archivo.
    @PostMapping(value = "/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> importarExcel(@RequestParam("archivo") MultipartFile archivo) throws IOException {
        return service.importarExcel(archivo);
    }

    @PostMapping(value = "/importar/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> importarCsv(@RequestParam("archivo") MultipartFile archivo) throws IOException {
        return service.importarCsv(archivo);
    }

    // Descargar archivo: se devuelve el contenido (byte[]) con su tipo. Swagger y Postman muestran el botón de descarga.
    //
    // OJO: aquí NO se envía la cabecera Content-Disposition a propósito. Chrome la trata como "descarga" y, cuando
    // el frontend pide el PDF con fetch/XHR, le entrega una respuesta 204 VACÍA (el archivo no llega a Angular).
    // Sin esa cabecera llega completo; el nombre del archivo lo pone el frontend (utils/descarga.ts).
    @GetMapping("/exportar/excel")
    public ResponseEntity<byte[]> exportarExcel() throws IOException {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(service.exportarExcel());
    }

    @GetMapping("/exportar/pdf")
    public ResponseEntity<byte[]> exportarPdf() throws IOException {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .body(service.exportarPdf());
    }
}
```

</details>

### 6.7 CORS

<details>
<summary><code>src/main/java/pe/edu/vallegrande/matriculacloud/config/CorsConfig.java</code> — ver código</summary>

```java
package pe.edu.vallegrande.matriculacloud.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS = permiso para que el frontend (Angular) llame a este backend desde otro puerto o servidor.
 * Sin esto el navegador bloquea las peticiones (error "blocked by CORS policy"). Postman y Swagger no lo necesitan.
 *
 * CAMBIAR AL CASO: el origen del frontend. En local es http://localhost:4200 (Angular).
 * Al desplegar en AWS se define con la variable de entorno CORS_ORIGINS, por ejemplo:
 *   CORS_ORIGINS=http://IP_PUBLICA_DEL_FRONTEND
 * Varios orígenes se separan con coma.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Value("${CORS_ORIGINS:http://localhost:4200}")
    private String[] origenes;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")                              // todos los endpoints de la API
                .allowedOrigins(origenes)
                .allowedMethods("GET", "POST", "PUT", "DELETE")
                .exposedHeaders("Content-Disposition");             // para que Angular lea el nombre del archivo descargado
    }
}
```

</details>

Las demás tablas (`Sede`, `Periodo`, `Promotor`, `Profesor`) siguen **exactamente el mismo patrón**: lee el archivo de la tabla más parecida y cambia los nombres.

---

## 7. Endpoints

Generados a partir del **OpenAPI real** del backend (`/v3/api-docs`): 46 endpoints.

| Recurso | Ruta base | Listar `GET` | Crear `POST` | Editar `PUT /{id}` | Eliminar `DELETE /{id}` | Restaurar `PUT /{id}/restaurar` | Eliminados `GET .../eliminados` | Eliminación |
|---|---|:-:|:-:|:-:|:-:|:-:|:-:|---|
| **carrera** | `/api/carreras` | ✔ | ✔ | ✔ | ✔ | — | — | física |
| **curso** | `/api/cursos` | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | lógica |
| **estudiante** | `/api/estudiantes` | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | lógica |
| **matricula** | `/api/matriculas` | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | lógica |
| **periodo** | `/api/periodos` | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | lógica |
| **profesor** | `/api/profesores` | ✔ | ✔ | ✔ | ✔ | — | — | física |
| **promotor** | `/api/promotores` | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | lógica |
| **sede** | `/api/sedes` | ✔ | ✔ | ✔ | ✔ | — | — | física |

**Importar y exportar (estudiantes)**

| Método | Ruta | Qué hace | Cuerpo |
|---|---|---|---|
| `GET` | `/api/estudiantes/exportar/excel` | Descarga los estudiantes activos en **Excel** | — |
| `GET` | `/api/estudiantes/exportar/pdf` | Descarga los estudiantes activos en **PDF** | — |
| `POST` | `/api/estudiantes/importar` | Importa un archivo **Excel** (.xlsx) | `multipart/form-data`, campo **`archivo`** |
| `POST` | `/api/estudiantes/importar/csv` | Importa un archivo **CSV** | `multipart/form-data`, campo **`archivo`** |

**Reglas comunes**

- El `{id}` va **en la URL** (`/api/carreras/3`); los datos van **en el cuerpo** como JSON.
- **Eliminación lógica** = el `DELETE` solo marca `deleted_at`; el registro desaparece del listado, pero sigue en la tabla. `GET .../eliminados` lo muestra y `PUT .../{id}/restaurar` lo recupera. **Eliminación física** = el `DELETE` borra la fila (y la base lo impide si otra tabla depende de ella).
- Las **relaciones** se envían como un objeto con solo su `id`: `"carrera": { "id": 1 }`.
- Una restricción de la base (`UNIQUE`, `FOREIGN KEY`, `CHECK`) que se viola responde **HTTP 500**.

---

## 8. Ejemplos reales de peticiones y respuestas

### Listar (`GET /api/carreras`)

```json
[
  {
    "id": 2,
    "profesion": "Contabilidad"
  },
  {
    "id": 1,
    "profesion": "Desarrollo de Software"
  },
  {
    "id": 3,
    "profesion": "Enfermería"
  }
]
```

### Crear con relaciones (`POST /api/cursos`)

Cuerpo de la petición: cada relación es un objeto con su `id`.

```json
{
  "nombre": "Redes",
  "horas": 4,
  "carrera": {
    "id": 1
  },
  "profesor": {
    "id": 2
  }
}
```

Respuesta:

```json
{
  "carrera": {
    "id": 1,
    "profesion": null
  },
  "creditos": 3,
  "deletedAt": null,
  "horas": 4,
  "id": 4,
  "nombre": "Redes",
  "profesor": {
    "apellidos": null,
    "dni": null,
    "id": 2,
    "nombres": null
  }
}
```

> **La respuesta de un `POST` o `PUT` trae las relaciones solo con el `id`** (los demás campos salen `null`). No es un error: para verlas completas, haz un `GET`.

### Crear una matrícula (5 relaciones)

Petición:

```json
{
  "estudiante": {
    "id": 6
  },
  "carrera": {
    "id": 1
  },
  "periodo": {
    "id": 1
  },
  "promotor": {
    "id": 1
  },
  "sede": {
    "id": 1
  }
}
```

Respuesta (el `id` y la `fecha` los pone el sistema; `fecha` toma la de hoy por defecto):

```json
{
  "carrera": {
    "id": 1,
    "profesion": null
  },
  "deletedAt": null,
  "estudiante": {
    "apellidos": null,
    "correo": null,
    "deletedAt": null,
    "dni": null,
    "id": 6,
    "nombres": null
  },
  "fecha": "2026-12-01",
  "id": 6,
  "periodo": {
    "anio": null,
    "ciclo": null,
    "createdAt": null,
    "deletedAt": null,
    "id": 1,
    "updatedAt": null
  },
  "promotor": {
    "apellidos": null,
    "deletedAt": null,
    "dni": null,
    "id": 1,
    "nombre": null
  },
  "sede": {
    "ciudad": null,
    "id": 1,
    "nombre": null
  }
}
```

### Eliminar lógicamente, listar eliminados y restaurar

`DELETE /api/matriculas/6` devuelve el registro con `deletedAt` **lleno**:

```json
{
  "carrera": {
    "id": 1,
    "profesion": "Desarrollo de Software"
  },
  "deletedAt": "2026-12-01T07:50:35.247939",
  "estudiante": {
    "apellidos": "Torres Gil",
    "correo": "diego.torres@mail.com",
    "deletedAt": null,
    "dni": "71000006",
    "id": 6,
    "nombres": "Diego"
  },
  "fecha": "2026-12-01",
  "id": 6,
  "periodo": {
    "anio": 2026,
    "ciclo": 1,
    "createdAt": "2026-12-01T12:50:10.2298674",
    "deletedAt": null,
    "id": 1,
    "updatedAt": null
  },
  "promotor": {
    "apellidos": "Paredes",
    "deletedAt": null,
    "dni": "70000001",
    "id": 1,
    "nombre": "Lucía"
  },
  "sede": {
    "ciudad": "Lima",
    "id": 1,
    "nombre": "Sede Central"
  }
}
```

`GET /api/matriculas/eliminadas` ahora lo lista:

```text
GET /api/matriculas/eliminadas  ->  1 elemento(s)
  { "id": 6, ..., "deletedAt": "2026-12-01T07:58:40.1642799", ... }
```

`PUT /api/matriculas/6/restaurar` lo recupera: `deletedAt` vuelve a `null`.

```json
{
  "carrera": {
    "id": 1,
    "profesion": "Desarrollo de Software"
  },
  "deletedAt": null,
  "estudiante": {
    "apellidos": "Torres Gil",
    "correo": "diego.torres@mail.com",
    "deletedAt": null,
    "dni": "71000006",
    "id": 6,
    "nombres": "Diego"
  },
  "fecha": "2026-12-01",
  "id": 6,
  "periodo": {
    "anio": 2026,
    "ciclo": 1,
    "createdAt": "2026-12-01T12:50:10.2298674",
    "deletedAt": null,
    "id": 1,
    "updatedAt": null
  },
  "promotor": {
    "apellidos": "Paredes",
    "deletedAt": null,
    "dni": "70000001",
    "id": 1,
    "nombre": "Lucía"
  },
  "sede": {
    "ciudad": "Lima",
    "id": 1,
    "nombre": "Sede Central"
  }
}
```

### Una restricción de la base se viola (HTTP 500)

Enviar **otra vez** la misma matrícula (estudiante + carrera + periodo repetidos) rompe el `UNIQUE`:

```text
{"timestamp":"2026-12-01T12:50:35.752Z","status":500,"error":"Internal Server Error","path":"/api/matriculas"}
HTTP 500
```

La respuesta solo dice 500: **el motivo exacto está en la consola del backend** (busca `Violation of UNIQUE KEY constraint ...`).

### Importar un archivo

`POST /api/estudiantes/importar/csv` con `docs/estudiantes-ejemplo.csv` (10 filas):

```json
{
  "errores": [],
  "importados": 10
}
```

Con un Excel que trae filas malas (DNI de 7 dígitos, DNI repetido, correo sin `@`), **las buenas entran y las malas se reportan con su número de fila**:

```json
{
  "errores": [
    "Fila 5: el DNI debe tener 8 dígitos",
    "Fila 6: el DNI 71000001 ya existe",
    "Fila 7: correo inválido"
  ],
  "importados": 3
}
```

### Exportar

`GET /api/estudiantes/exportar/pdf` y `.../exportar/excel` devuelven el archivo (por eso Swagger muestra un botón **Download file**):

```text
HTTP/1.1 200 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/pdf
Content-Length: 2052
Date: Tue, 01 Dec 2026 12:50:37 GMT
```

```text
HTTP/1.1 200 
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Type: application/vnd.openxmlformats-officedocument.spreadsheetml.sheet
Content-Length: 4456
Date: Tue, 01 Dec 2026 12:50:37 GMT
```

> Estas respuestas **no llevan `Content-Disposition`** a propósito: Chrome entrega vacío un PDF que trae esa cabecera cuando lo pide Angular. El nombre del archivo lo pone el frontend.

---

## 9. Probar con Swagger y Postman

### Swagger (http://localhost:8080/swagger-ui.html)

1. Abre el grupo (por ejemplo **carrera-controller**) y el endpoint (por ejemplo `POST /api/carreras`).
2. Pulsa **Try it out**, edita el JSON del cuerpo y pulsa **Execute**.
3. Mira el **código HTTP** y la **respuesta** que aparecen debajo.
4. **Subir un archivo** (`importar`): en *Try it out* aparece **Choose File**; elige el `.csv` o `.xlsx`.
5. **Descargar** (`exportar`): tras *Execute*, pulsa **Download file**.

### Postman

| Quiero | Cómo |
|---|---|
| Crear / editar | Método `POST` o `PUT` → URL → pestaña **Body** → **raw** → tipo **JSON** → pega el JSON |
| Eliminar / restaurar | Método `DELETE` o `PUT` con la URL del endpoint, sin cuerpo |
| **Importar** | `POST` a `.../importar/csv` → **Body → form-data** → una fila con la clave **`archivo`**, cambia su tipo a **File** y elige el archivo |
| **Exportar** | `GET` a `.../exportar/pdf` → botón **Send and Download** (o *Save Response → Save to a file*) |

El nombre de la clave del archivo es **`archivo`** (el mismo del `@RequestParam("archivo")` del controller): con otro nombre, el backend no lo encuentra.

---

## 10. Agregar una tabla nueva (o adaptarlo al caso)

Ejemplo: el caso trae `producto` (`id`, `nombre`, `precio`, `stock`, una categoría y `deleted_at`). **Esta plantilla se probó completa** contra SQL Server: crear, editar, eliminar lógico, restaurar y las tres restricciones.

### Paso 1 · La tabla en SQL (primero la padre)

`skeleton/producto.sql`

```sql
-- Tablas del ejemplo. Primero la tabla padre (categoria) y después la que tiene la llave foránea (producto).
CREATE TABLE categoria (
    id     INT IDENTITY(1,1) PRIMARY KEY,
    nombre NVARCHAR(80) NOT NULL UNIQUE
);

CREATE TABLE producto (
    id           INT IDENTITY(1,1) PRIMARY KEY,
    nombre       NVARCHAR(100)  NOT NULL,
    precio       DECIMAL(10,2)  NOT NULL,
    stock        INT            NOT NULL CONSTRAINT DF_producto_stock DEFAULT 0,
    categoria_id INT            NOT NULL,
    deleted_at   DATETIME2      NULL,                    -- eliminación lógica

    CONSTRAINT UQ_producto_nombre    UNIQUE (nombre),
    CONSTRAINT CK_producto_precio    CHECK (precio > 0),
    CONSTRAINT FK_producto_categoria FOREIGN KEY (categoria_id) REFERENCES categoria (id)
);
```

### Paso 2 · Entity (un atributo por columna)

`skeleton/Producto.java`

```java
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

import java.math.BigDecimal;
import java.time.LocalDateTime;

// 1) ENTITY: una clase por tabla. Un atributo por columna (mismo tipo, mismas restricciones).
@Entity
@Table(name = "producto")                       // nombre EXACTO de la tabla en SQL Server
@Data                                           // Lombok: getters y setters
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)      // IDENTITY(1,1) en SQL
    private Integer id;

    @Column(nullable = false, unique = true, length = 100)   // NVARCHAR(100) NOT NULL UNIQUE
    private String nombre;

    @Column(nullable = false, precision = 10, scale = 2)     // DECIMAL(10,2) NOT NULL
    private BigDecimal precio;

    @Column(nullable = false)
    private Integer stock = 0;                               // INT NOT NULL DEFAULT 0

    @ManyToOne(optional = false)                             // llave foránea NOT NULL
    @JoinColumn(name = "categoria_id")                       // columna FK en la tabla producto
    private Categoria categoria;

    @Column(name = "deleted_at")                             // eliminación lógica (quítalo si la tabla no la tiene)
    private LocalDateTime deletedAt;
}
```

| Columna SQL | Atributo Java |
|---|---|
| `INT` | `Integer` |
| `SMALLINT`, `TINYINT` | `Short` |
| `BIGINT` | `Long` |
| `NVARCHAR(n)`, `VARCHAR(n)`, `CHAR(n)` | `String` |
| `DECIMAL(p,s)` | `BigDecimal` (con `precision` y `scale` en `@Column`) |
| `BIT` | `Boolean` |
| `DATE` | `LocalDate` |
| `DATETIME2` | `LocalDateTime` |
| `NOT NULL` / `UNIQUE` / largo | `nullable = false` / `unique = true` / `length = n` |
| Llave foránea | un atributo del **tipo de la otra entity** con `@ManyToOne` + `@JoinColumn(name = "columna_fk")` |
| Columna con guion bajo (`deleted_at`) | atributo en camelCase (`deletedAt`) con `@Column(name = "deleted_at")` |

### Paso 3 · Repository

`skeleton/ProductoRepository.java`

```java
package pe.edu.vallegrande.matriculacloud.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.matriculacloud.entity.Producto;

import java.util.List;

// 2) REPOSITORY: interfaz. JpaRepository<Entidad, TipoDelId> ya trae findAll, findById, save y delete.
public interface ProductoRepository extends JpaRepository<Producto, Integer> {

    List<Producto> findByDeletedAtIsNull();         // WHERE deleted_at IS NULL    (solo con deleted_at)

    List<Producto> findByDeletedAtIsNotNull();      // WHERE deleted_at IS NOT NULL (para restaurar)
}
```

### Paso 4 · Service

<details>
<summary><code>skeleton/ProductoService.java</code> — ver código</summary>

```java
package pe.edu.vallegrande.matriculacloud.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import pe.edu.vallegrande.matriculacloud.entity.Producto;
import pe.edu.vallegrande.matriculacloud.repository.ProductoRepository;

import java.time.LocalDateTime;
import java.util.List;

// 3) SERVICE: la lógica. Los 6 métodos de siempre.
@Service
public class ProductoService {

    @Autowired
    private ProductoRepository repository;

    public List<Producto> listarActivos() {
        return repository.findByDeletedAtIsNull();
    }

    public List<Producto> listarEliminados() {
        return repository.findByDeletedAtIsNotNull();
    }

    public Producto guardar(Producto producto) {
        return repository.save(producto);                    // INSERT (el objeto no trae id)
    }

    // Se copian SOLO los campos que se pueden editar
    public Producto actualizar(Integer id, Producto datos) {
        Producto existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado"));
        existente.setNombre(datos.getNombre());
        existente.setPrecio(datos.getPrecio());
        existente.setStock(datos.getStock());
        existente.setCategoria(datos.getCategoria());        // las relaciones se copian igual
        return repository.save(existente);                   // UPDATE (el objeto ya trae id)
    }

    public Producto eliminarLogico(Integer id) {             // marca deleted_at; no borra la fila
        Producto existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado"));
        existente.setDeletedAt(LocalDateTime.now());
        return repository.save(existente);
    }

    public Producto restaurar(Integer id) {                  // deleted_at vuelve a NULL
        Producto existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado"));
        existente.setDeletedAt(null);
        return repository.save(existente);
    }
}
```

</details>

### Paso 5 · Controller

<details>
<summary><code>skeleton/ProductoController.java</code> — ver código</summary>

```java
package pe.edu.vallegrande.matriculacloud.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import pe.edu.vallegrande.matriculacloud.entity.Producto;
import pe.edu.vallegrande.matriculacloud.service.ProductoService;

import java.util.List;

// 4) CONTROLLER: las URL que se ven en Swagger. Solo llama al service.
@RestController
@RequestMapping("/api/productos")                            // ruta base en plural
public class ProductoController {

    @Autowired
    private ProductoService service;

    @GetMapping                                              // GET    /api/productos
    public List<Producto> listar() {
        return service.listarActivos();
    }

    @GetMapping("/eliminados")                               // GET    /api/productos/eliminados
    public List<Producto> listarEliminados() {
        return service.listarEliminados();
    }

    @PostMapping                                             // POST   /api/productos   (JSON en el cuerpo)
    public Producto crear(@RequestBody Producto producto) {
        return service.guardar(producto);
    }

    @PutMapping("/{id}")                                     // PUT    /api/productos/{id}
    public Producto actualizar(@PathVariable Integer id, @RequestBody Producto producto) {
        return service.actualizar(id, producto);
    }

    @DeleteMapping("/{id}")                                  // DELETE /api/productos/{id}   (lógico)
    public Producto eliminar(@PathVariable Integer id) {
        return service.eliminarLogico(id);
    }

    @PutMapping("/{id}/restaurar")                           // PUT    /api/productos/{id}/restaurar
    public Producto restaurar(@PathVariable Integer id) {
        return service.restaurar(id);
    }
}
```

</details>

### Paso 6 · Probarlo

Reinicia el backend y prueba en Swagger. Estos fueron los resultados **reales** de la plantilla:

| Petición | Resultado |
|---|---|
| `POST /api/productos` con `{"nombre":"Gaseosa 500ml","precio":2.50,"stock":40,"categoria":{"id":1}}` | **200**, el producto con su `id` |
| `POST` sin `stock` | **200**, `stock` = 0 (el valor por defecto) |
| `PUT /api/productos/1` cambiando el precio | **200**, precio actualizado |
| `DELETE /api/productos/1` | **200**, con `deletedAt` lleno; sale de `GET /api/productos` y aparece en `/eliminados` |
| `PUT /api/productos/1/restaurar` | **200**, vuelve a aparecer |
| Nombre repetido · precio negativo · categoría inexistente | **500** (la restringe la base: `UNIQUE`, `CHECK`, `FOREIGN KEY`) |

### Variantes

| Si la tabla... | Cambia |
|---|---|
| **No tiene `deleted_at`** | Quita el campo `deletedAt` de la entity y los métodos `findByDeletedAt...` del repository. En el service, `listar()` usa `repository.findAll()` y `eliminar()` usa `repository.delete(existente)`; no hay `restaurar` |
| **No tiene relaciones** | Quita los `@ManyToOne` y sus `setX` del `actualizar` |
| **Tiene más relaciones** | Un `@ManyToOne` por cada llave foránea, y un `setX(datos.getX())` en `actualizar` (mira `Matricula.java`) |
| Necesita **importar / exportar** | En `EstudianteArchivoService`: cambia `COLUMNAS`, las lecturas por columna y `procesarFila()` (validaciones y guardado). Si necesitas `existsByX` en el repository, decláralo (mira `EstudianteRepository`) |

**Reglas que no hay que olvidar:** la ruta del controller va en **plural** (`/api/productos`); `@Table(name = ...)` y `@JoinColumn(name = ...)` llevan el nombre **exacto** de la base; las relaciones llegan como `{ "id": n }`.

---

## 11. Errores frecuentes

### Al arrancar

Todos estos mensajes se **provocaron a propósito** y son los que verás. (En el del puerto, el número es el del puerto que esté ocupado; en el de la base, el nombre es el que hayas puesto en `DB_URL`.)

| Lo que ves en la consola | Causa | Solución |
|---|---|---|
| `Web server failed to start. Port 8080 was already in use.` | Otro programa usa el puerto (tu otro proyecto en Docker, por ejemplo) | Cambia el puerto: `$env:PORT = "8081"`; o detén lo que lo usa (sección 12) |
| `Login failed for user 'sa'.` | La contraseña (`DB_PASSWORD`) no es la de SQL Server | Pon la misma con la que se creó el contenedor (`MSSQL_SA_PASSWORD`) |
| `Cannot open database "NoExiste" requested by the login. The login failed.` | La base de `DB_URL` no existe | Créala (los scripts de `database/init/`) o corrige `databaseName=` |
| `No se pudo realizar la conexión TCP/IP al host localhost, puerto 1999` | SQL Server no está encendido, o el puerto de `DB_URL` está mal | `docker ps` (debe verse el SQL Server); revisa el puerto (`1450` en local). *El driver traduce el mensaje al idioma de tu Windows; en inglés dice "The TCP/IP connection to the host ... has failed"* |
| `No property 'deletedAt' found for type 'Carrera'` | Copiaste `findByDeletedAtIsNull()` a un repository **cuya tabla no tiene `deleted_at`** | Quita ese método del repository (y el `deletedAt` que usa el service) |
| `Fatal error compiling: error: release version 25 not supported` | Estás compilando con una versión de Java menor que 25 | Instala JDK 25 y comprueba `java -version`; en el IDE elige ese JDK |
| `java.lang.Error: Unresolved compilation problems ... cannot be resolved` | Quedaron `.class` viejos compilados por el editor mientras un archivo estaba vacío o sin guardar | Guarda todo (`Ctrl+K S`) y ejecuta `.\mvnw.cmd clean compile` |

### Al usar la API

| Lo que ves | Causa | Solución |
|---|---|---|
| **HTTP 500** y en la consola `Invalid column name 'deleted_at'.` | El nombre de una columna de la entity no coincide con la tabla | Compara `@Column(name = ...)` / el nombre del atributo con la columna real en SQL |
| **HTTP 500** al crear o editar | La base rechazó el dato: `UNIQUE`, `FOREIGN KEY` o `CHECK` | Mira la consola: dice la restricción y el valor. Envía otro dato |
| **HTTP 500** al editar o eliminar un `id` | El `id` no existe (`RuntimeException("... no encontrado")`) | Usa un `id` que exista |
| **HTTP 400** | El JSON está mal formado, o falta el encabezado `Content-Type: application/json` | Revisa las comillas y las llaves; en Postman, **Body → raw → JSON** |
| **HTTP 404** | La ruta está mal escrita (por ejemplo `/api/producto` en vez de `/api/productos`) | Copia la ruta del Swagger |
| **HTTP 405** | El método no existe en esa ruta (por ejemplo un `PUT` sin `/{id}`) | Agrega el `{id}` a la URL |
| **HTTP 403**, solo desde el navegador | El origen del frontend no está en `CORS_ORIGINS` | Agrega ese origen. (Detrás de nginx no ocurre: nginx no reenvía `Origin`) |
| El PDF llega vacío (204) en Angular | El backend envió `Content-Disposition` | No la pongas en las respuestas de PDF (ver sección 8) |
| Rojo en el editor pero Maven compila | Falso positivo del servidor de Java del editor | Manda Maven (`.\mvnw.cmd clean compile`). `Ctrl+Shift+P` → *Java: Clean Java Language Server Workspace* |

---

## 12. Comandos de emergencia

| Quiero | Comando (PowerShell) |
|---|---|
| Ver qué usa el puerto 8080 | `netstat -ano \| findstr :8080` (el último número es el PID) |
| Cerrar ese proceso | `taskkill /PID 12345 /F` (cambia `12345` por el PID) |
| Compilar de cero | `.\mvnw.cmd clean compile` |
| Arrancar en otro puerto | `$env:PORT = "8081"; .\mvnw.cmd spring-boot:run` |
| Generar el `.jar` | `.\mvnw.cmd clean package -DskipTests` |
| Ver los logs del backend en Docker | `docker logs --tail 50 matricula-backend` |
| Ver si la base está encendida | `docker ps` (busca `sqlserver` en `Up`) |
| Empezar de cero con los datos | `docker compose down -v` y luego `docker compose up -d --build` |
| Probar un endpoint rápido | `curl.exe http://localhost:8080/api/carreras` |

---

## 13. Checklist de prueba

| Haz esto | Debe pasar |
|---|---|
| Arrancar el backend | Termina con `Started MatriculaCloudApplication` |
| Abrir Swagger | Muestra los 9 grupos de controllers |
| `GET /api/carreras` | **200** con 3 carreras |
| `POST /api/carreras` con una carrera nueva | **200** y la carrera con su `id` |
| El mismo `POST` otra vez | **500** (`UNIQUE`); la consola dice cuál |
| `PUT /api/carreras/{id}` | **200** con el dato cambiado |
| `DELETE /api/estudiantes/{id}` | **200** con `deletedAt` lleno; ya no sale en el `GET` |
| `GET /api/estudiantes/eliminados` | Lo lista |
| `PUT /api/estudiantes/{id}/restaurar` | **200** y vuelve al listado |
| `POST /api/estudiantes/importar/csv` con `docs/estudiantes-ejemplo.csv` | `"importados": 10` |
| El mismo archivo otra vez | `"importados": 0` y 10 errores "ya existe" |
| `GET /api/estudiantes/exportar/pdf` y `.../excel` | Se descargan los archivos |
| `DELETE /api/carreras/1` (tiene cursos) | **500**: la llave foránea lo impide |
