# Despliegue en AWS — 3 instancias, sin VPC propia, clonando el repositorio

Se crean **solo 3 instancias EC2** (Ubuntu 24.04) en la **VPC por defecto** que AWS ya trae: sin VPC propia, sin subredes, sin NAT. El código llega con **`git clone`** y se arma con **`docker compose`** en cada instancia (sin Docker Hub).

```text
Internet ──► VPC por defecto de AWS (ya existe, no se crea nada)
              ├─ <prefijo>-frontend  t3.micro   Nginx + Angular  :80    IP pública
              ├─ <prefijo>-backend   t3.small   Spring Boot      :8080  IP pública (Swagger)  ← además es el PUENTE del túnel a la BD
              └─ <prefijo>-db        t3.medium  SQL Server       :1433  AISLADA por Security Group: desde Internet no entra nada
```

Se habla por **IP privada** (`172.31.x.x`): frontend → backend → base de datos.

**Es el mismo diseño de siempre**, con 4 diferencias:

| Antes | Ahora |
|---|---|
| VPC propia con subred pública y privada, Internet Gateway y NAT | **VPC por defecto**: no se crea nada de red |
| La BD sin IP pública, aislada por subred privada | La BD **conserva su IP pública solo para salir a Internet** (clonar, instalar Docker); **ninguna regla de entrada la deja entrar**: el aislamiento es solo el Security Group |
| `docker pull` de imágenes de Docker Hub | `git clone` + `docker compose up --build` (la imagen se construye en la instancia) |
| IP privadas fijas `10.0.x.x` | IP privadas que **asigna AWS** (`172.31.x.x`): se leen en la consola |

Lo que **no cambia**: Ubuntu 24.04, los tipos `t3.medium` / `t3.small` / `t3.micro`, las mismas reglas de Security Group, la misma llave `.pem` y la **conexión por túnel SSH** para administrar la base con SSMS.

> **Costo:** al no haber NAT, solo cuestan las instancias mientras estén encendidas. Al terminar, bórralo todo (sección final).

## Cómo leer este manual: qué copias y qué reemplazas

- Todo recuadro se **copia tal cual**, **salvo** las líneas que terminan en **`# <-- CAMBIAR`**.
- Al reemplazar, **quita también `<` y `>`**: se escribe `ubuntu@54.12.34.56`, no `ubuntu@<54.12.34.56>`.
- El símbolo **`$`** (`$BE`, `$KEY`, `$REPO`) **no se cambia ni se quita**.
- Las llaves de `${DB}` en `21433:${DB}:1433` **son obligatorias** (sin ellas PowerShell lee `$DB:` como una unidad y rompe el comando).

| En el manual aparece | Pon | De dónde sale |
|---|---|---|
| `<prefijo>` | un nombre corto, por ejemplo `daniel` | tú |
| `C:\ruta\...pem` | la carpeta donde guardaste la llave | tu PC |
| `TU_USUARIO` (GitHub) | tu usuario de GitHub | github.com |
| `<IP_PUBLICA_BACKEND>` / `<IP_PUBLICA_FRONTEND>` | las IP públicas | consola: **EC2 → Instancias → Detalles → "Dirección IPv4 pública"** |
| `<IP_PRIVADA_BD>` / `<IP_PRIVADA_BACKEND>` | las IP privadas (`172.31.x.x`) | consola: **Detalles → "Dirección IPv4 privada"** |

---

## Paso 0 · Subir el proyecto a GitHub (una sola vez, desde tu PC)

Las instancias van a **clonar** el proyecto, así que primero tiene que estar en GitHub.

1. En github.com → **New repository** → nombre `matricula-cloud` → **Public** (más simple para el examen; ver abajo si es privado) → *Create repository*.
2. En PowerShell, dentro de la carpeta del proyecto:

```powershell
cd C:\ruta\matricula-cloud   # <-- CAMBIAR: la carpeta del proyecto
git init
git add .
git commit -m "Matricula Cloud"
git branch -M main
git remote add origin https://github.com/TU_USUARIO/matricula-cloud.git   # <-- CAMBIAR: tu usuario
git push -u origin main
```

3. Entra a la página del repositorio y comprueba que están `docker-compose.yml`, `deploy-aws/`, `database/`, `frontend/` y `src/`, y que **no** subieron `target/` ni `node_modules/` (el `.gitignore` los excluye).

