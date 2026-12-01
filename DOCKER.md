# Docker — cómo armar todo

## Qué hay

| Archivo | Para qué |
|---|---|
| `Dockerfile` | Imagen del **backend** (compila con Maven y ejecuta con Java) |
| `database/Dockerfile.db` | Imagen de la **base**: SQL Server con los scripts ya adentro |
| `database/init/*.sql` | Los scripts que crean la base, las tablas, los datos y las vistas (se ejecutan en orden) |
| `database/init-db.sh` | Corre los scripts una sola vez. Si la base ya existe, no toca nada |
| `frontend/` | Angular 19 + `frontend/Dockerfile` (compila y lo sirve con nginx) |
| `docker-compose.yml` | **Local, todo en uno**: base + carga + backend + frontend con un comando |
| `deploy-aws/docker-compose-db.yml` | AWS, **instancia de la base** |
| `deploy-aws/docker-compose-be.yml` | AWS, **instancia del backend** |
| `deploy-aws/docker-compose-fe.yml` | AWS, **instancia del frontend** |
| `.env` / `deploy-aws/.env.example` | Variables (contraseñas, puertos, IP privadas) |

## 1. En tu PC (todo con un comando)

```
docker compose up -d --build
docker compose ps                 # db-init en "Exited (0)" es lo correcto
docker compose logs db-init       # debe terminar con "Base ... lista."
```

- Frontend: http://localhost:4200
- Swagger: http://localhost:8080/swagger-ui.html
- SSMS: `localhost,1450` · usuario `sa` · contraseña `MSSQL_SA_PASSWORD` del `.env`
- Apagar conservando los datos: `docker compose down`
- Apagar y **borrar** los datos: `docker compose down -v`

## 2. En AWS: 3 instancias, sin VPC propia

> **Paso a paso detallado, con todas las pantallas de la consola, los comandos y los problemas frecuentes: [MANUAL-AWS.md](MANUAL-AWS.md).**
> Aquí va solo el resumen.

Se usan las **3 instancias en la VPC por defecto** de AWS (sin crear VPC, subredes ni NAT). Se hablan por su **IP privada**
y el código llega a cada una **clonando el repositorio** (no hace falta Docker Hub).

| Instancia | Security Group (entrada) | Compose que corre |
|---|---|---|
| **Base de datos** | 1433 y 22 **solo con origen = el SG del backend**. Nada desde Internet | `docker-compose-db.yml` |
| **Backend** | 8080 desde 0.0.0.0/0 y 22 desde tu IP | `docker-compose-be.yml` |
| **Frontend** | 80 desde 0.0.0.0/0 y 22 desde tu IP | `docker-compose-fe.yml` |

La base queda **aislada por su Security Group**: aunque conserva una IP pública para salir a Internet (`git clone`, instalar Docker),
ninguna regla deja entrar nada desde fuera. Se administra con **SSMS por túnel SSH a través del backend**.

**Orden de arranque: 1) la base → 2) el backend → 3) el frontend.** En cada instancia, una vez que tiene Docker instalado:

```
git clone URL_DEL_REPOSITORIO matricula-cloud
cd matricula-cloud/deploy-aws
cp .env.example .env              # completa las IP privadas y la contraseña de esa instancia
docker compose -f docker-compose-XX.yml up -d --build      # XX = db, be o fe
```

Se clona **el mismo repositorio en las 3 instancias** y cada una corre solo su compose. Si quieres bajar solo lo que necesita cada una:

```
git clone --filter=blob:none --sparse URL_DEL_REPOSITORIO matricula-cloud
cd matricula-cloud
git sparse-checkout set database deploy-aws        # base de datos  (backend: Dockerfile pom.xml mvnw .mvn src deploy-aws · frontend: frontend deploy-aws)
```

Las IP privadas se leen en la consola: EC2 → Instancias → Detalles → *Dirección IPv4 privada*.

### Conectar a la base (túnel SSH, desde tu PC)

```
ssh -i clave.pem -N -L 21433:IP_PRIVADA_BD:1433 ubuntu@IP_PUBLICA_BACKEND
```

Deja esa ventana abierta y en SSMS conecta a `127.0.0.1,21433` con `sa` y la contraseña. Para entrar por SSH a la instancia de la base:

```
ssh -i clave.pem -o "ProxyCommand=ssh -i clave.pem -W %h:%p ubuntu@IP_PUBLICA_BACKEND" ubuntu@IP_PRIVADA_BD
```

## 3. Con el caso nuevo del examen

1. Reemplaza los `.sql` de `database/init/` por los del caso (`01_...` estructura y datos, `02_...` vistas).
2. En `.env` pon `DB_NAME` con el nombre de la base. El `01` debe crearla con **ese mismo nombre**.
3. En `application.properties` solo cambia el nombre de la base del valor por defecto de `spring.datasource.url`.
4. Si cambias la versión de Java en el `pom.xml`, cambia también las dos líneas `FROM eclipse-temurin:XX` del `Dockerfile`.
5. En el frontend, cambia el modelo, el servicio y las pantallas (están comentados con "CAMBIAR AL CASO").

## Problemas frecuentes

| Lo que ves | Causa | Solución |
|---|---|---|
| `port is already allocated` | Otro programa usa ese puerto | Cambia `DB_PORT`, `BE_PORT` o `FE_PORT` en el `.env` |
| `db-init` no termina en `Exited (0)` | Un error en algún `.sql` | `docker compose logs db-init` muestra el mensaje y el script que falló |
| Cambié el `.env` y no se nota | Docker lee las variables al **crear** el contenedor | `docker compose up -d --force-recreate` |
| El backend no conecta con la base | Usa `localhost` dentro de Docker | En local debe usar el nombre del servicio (`sqlserver`); en AWS, la IP privada de la base |
| En AWS el backend no llega a la base | El Security Group de la base no acepta al del backend | En el SG de la base: 1433 con origen = el SG del backend |
| Quiero empezar de cero | Quedan datos en el volumen | `docker compose down -v` y vuelve a levantar |
