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