- Si `git commit` dice *"Please tell me who you are"*: `git config --global user.name "Tu Nombre"` y `git config --global user.email "tu@correo.com"`, y repite el commit.
- **Repositorio privado:** crea un token en GitHub → **Settings → Developer settings → Personal access tokens → Fine-grained tokens** (permiso *Contents: Read-only* sobre ese repositorio) y clona con `https://TU_TOKEN@github.com/TU_USUARIO/matricula-cloud.git`.
- El proyecto trae la contraseña de práctica `Admin12345`. Es solo para práctica: en un caso real cámbiala (ver *Problemas frecuentes*).
- El archivo `.gitattributes` del proyecto **fuerza saltos de línea de Linux (LF)** en los scripts, los `Dockerfile` y los `.yml`. Es importante si luego clonas el proyecto en una PC con Windows (por ejemplo la del instituto): sin él, Git los cambia a CRLF y `database/init-db.sh` no arranca. **No lo borres.**

---

## Paso 1 · Crear la llave SSH

**EC2 → Pares de claves → Crear par de claves**: nombre `<prefijo>-matricula-key`, tipo RSA, formato `.pem`. Se descarga a tu PC; protégela una vez (PowerShell):

```powershell
# <-- CAMBIAR en la línea de abajo: la ruta del .pem y el prefijo
icacls C:\ruta\<prefijo>-matricula-key.pem /inheritance:r /grant:r "$($env:USERNAME):R"
```

Guarda ese `.pem`: AWS lo deja descargar **una sola vez**. Si trabajarás desde otra PC (la del instituto), llévalo en una USB.
Puedes **reutilizar el mismo par** si luego recreas las instancias: elígelo otra vez al lanzarlas. Si SSH avisa de que la huella cambió, ejecuta `ssh-keygen -R <IP>`.

---

## Paso 2 · Crear los 3 Security Groups

**EC2 → Grupos de seguridad → Crear grupo de seguridad** (3 veces). En **VPC** deja la que viene marcada: es la **predeterminada** (*default*). **Crea primero el del backend**, porque el de la BD lo usa.

| Grupo | Reglas de entrada (Tipo · Puerto · Origen) |
|---|---|
| `sg-<prefijo>-backend` | SSH · 22 · **Mi IP** — TCP personalizado · **8080** · `0.0.0.0/0` |
| `sg-<prefijo>-frontend` | SSH · 22 · **Mi IP** — HTTP · **80** · `0.0.0.0/0` |
| `sg-<prefijo>-db` | TCP personalizado · **1433** · Personalizada → **`sg-<prefijo>-backend`** — SSH · 22 · Personalizada → **`sg-<prefijo>-backend`** |

En `sg-<prefijo>-db` el origen se elige **escribiendo el grupo del backend** (`Personalizada` → escribe `sg-` y elige `sg-<prefijo>-backend`; no una IP). **Ninguna regla de la BD lleva `0.0.0.0/0`**: así la base queda aislada. Salida (*Outbound*): déjala como viene.

- **Error "No puede especificar un ID de grupo al que se hace referencia para una regla de CIDR IPv4 existente":** esa regla se guardó con una IP. Pulsa **Eliminar** en esa fila, luego **Agregar regla** y créala con el grupo como origen.
- **Si creas el grupo al lanzar la instancia**, la consola añade sola una regla SSH con `0.0.0.0/0`: **elimínala** antes de lanzar. En la BD nunca debe quedar `0.0.0.0/0`.

---

## Paso 3 · Lanzar las 3 instancias Ubuntu

**EC2 → Lanzar instancias** (3 veces):

| Campo | `<prefijo>-db` | `<prefijo>-backend` | `<prefijo>-frontend` |
|---|---|---|---|
| Nombre | `<prefijo>-db` | `<prefijo>-backend` | `<prefijo>-frontend` |
| AMI | **Ubuntu Server 24.04 LTS** (64 bits, x86) | igual | igual |
| Tipo de instancia | `t3.medium` | `t3.small` | `t3.micro` |
| Par de claves | `<prefijo>-matricula-key` | igual | igual |
| **Configuración de red** → VPC | la **predeterminada** | igual | igual |
| Subred | **Sin preferencia** | igual | igual |
| Asignar IP pública automáticamente | **Habilitar** | **Habilitar** | **Habilitar** |
| Grupo de seguridad | existente → `sg-<prefijo>-db` | existente → `sg-<prefijo>-backend` | existente → `sg-<prefijo>-frontend` |
| Almacenamiento | 20 GiB gp3 | 16 GiB gp3 | 16 GiB gp3 |

