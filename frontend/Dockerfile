# ============================================================
# DOCKERFILE del frontend (2 etapas: compilar Angular y servirlo con nginx).
# La imagen final solo lleva nginx + los archivos ya compilados, no Node.
#
# nginx hace dos cosas (ver nginx.conf.template):
#   1) sirve la aplicación Angular
#   2) reenvía las llamadas /api al backend. La dirección sale de la variable de entorno BACKEND_URL,
#      así la misma imagen sirve en local (http://backend:8080) y en AWS (http://IP_PRIVADA_DEL_BACKEND:8080).
#
# Construir y probar solo el frontend (desde esta carpeta):
#   docker build -t matricula-cloud-frontend:1.0 .
#   docker run -d -p 4200:80 -e BACKEND_URL=http://host.docker.internal:8080 matricula-cloud-frontend:1.0
#
# CAMBIAR AL CASO: nada aquí, salvo "dist/frontend" si renombras el proyecto de Angular (angular.json -> outputPath).
# ============================================================

# ---- Etapa 1: compilar con Node ----
FROM node:22-alpine AS build
WORKDIR /app

# Primero solo los package*.json: así Docker guarda en caché las dependencias y no las vuelve a bajar en cada cambio de código
COPY package*.json ./
RUN npm ci

COPY . .
RUN npx ng build --configuration production

# ---- Etapa 2: servir con nginx ----
FROM nginx:alpine

# Los archivos de /etc/nginx/templates/*.template se procesan al arrancar: ${BACKEND_URL} se reemplaza por la variable de entorno
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist/frontend/browser /usr/share/nginx/html

ENV BACKEND_URL=http://backend:8080
EXPOSE 80
