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