- **La base de datos también lleva IP pública** (*Habilitar*): sin ella no podría salir a Internet para clonar el repositorio ni instalar Docker, y aquí no hay NAT. Sigue **aislada**, porque su Security Group no tiene ninguna regla de entrada desde Internet.
- Almacenamiento de 16 GiB (antes 12) porque **aquí las imágenes se compilan dentro de la instancia**.
- En las tres, **Subred = Sin preferencia**: AWS las pone en la misma VPC y se ven por IP privada.

Cuando estén en **Ejecutándose**, anota en tu bloc (en **Detalles de la instancia**):

| Instancia | IP pública | IP privada |
|---|---|---|
| `<prefijo>-db` | `<IP_PUBLICA_BD>` (solo para comprobar que está cerrada) | `<IP_PRIVADA_BD>` |
| `<prefijo>-backend` | `<IP_PUBLICA_BACKEND>` | `<IP_PRIVADA_BACKEND>` |
| `<prefijo>-frontend` | `<IP_PUBLICA_FRONTEND>` | — |

Las IP privadas empiezan por `172.31.` y **no cambian** al detener e iniciar la instancia. Las públicas **sí cambian** (ver *Problemas frecuentes*).

---

## Paso 4 · Entrar a cada instancia por SSH (PowerShell de tu PC)

**4.1 · Guardar tus datos en variables** (vuelve a pegar este bloque en cada ventana nueva de PowerShell):

```powershell
# <-- CAMBIAR las 4 líneas: ruta del .pem, IP pública del backend, IP pública del frontend, IP PRIVADA de la BD
$KEY = "C:\ruta\<prefijo>-matricula-key.pem"
$BE = "<IP_PUBLICA_BACKEND>"
$FE = "<IP_PUBLICA_FRONTEND>"
$DB = "<IP_PRIVADA_BD>"
```

**4.2 · Entrar al backend:**

```powershell
ssh -i $KEY ubuntu@$BE
```

**4.3 · Entrar al frontend:**

```powershell
ssh -i $KEY ubuntu@$FE
```

**4.4 · Entrar a la base de datos.** No se entra directo: se **salta por el backend** (su Security Group solo acepta el SSH desde ahí):

```powershell
ssh -i $KEY -o "ProxyCommand=ssh -i $KEY -W %h:%p ubuntu@$BE" ubuntu@$DB
```

El usuario de Ubuntu es `ubuntu`. La primera vez responde `yes`. Sabes en qué instancia estás por el prompt: `ip-172-31-...` con la IP privada de esa instancia.

---

## Paso 5 · Preparar las 3 instancias: Docker, Git y swap (el mismo bloque en cada una)

Un comando por recuadro; pégalos **en orden** y espera a que termine cada uno.

```bash
sudo apt update
```

```bash
sudo apt upgrade -y
```

> Si aparece una pantalla de texto con **"Which services should be restarted?"**, pulsa **Enter**.

```bash
sudo apt install -y docker.io docker-compose-v2 docker-buildx git
```

```bash
sudo systemctl enable --now docker
```

```bash
sudo usermod -aG docker ubuntu
```

**Swap de 2 GB** (memoria de apoyo). **Obligatorio en el frontend** y recomendado en las otras dos: compilar Angular en un `t3.micro` (1 GiB de RAM) apenas cabe. Lo probé limitando la memoria de un contenedor a 800 MB: compiló, pero **al límite** y unas 20 veces más lento (170 s en vez de 7 s). El backend, en cambio, compila con ~820 MB de pico y un `t3.small` lo aguanta bien.

```bash
sudo fallocate -l 2G /swapfile
sudo chmod 600 /swapfile
sudo mkswap /swapfile
sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
```

```bash
exit
```

Vuelve a entrar por SSH (para que se aplique el grupo `docker`) y comprueba:

```bash
docker --version
docker compose version
free -h
```

