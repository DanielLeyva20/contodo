# ============================================================
# DOCKERFILE del backend (2 etapas: compilar y ejecutar)
# Imagen resultante pequeña: solo lleva Java + el .jar, no Maven ni el código fuente.
#
# CÓMO USARLO (desde la carpeta del proyecto, donde está este archivo):
#   1) Construir la imagen:
#        docker build -t TU_USUARIO_DOCKERHUB/matricula-cloud:1.0 .
#   2) Probarla en local (la base corre en otro contenedor en el puerto 1450 de tu PC):
#        docker run -d --name matricula-be -p 8080:8080 \
#          -e DB_URL="jdbc:sqlserver://host.docker.internal:1450;databaseName=MatriculaCloud;encrypt=true;trustServerCertificate=true" \
#          -e DB_USER=sa -e DB_PASSWORD=Admin12345 \
#          TU_USUARIO_DOCKERHUB/matricula-cloud:1.0
#   3) Subirla a Docker Hub para bajarla en la instancia EC2:
#        docker login -u TU_USUARIO_DOCKERHUB
#        docker push TU_USUARIO_DOCKERHUB/matricula-cloud:1.0
#
# EN AWS (instancia del backend): la base se alcanza por su IP PRIVADA, no por localhost:
#        docker run -d --name matricula-be --restart unless-stopped -p 8080:8080 \
#          -e DB_URL="jdbc:sqlserver://10.0.2.10:1433;databaseName=MatriculaCloud;encrypt=true;trustServerCertificate=true" \
#          -e DB_USER=sa -e DB_PASSWORD=Admin12345 \
#          -e CORS_ORIGINS=http://IP_PUBLICA_DEL_FRONTEND \
#          TU_USUARIO_DOCKERHUB/matricula-cloud:1.0
#   Si cambias una variable hay que borrar y recrear el contenedor (docker rm -f matricula-be).
#
# CAMBIAR AL CASO: el nombre de la imagen y la versión de Java (debe coincidir con java.version del pom.xml).
# ============================================================

# ---- Etapa 1: compilar con Maven ----
FROM eclipse-temurin:25-jdk AS builder
WORKDIR /app

# Primero solo el pom: así Docker guarda en caché las dependencias y no las vuelve a bajar en cada cambio de código
COPY .mvn/ .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src ./src
RUN ./mvnw clean package -DskipTests -B

# ---- Etapa 2: ejecutar solo con Java ----
FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=builder /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