Debe verse Docker, **Docker Compose v2** (`2.x`) y una fila `Swap:` de `2.0Gi`.

---

## Paso 6 · Base de datos (dentro de `<prefijo>-db`)

**6.1 · Clonar el proyecto:**

```bash
REPO=https://github.com/TU_USUARIO/matricula-cloud.git   # <-- CAMBIAR: tu usuario (o la URL con token si es privado)
git clone $REPO matricula-cloud
cd matricula-cloud/deploy-aws
```

**6.2 · Crear el archivo de variables** (la contraseña es la de práctica; si la cambias, usa **la misma** en el backend):

```bash
cat > .env <<'EOF'
MSSQL_SA_PASSWORD=Admin12345
DB_NAME=MatriculaCloud
EOF
```

**6.3 · Construir y arrancar** (la primera vez descarga SQL Server, ~1,5 GB: tarda unos minutos):

```bash
docker compose -f docker-compose-db.yml up -d --build
```

**6.4 · Comprobar que se creó la base** (el `db-init` espera a que SQL Server esté listo; si no ves el final, repite a los 30 segundos):

```bash
docker compose -f docker-compose-db.yml logs db-init
```

Debe terminar con **`Base MatriculaCloud lista.`**

```bash
docker ps -a
```

`matricula-sqlserver` en `Up ... (healthy)` y `matricula-sqlserver-init` en `Exited (0)` (es una tarea de una sola vez: es lo correcto).

---

## Paso 7 · Backend (dentro de `<prefijo>-backend`)

**7.1 · Clonar el proyecto** (igual que en la BD):

```bash
REPO=https://github.com/TU_USUARIO/matricula-cloud.git   # <-- CAMBIAR: tu usuario
git clone $REPO matricula-cloud
cd matricula-cloud/deploy-aws
```

**7.2 · Crear el archivo de variables.** Lo único que cambias es la primera línea: la **IP privada de la BD** (`172.31.x.x`, sin `<` `>`):

```bash
DB_PRIV=<IP_PRIVADA_BD>   # <-- CAMBIAR: la IP PRIVADA de la instancia de la base de datos
cat > .env <<EOF
MSSQL_SA_PASSWORD=Admin12345
DB_NAME=MatriculaCloud
DB_IP_PRIVADA=$DB_PRIV
BE_PORT=8080
CORS_ORIGINS=http://localhost:4200
EOF
```

Comprueba que quedó bien (sin nada vacío ni la palabra `CAMBIA`):

```bash
cat .env
```

**7.3 · Construir y arrancar** (la primera vez compila con Maven: de 3 a 8 minutos):

```bash
docker compose -f docker-compose-be.yml up -d --build
```

**7.4 · Comprobar** (el backend tarda ~30 s en arrancar):

```bash
docker logs --tail 20 matricula-backend
```

Hasta que aparezca **`Started MatriculaCloudApplication`**. Prueba que ya lee la base:

```bash
curl -s localhost:8080/api/carreras
```

Debe devolver las 3 carreras en JSON.

---

## Paso 8 · Frontend (dentro de `<prefijo>-frontend`)

**8.1 · Clonar el proyecto:**

```bash
REPO=https://github.com/TU_USUARIO/matricula-cloud.git   # <-- CAMBIAR: tu usuario
git clone $REPO matricula-cloud
cd matricula-cloud/deploy-aws
```

**8.2 · Crear el archivo de variables.** Cambia la primera línea: la **IP privada del backend**:

```bash
BE_PRIV=<IP_PRIVADA_BACKEND>   # <-- CAMBIAR: la IP PRIVADA de la instancia del backend
cat > .env <<EOF
BE_IP_PRIVADA=$BE_PRIV
BE_PORT=8080
FE_PORT=80
EOF
```

**8.3 · Construir y arrancar** (la primera vez compila Angular: de 3 a 10 minutos en un `t3.micro`; sin el swap del paso 5 puede morir con `Killed`):

```bash
docker compose -f docker-compose-fe.yml up -d --build
```

**8.4 · Comprobar:**

```bash
docker ps
```

`matricula-frontend` en `Up`. Nginx reenvía las llamadas `/api` al backend **por su IP privada**; el navegador solo habla con esta instancia.

---

## Paso 9 · Pruebas (desde tu PC)

| # | Prueba | Debe pasar |
|---|---|---|
| 1 | Abrir `http://<IP_PUBLICA_FRONTEND>` | Carga la aplicación y lista los estudiantes (prueba frontend → backend → BD por IP privada) |
| 2 | Registrar, editar, eliminar y restaurar un estudiante | Cada acción muestra su mensaje y la tabla se actualiza |
| 3 | *Importar* el archivo `docs/estudiantes-ejemplo.csv` (o `.xlsx`) del proyecto | "Importados: 10" |
| 4 | *Exportar Excel* y *Exportar PDF* | Se descargan los dos archivos |
| 5 | Pantalla *Matrículas* | Lista las matrículas y los 5 desplegables se llenan |
| 6 | Swagger: `http://<IP_PUBLICA_BACKEND>:8080/swagger-ui.html` | Carga y permite probar los endpoints |
| 7 | **BD cerrada:** en PowerShell, `Test-NetConnection <IP_PUBLICA_BD> -Port 1433` | `TcpTestSucceeded : False` (tarda ~20 s en agotarse el tiempo) |
| 8 | **Regla de la BD:** `sg-<prefijo>-db` → Reglas de entrada | Solo `1433` y `22` con origen `sg-<prefijo>-backend`, ninguna `0.0.0.0/0` |
| 9 | `docker ps` en las 3 instancias | `matricula-sqlserver`, `matricula-backend` y `matricula-frontend` en `Up` |

---

## Ver la base privada en SQL Server Management Studio (SSMS)

La BD no acepta nada desde Internet: SSMS se conecta por un **túnel SSH a través del backend**.

**1. PowerShell de tu PC (déjala abierta mientras uses SSMS):**

```powershell
ssh -i $KEY -N -L 21433:${DB}:1433 ubuntu@$BE
```

(Usa las variables del paso 4.1; si abriste otra ventana de PowerShell, pega ese bloque otra vez. **Las llaves de `${DB}` son obligatorias.**)

`$DB` es la **IP privada** de la base dentro de AWS. El comando abre el puerto `21433` **en tu PC** y lo lleva por SSH, a través del backend, hasta la base. En AWS no hay que abrir nada más: solo se usan el 22 y el 1433 que ya permite `sg-<prefijo>-db` al grupo del backend.

Si el puerto `21433` estuviera ocupado, usa otro (por ejemplo `21434`) **en el comando y en SSMS**. Para ver quién usa un puerto:

```powershell
Get-Process -Id (Get-NetTCPConnection -LocalPort 21433 -State Listen).OwningProcess
```

Con el túnel abierto debe decir `ssh`.

**2. SSMS → Conectar → Motor de base de datos:**

| Campo | Valor |
|---|---|
| Nombre del servidor | `127.0.0.1,21433` (es **tu propia PC**) |
| Autenticación | Autenticación de SQL Server |
| Inicio de sesión / Contraseña | `sa` / `Admin12345` |
| Opciones → Propiedades de conexión | marcar **Confiar en el certificado del servidor** |

Dentro verás la base `MatriculaCloud` con sus 8 tablas y las 3 vistas.

---

## Si lo haces desde la PC del instituto

La consola de AWS, la web y Swagger funcionan desde cualquier navegador. Para el SSH y el túnel, esa PC necesita el **archivo `.pem`**, **SSH** (`ssh -V` en PowerShell; Windows 10 y 11 ya lo traen) y **SSMS** (si no lo tiene, mira la base desde el servidor con el comando de abajo).

**Importante:** las reglas SSH de `sg-<prefijo>-backend` y `sg-<prefijo>-frontend` usan **Mi IP**, la de la PC donde las creaste. Desde otra PC el SSH queda bloqueado. Antes de conectarte: **EC2 → Grupos de seguridad → `sg-<prefijo>-backend` → Editar reglas de entrada → regla SSH → Origen: Mi IP → Guardar**, y lo mismo en `sg-<prefijo>-frontend`. **No toques** `sg-<prefijo>-db`.

Si la red del instituto bloquea el puerto 22, entra al backend y al frontend con **EC2 → Instancias → Conectar → EC2 Instance Connect** (desde el navegador). La BD no tiene esa opción; usa esto desde el backend (o desde un SSH que sí funcione):

```bash
docker exec -it matricula-sqlserver /opt/mssql-tools18/bin/sqlcmd -S localhost \
  -U sa -P Admin12345 -C -d MatriculaCloud \
  -Q "SELECT TOP 5 * FROM estudiantes"
```

---

## Cambiar el código o el caso (sin recrear las instancias)

En tu PC: `git add .`, `git commit -m "cambio"`, `git push`. Luego, en **cada instancia** que cambió:

```bash
cd ~/matricula-cloud && git pull
cd deploy-aws
docker compose -f docker-compose-XX.yml up -d --build      # XX = db, be o fe
```

- **Cambiaste el backend** → solo en la instancia del backend (`be`). **Cambiaste Angular** → solo en la del frontend (`fe`).
- **Cambiaste los scripts SQL** (`database/init/`): el `db-init` **no vuelve a ejecutarse** si la base ya existe (así reiniciar nunca borra datos). Para cargarlos de nuevo hay que **borrar los datos** y volver a crear:

```bash
docker compose -f docker-compose-db.yml down -v
docker compose -f docker-compose-db.yml up -d --build
```

- **Cambiaste la contraseña `sa`:** SQL Server solo la toma la **primera vez** que crea sus datos. Para cambiarla después hay que hacer el `down -v` de arriba, y poner la **misma** contraseña en el `.env` de la BD y en el del backend.

---

## Problemas frecuentes

### Al conectarte por SSH

| Lo que ves | Causa | Solución |
|---|---|---|
| `Connection timed out` al hacer `ssh` a la IP privada de la BD | La IP privada no se alcanza desde tu PC | Usa el comando 4.4 (salta por el backend) |
| `Permission denied (publickey)` con `-J` | `-J` no usa tu `.pem` para el primer salto | Usa el 4.4 con `ProxyCommand` |
| `Permission denied (publickey)` al entrar directo | La instancia se lanzó con otro par de claves | Revisa **Detalles → Nombre del par de claves**; si es otro, relanza la instancia |
| `Connection timed out` al entrar al backend o al frontend | Tu IP cambió (otra PC o red) | Actualiza la regla SSH **Mi IP** de ese grupo |
| `REMOTE HOST IDENTIFICATION HAS CHANGED!` | Recreaste la instancia: tiene otra huella | `ssh-keygen -R <IP>` con la IP del aviso y entra otra vez con `yes` |
| La IP **pública** cambió | Detuviste e iniciaste la instancia | Léela de nuevo en la consola y actualiza `$BE` / `$FE`. Para que no cambie, asóciale una **IP elástica** (EC2 → Direcciones IP elásticas → Asignar → Asociar). Las IP **privadas** no cambian |

### Al preparar las instancias y construir

| Lo que ves | Causa | Solución |
|---|---|---|
| `docker: command not found` o `docker compose: command not found` | Falta instalar los paquetes | Repite `sudo apt install -y docker.io docker-compose-v2 docker-buildx git` |
| `permission denied ... /var/run/docker.sock` | El grupo `docker` no se aplicó | Sal con `exit` y vuelve a entrar por SSH |
| `Repository not found` o `Authentication failed` al clonar | El repositorio es privado o la URL está mal | Repositorio público, o clona con el token (paso 0); revisa el usuario en la URL |
| El build del frontend termina en `Killed` o se queda colgado | Falta memoria (`t3.micro` de 1 GiB) | Comprueba el swap con `free -h` (paso 5); repite el `up -d --build` |
| `no space left on device` | El disco se llenó con imágenes viejas | `docker system prune -af` y repite el build |
| `db-init` falla con `$'\r': command not found` o `bad interpreter` | Un script quedó con saltos de línea de Windows (CRLF), por clonar en Windows sin el `.gitattributes` del proyecto | Confirma que existe `.gitattributes`, borra el clon y vuelve a clonar (en Windows: `git config --global core.autocrlf false` antes) |
| `required variable ... is missing a value` | Falta una variable en `.env` | Revisa que estés **dentro de `deploy-aws/`** y que el `.env` exista (`cat .env`) |
| Cambiaste el `.env` y no se nota | Docker lee las variables al **crear** el contenedor | `docker compose -f docker-compose-XX.yml up -d --force-recreate` |

### En la ejecución

| Lo que ves | Causa | Solución |
|---|---|---|
| El backend no arranca: `Login failed for user 'sa'` | La contraseña del backend no coincide con la de la BD | Pon la **misma** en el `.env` de las dos instancias; si ya creaste la BD con otra, mira *Cambiar el código o el caso* |
| El backend: `The TCP/IP connection to the host ... failed` | `DB_IP_PRIVADA` incorrecta, la BD no está lista o falta la regla del grupo | Revisa la IP privada de la BD (consola), que `matricula-sqlserver` esté `healthy`, y que `sg-<prefijo>-db` acepte el 1433 desde `sg-<prefijo>-backend` |
| La web carga pero **sin datos** o con `502 Bad Gateway` | nginx no alcanza el backend | Revisa `BE_IP_PRIVADA` en el `.env` del frontend y que el backend esté `Up` (`docker logs --tail 20 matricula-backend`) |
| Swagger no carga | El 8080 no está abierto o el backend no corre | `sg-<prefijo>-backend` debe tener TCP 8080 con origen `0.0.0.0/0`; revisa `docker ps` |
| Registrar o eliminar da un error rojo | La base rechazó el dato (UNIQUE, FK o CHECK) | Es lo esperado con datos repetidos; `docker logs matricula-backend` muestra el motivo |
| `port is already allocated` | Otro programa usa el puerto | Cambia `BE_PORT` o `FE_PORT` en el `.env` y recrea el contenedor |

### En SSMS y el túnel

| Lo que ves | Causa | Solución |
|---|---|---|
| `error: 1225` / "El equipo remoto rechazó la conexión" | El túnel no está activo | `Get-NetTCPConnection -LocalPort 21433 -State Listen`; si no sale nada, lanza el túnel en su ventana y no la cierres |
| `Login failed for user 'sa'` (18456) | Estás entrando a otro SQL Server: el puerto del túnel lo usa otro programa | El proceso que escucha el 21433 debe llamarse `ssh`; si no, usa otro puerto |
| El comando del túnel falla o conecta a `21433:` | Escribiste `$DB:1433` sin llaves | Debe ser `${DB}` (con llaves) |

---

## Eliminar todo al terminar

Consola, en este orden (no hay NAT ni VPC que borrar):

1. **EC2 → Instancias**: selecciona las 3 → *Estado de la instancia → Terminar*. Espera a que digan *Terminada*.
2. **EC2 → Direcciones IP elásticas**: si creaste alguna, **Liberar** (siguen cobrando si quedan sueltas).
3. **EC2 → Grupos de seguridad**: borra primero `sg-<prefijo>-db`, luego `backend` y `frontend`.
4. **EC2 → Pares de claves**: borra `<prefijo>-matricula-key` (opcional: puedes reutilizarla).

---

## Resumen de una página (cuando ya conoces el manual)

**En tu PC (una vez):** subir el proyecto a GitHub (paso 0) · crear la llave (1) · crear los 3 grupos de seguridad (2) · lanzar las 3 instancias (3) · anotar las IP (3).

**En cada instancia, por SSH (paso 4):** instalar Docker, Compose, Git y swap (5), `exit` y volver a entrar. Luego, **en este orden**:

| 1.º Base de datos | 2.º Backend | 3.º Frontend |
|---|---|---|
| `git clone $REPO matricula-cloud` | `git clone $REPO matricula-cloud` | `git clone $REPO matricula-cloud` |
| `cd matricula-cloud/deploy-aws` | `cd matricula-cloud/deploy-aws` | `cd matricula-cloud/deploy-aws` |
| `.env`: `MSSQL_SA_PASSWORD`, `DB_NAME` | `.env`: + `DB_IP_PRIVADA` | `.env`: `BE_IP_PRIVADA` |
| `docker compose -f docker-compose-db.yml up -d --build` | `docker compose -f docker-compose-be.yml up -d --build` | `docker compose -f docker-compose-fe.yml up -d --build` |
| `logs db-init` → "Base ... lista." | `logs matricula-backend` → "Started ..." | abrir `http://IP_PUBLICA_FRONTEND` |

**SSMS:** `ssh -i $KEY -N -L 21433:${DB}:1433 ubuntu@$BE` y conectar a `127.0.0.1,21433`.
