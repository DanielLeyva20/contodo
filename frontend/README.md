# Frontend — Matrícula Cloud 360 (Angular 19)

Aplicación Angular que consume el backend Spring Boot de este proyecto: **listar, registrar, editar, eliminar (lógico), restaurar, importar (CSV / Excel) y exportar (Excel / PDF)**, con validación de campos.
Está hecha como **plantilla para la hackatón**: todo el código lleva comentarios en español y las marcas **`CAMBIAR AL CASO`** indican qué tocar cuando el caso sea otro.

> Documentos hermanos: [`../README.md`](../README.md) (visión general) · [`../DOCKER.md`](../DOCKER.md) (Docker y compose) · [`../MANUAL-AWS.md`](../MANUAL-AWS.md) (despliegue en AWS).

---

## 1. Qué cubre de la rúbrica (parte Angular)

| Criterio | Dónde está |
|---|---|
| Conexión con el backend mediante **Services** | `src/app/services/*.service.ts` |
| **Listar** los registros | `estudiantes.component.ts` → `cargar()` |
| **Registrar** | `guardar()` con `servicio.crear()` |
| **Actualizar** | `editar()` + `guardar()` con `servicio.actualizar()` |
| **Eliminación lógica** | `eliminar()` → el backend marca `deleted_at` |
| **Restauración lógica** | pestaña *Eliminados* + `restaurar()` |
| **Validación** de campos obligatorios y tipos de datos | `form = fb.nonNullable.group({...})` con `Validators` + mensajes en el `.html` |
| **Reportes** PDF o Excel | `exportar('excel' \| 'pdf')` + `utils/descarga.ts` |
| Importar CSV / Excel | `importar()` → muestra cuántos entraron y qué filas fallaron |

---

## 2. Cómo ejecutarlo

Necesitas **Node 22** y el **Angular CLI 19** (`npm install -g @angular/cli@19`).

### A) Modo desarrollo (el más rápido para probar cambios)

El backend debe estar corriendo en `http://localhost:8080`.

```bash
cd frontend
npm install          # solo la primera vez (o si cambia package.json)
npm start            # = ng serve --proxy-config proxy.conf.json
```

Abre **http://localhost:4200**. Cada cambio que guardes se recarga solo.
Las llamadas a `/api/...` las reenvía `proxy.conf.json` al backend del 8080 (así el navegador no ve otro origen).

### B) Todo en Docker (base + backend + frontend con un comando)

Desde la **carpeta raíz del proyecto** (donde está `docker-compose.yml`):

```bash
docker compose up -d --build
```

Frontend en **http://localhost:4200**, Swagger en http://localhost:8080/swagger-ui.html.

### C) Solo la imagen del frontend

```bash
cd frontend
docker build -t matricula-cloud-frontend:1.0 .
docker run -d -p 4200:80 -e BACKEND_URL=http://host.docker.internal:8080 matricula-cloud-frontend:1.0
```

### Compilar para comprobar que no hay errores

```bash
npx ng build --configuration production
```

---

## 3. Estructura de carpetas

```text
frontend/
├── proxy.conf.json              <- DESARROLLO: reenvía /api al backend (localhost:8080)
├── Dockerfile                   <- compila Angular y lo sirve con nginx
├── nginx.conf.template          <- nginx: sirve la app y reenvía /api al backend (BACKEND_URL)
├── package.json                 <- dependencias y scripts (npm start / npm run build)
├── angular.json                 <- configuración del proyecto Angular (rara vez se toca)
└── src/
    ├── index.html               <- página única; aquí se cambia el título
    ├── styles.css               <- estilos globales (colores en variables, arriba del archivo)
    └── app/
        ├── app.config.ts        <- providers globales: router + HttpClient
        ├── app.routes.ts        <- URL -> pantalla
        ├── app.component.*      <- barra superior con el menú + <router-outlet>
        ├── models/              <- interfaces TypeScript: la forma de los datos del backend
        │   ├── estudiante.ts
        │   ├── matricula.ts
        │   └── catalogos.ts     <- carrera, sede, periodo, promotor (para los desplegables)
        ├── services/            <- UNA clase por tabla; llaman al backend con HttpClient
        │   ├── estudiante.service.ts
        │   ├── matricula.service.ts
        │   └── catalogo.service.ts
        ├── utils/
        │   └── descarga.ts      <- guarda en disco el archivo que devuelve el backend
        └── pages/               <- una carpeta por pantalla
            ├── estudiantes/     <- PANTALLA PLANTILLA: CRUD + restaurar + importar + exportar
            └── matriculas/      <- pantalla con llaves foráneas (desplegables)
```

**Idea clave:** el flujo es siempre el mismo.

```text
Pantalla (component)  ──llama──►  Service  ──HTTP──►  /api/... (nginx o proxy)  ──►  Backend
   el formulario                  HttpClient           ruta relativa                 Spring Boot
```

---

## 4. Cómo se creó el proyecto (comandos)

```bash
# 1) Crear el proyecto (Angular 19, con rutas, CSS, sin SSR, sin archivos de prueba)
ng new frontend --routing --style=css --ssr=false --skip-git --skip-tests --defaults
cd frontend

# 2) Generar los esqueletos con el CLI (opcional: aquí se escribieron a mano con comentarios)
ng generate interface models/estudiante
ng generate service services/estudiante
ng generate component pages/estudiantes

# 3) Proxy de desarrollo: crear proxy.conf.json y cambiar en package.json:
#      "start": "ng serve --proxy-config proxy.conf.json"
```

Con Angular 19 todo es **standalone** (no existen `NgModule`): cada componente declara sus `imports`.

---

## 5. El código, archivo por archivo

Cada bloque es el **contenido real** del archivo. Los largos están plegados: pulsa para abrir.

### 5.1 Conexión con el backend en desarrollo

`proxy.conf.json`

```json
{
  "/api": {
    "target": "http://localhost:8080",
    "secure": false
  }
}
```

En `package.json`: `"start": "ng serve --proxy-config proxy.conf.json"`.

### 5.2 `src/app/app.config.ts` — activa el router y `HttpClient`

`src/app/app.config.ts`

```ts
import { ApplicationConfig, provideZoneChangeDetection } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter } from '@angular/router';

import { routes } from './app.routes';

/**
 * CONFIGURACIÓN GLOBAL de la aplicación.
 *  - provideRouter: activa la navegación entre pantallas (rutas en app.routes.ts).
 *  - provideHttpClient: activa HttpClient, que usan los services para llamar al backend.
 *    Sin esta línea los services fallan con "No provider for HttpClient".
 */
export const appConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter(routes),
    provideHttpClient(),
  ],
};
```

> **Si olvidas `provideHttpClient()`** los services fallan con `No provider for HttpClient`.

### 5.3 `src/app/app.routes.ts` — qué pantalla va con cada URL

`src/app/app.routes.ts`

```ts
import { Routes } from '@angular/router';

import { EstudiantesComponent } from './pages/estudiantes/estudiantes.component';
import { MatriculasComponent } from './pages/matriculas/matriculas.component';

/**
 * RUTAS = qué pantalla se muestra según la URL.
 * CAMBIAR AL CASO: una ruta por cada pantalla (path = lo que se escribe en la URL, component = la pantalla).
 */
export const routes: Routes = [
  { path: '', redirectTo: 'estudiantes', pathMatch: 'full' },   // al entrar a "/" se va a estudiantes
  { path: 'estudiantes', component: EstudiantesComponent },
  { path: 'matriculas', component: MatriculasComponent },
  { path: '**', redirectTo: 'estudiantes' },                    // cualquier otra URL
];
```

### 5.4 `src/app/app.component.*` — barra superior y menú

`src/app/app.component.ts`

```ts
import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

/**
 * COMPONENTE RAÍZ: la barra superior con el menú y el espacio donde se muestra la pantalla elegida
 * (<router-outlet>). CAMBIAR AL CASO: el título y los enlaces del menú en app.component.html.
 */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.component.html',
})
export class AppComponent {}
```

`src/app/app.component.html`

```html
<!-- Barra superior: título y menú. routerLink cambia de pantalla; routerLinkActive marca la activa. -->
<header class="barra">
  <h1>Matrícula Cloud</h1>
  <nav>
    <a routerLink="/estudiantes" routerLinkActive="activo">Estudiantes</a>
    <a routerLink="/matriculas" routerLinkActive="activo">Matrículas</a>
  </nav>
</header>

<!-- Aquí se muestra la pantalla de la ruta actual -->
<main class="contenido">
  <router-outlet />
</main>
```

### 5.5 Modelos — la forma de los datos

`src/app/models/estudiante.ts`

```ts
/**
 * MODELO = la forma de los datos que devuelve el backend (el JSON de la entidad Estudiante).
 *
 * CAMBIAR AL CASO: un atributo por cada columna de la tabla, con el MISMO nombre que el campo Java
 * (deletedAt, no deleted_at). Tipos: texto -> string · números -> number · fechas -> string (llegan como texto ISO).
 */
export interface Estudiante {
  id?: number;                  // el "?" lo hace opcional: al crear todavía no tiene id
  dni: string;
  correo: string;
  nombres: string;
  apellidos: string;
  deletedAt?: string | null;    // null = activo; con fecha = eliminado lógicamente
}

/** Lo que responde el backend al importar un archivo: cuántos entraron y qué filas fallaron. */
export interface ResultadoImportacion {
  importados: number;
  errores: string[];
}
```

<details>
<summary><code>src/app/models/catalogos.ts</code> — ver código</summary>

```ts
/**
 * MODELOS de las tablas maestras que se usan como opciones en los desplegables de Matrícula.
 * Solo llevan los campos que la pantalla necesita mostrar. Mismo criterio que en estudiante.ts.
 */
export interface Carrera {
  id: number;
  profesion: string;
}

export interface Sede {
  id: number;
  nombre: string;
  ciudad: string;
}

export interface Periodo {
  id: number;
  anio: number;
  ciclo: number;
}

export interface Promotor {
  id: number;
  nombre: string;
  apellidos: string;
  dni: string;
}
```

</details>

<details>
<summary><code>src/app/models/matricula.ts</code> — ver código</summary>

```ts
import { Carrera, Periodo, Promotor, Sede } from './catalogos';
import { Estudiante } from './estudiante';

/**
 * MODELO de la tabla transaccional. Lo que DEVUELVE el backend trae cada relación completa
 * (el estudiante, la carrera, etc.), porque la entidad Java tiene @ManyToOne.
 */
export interface Matricula {
  id?: number;
  estudiante: Estudiante;
  carrera: Carrera;
  periodo: Periodo;
  promotor: Promotor;
  sede: Sede;
  fecha?: string;
  deletedAt?: string | null;
}

/**
 * Lo que se ENVÍA al crear: cada relación solo necesita el id ({ id: 3 }).
 * CAMBIAR AL CASO: una relación por cada llave foránea de la tabla.
 */
export interface MatriculaNueva {
  estudiante: { id: number };
  carrera: { id: number };
  periodo: { id: number };
  promotor: { id: number };
  sede: { id: number };
}
```

</details>

### 5.6 Services — hablan con el backend

`src/app/services/estudiante.service.ts`

```ts
import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Estudiante, ResultadoImportacion } from '../models/estudiante';

/**
 * SERVICE = la clase que habla con el backend. Los componentes NO usan HttpClient directamente:
 * llaman a estos métodos. Cada método corresponde a un endpoint del controller de Spring Boot.
 *
 * La URL es RELATIVA ('/api/estudiantes'): en desarrollo la reenvía el proxy (proxy.conf.json) y en Docker/AWS
 * la reenvía nginx, así el frontend no necesita saber la IP del backend ni hay problemas de CORS.
 *
 * CAMBIAR AL CASO: la ruta base y el tipo (Estudiante -> tu modelo). Los métodos de siempre:
 * listar, crear, actualizar, eliminar y restaurar.
 */
@Injectable({ providedIn: 'root' })
export class EstudianteService {
  private http = inject(HttpClient);
  private url = '/api/estudiantes';

  // GET /api/estudiantes -> solo los activos
  listar(): Observable<Estudiante[]> {
    return this.http.get<Estudiante[]>(this.url);
  }

  // GET /api/estudiantes/eliminados -> los eliminados lógicamente (para poder restaurarlos)
  listarEliminados(): Observable<Estudiante[]> {
    return this.http.get<Estudiante[]>(`${this.url}/eliminados`);
  }

  // POST /api/estudiantes (el objeto viaja como JSON en el cuerpo)
  crear(estudiante: Estudiante): Observable<Estudiante> {
    return this.http.post<Estudiante>(this.url, estudiante);
  }

  // PUT /api/estudiantes/{id}
  actualizar(id: number, estudiante: Estudiante): Observable<Estudiante> {
    return this.http.put<Estudiante>(`${this.url}/${id}`, estudiante);
  }

  // DELETE /api/estudiantes/{id} -> eliminación LÓGICA (el backend solo marca deleted_at)
  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }

  // PUT /api/estudiantes/{id}/restaurar -> deleted_at vuelve a null
  restaurar(id: number): Observable<Estudiante> {
    return this.http.put<Estudiante>(`${this.url}/${id}/restaurar`, {});
  }

  // POST multipart: el archivo viaja en un FormData con el nombre de campo "archivo" (el mismo del backend).
  // Según la extensión se elige el endpoint del CSV o el del Excel.
  importar(archivo: File): Observable<ResultadoImportacion> {
    const formulario = new FormData();
    formulario.append('archivo', archivo);
    const ruta = archivo.name.toLowerCase().endsWith('.csv') ? '/importar/csv' : '/importar';
    return this.http.post<ResultadoImportacion>(`${this.url}${ruta}`, formulario);
  }

  // GET que devuelve un archivo: responseType 'blob' le dice a Angular que no es JSON sino binario
  exportar(tipo: 'excel' | 'pdf'): Observable<Blob> {
    return this.http.get(`${this.url}/exportar/${tipo}`, { responseType: 'blob' });
  }
}
```

<details>
<summary><code>src/app/services/matricula.service.ts</code> — ver código</summary>

```ts
import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Matricula, MatriculaNueva } from '../models/matricula';

/**
 * SERVICE de Matrícula (explicación completa de este patrón en estudiante.service.ts).
 * Eliminación lógica: eliminar() y restaurar() solo marcan o limpian deleted_at en el backend.
 * Nota: la ruta de los eliminados es "/eliminadas" (femenino), como en MatriculaController.
 */
@Injectable({ providedIn: 'root' })
export class MatriculaService {
  private http = inject(HttpClient);
  private url = '/api/matriculas';

  listar(): Observable<Matricula[]> {
    return this.http.get<Matricula[]>(this.url);
  }

  listarEliminadas(): Observable<Matricula[]> {
    return this.http.get<Matricula[]>(`${this.url}/eliminadas`);
  }

  crear(matricula: MatriculaNueva): Observable<Matricula> {
    return this.http.post<Matricula>(this.url, matricula);
  }

  eliminar(id: number): Observable<Matricula> {
    return this.http.delete<Matricula>(`${this.url}/${id}`);
  }

  restaurar(id: number): Observable<Matricula> {
    return this.http.put<Matricula>(`${this.url}/${id}/restaurar`, {});
  }
}
```

</details>

<details>
<summary><code>src/app/services/catalogo.service.ts</code> — ver código</summary>

```ts
import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Carrera, Periodo, Promotor, Sede } from '../models/catalogos';

/**
 * SERVICE de las tablas maestras que se muestran como opciones en los desplegables (solo lectura).
 * Mismo patrón que EstudianteService, pero con un único método por tabla.
 * CAMBIAR AL CASO: un método por cada tabla que se use en un desplegable.
 */
@Injectable({ providedIn: 'root' })
export class CatalogoService {
  private http = inject(HttpClient);

  carreras(): Observable<Carrera[]> {
    return this.http.get<Carrera[]>('/api/carreras');
  }

  sedes(): Observable<Sede[]> {
    return this.http.get<Sede[]>('/api/sedes');
  }

  periodos(): Observable<Periodo[]> {
    return this.http.get<Periodo[]>('/api/periodos');
  }

  promotores(): Observable<Promotor[]> {
    return this.http.get<Promotor[]>('/api/promotores');
  }
}
```

</details>

### 5.7 `utils/descarga.ts` — guardar el archivo exportado

`src/app/utils/descarga.ts`

```ts
/**
 * Descarga un archivo (Blob) que devolvió el backend, con el nombre indicado.
 * Se usa al exportar Excel y PDF: crea un enlace temporal, lo "clica" y lo elimina.
 */
export function descargarArchivo(contenido: Blob, nombre: string): void {
  const url = URL.createObjectURL(contenido);
  const enlace = document.createElement('a');
  enlace.href = url;
  enlace.download = nombre;
  document.body.appendChild(enlace);   // algunos navegadores solo descargan si el enlace está en la página
  enlace.click();
  document.body.removeChild(enlace);
  // La URL se libera un instante después: si se libera enseguida, el navegador puede cancelar la descarga
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
```

### 5.8 Pantalla de Estudiantes (la plantilla)

<details>
<summary><code>src/app/pages/estudiantes/estudiantes.component.ts</code> — ver código</summary>

```ts
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { Estudiante, ResultadoImportacion } from '../../models/estudiante';
import { EstudianteService } from '../../services/estudiante.service';
import { descargarArchivo } from '../../utils/descarga';

/**
 * PANTALLA DE ESTUDIANTES: listar, registrar, editar, eliminar (lógico), restaurar, importar y exportar.
 * Es la plantilla para cualquier tabla del caso.
 *
 * CÓMO ADAPTARLA A OTRA TABLA:
 *   1. Cambia el modelo y el service (Estudiante -> el tuyo).
 *   2. En "form" deja un control por cada campo, con sus validaciones.
 *   3. En el .html cambia las columnas de la tabla y los campos del formulario.
 *
 * "signal" = una variable que, cuando cambia, actualiza la pantalla sola (se lee con (): estudiantes()).
 */
@Component({
  selector: 'app-estudiantes',
  imports: [ReactiveFormsModule],
  templateUrl: './estudiantes.component.html',
})
export class EstudiantesComponent implements OnInit {
  private servicio = inject(EstudianteService);
  private fb = inject(FormBuilder);

  estudiantes = signal<Estudiante[]>([]);                    // filas de la tabla
  vista = signal<'activos' | 'eliminados'>('activos');       // qué pestaña se ve
  editandoId = signal<number | null>(null);                  // null = registrando; con número = editando ese id
  mensaje = signal<{ tipo: 'ok' | 'error'; texto: string } | null>(null);
  resultadoImportacion = signal<ResultadoImportacion | null>(null);

  // VALIDACIÓN DE CAMPOS: obligatorio, formato y largo máximo (igual que las restricciones de la base).
  form = this.fb.nonNullable.group({
    dni: ['', [Validators.required, Validators.pattern(/^\d{8}$/)]],           // exactamente 8 dígitos
    correo: ['', [Validators.required, Validators.email, Validators.maxLength(100)]],
    nombres: ['', [Validators.required, Validators.maxLength(100)]],
    apellidos: ['', [Validators.required, Validators.maxLength(100)]],
  });

  ngOnInit(): void {
    this.cargar();
  }

  // ---------- LISTAR ----------
  cargar(): void {
    const peticion = this.vista() === 'activos' ? this.servicio.listar() : this.servicio.listarEliminados();
    peticion.subscribe({
      next: (datos) => this.estudiantes.set(datos),
      error: (e) => this.mostrarError(e, 'cargar los estudiantes'),
    });
  }

  cambiarVista(vista: 'activos' | 'eliminados'): void {
    this.vista.set(vista);
    this.cargar();
  }

  // ---------- REGISTRAR Y EDITAR ----------
  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();         // muestra los mensajes de error de todos los campos
      return;
    }
    const datos = this.form.getRawValue();  // getRawValue incluye el dni aunque esté deshabilitado al editar
    const id = this.editandoId();
    const peticion = id === null ? this.servicio.crear(datos) : this.servicio.actualizar(id, datos);

    peticion.subscribe({
      next: () => {
        this.mostrarOk(id === null ? 'Estudiante registrado.' : 'Estudiante actualizado.');
        this.cancelar();
        this.cargar();
      },
      error: (e) => this.mostrarError(e, id === null ? 'registrar' : 'actualizar'),
    });
  }

  editar(estudiante: Estudiante): void {
    this.editandoId.set(estudiante.id ?? null);
    this.form.patchValue(estudiante);        // carga los datos en el formulario
    this.form.controls.dni.disable();        // el DNI no se cambia (el backend tampoco lo actualiza)
    this.mensaje.set(null);
  }

  cancelar(): void {
    this.form.reset();
    this.form.controls.dni.enable();
    this.editandoId.set(null);
  }

  // ---------- ELIMINAR Y RESTAURAR (lógico) ----------
  eliminar(estudiante: Estudiante): void {
    if (!confirm(`¿Eliminar a ${estudiante.nombres} ${estudiante.apellidos}?`)) {
      return;
    }
    this.servicio.eliminar(estudiante.id!).subscribe({
      next: () => {
        this.mostrarOk('Estudiante eliminado. Puedes restaurarlo en la pestaña "Eliminados".');
        this.cargar();
      },
      error: (e) => this.mostrarError(e, 'eliminar'),
    });
  }

  restaurar(estudiante: Estudiante): void {
    this.servicio.restaurar(estudiante.id!).subscribe({
      next: () => {
        this.mostrarOk('Estudiante restaurado.');
        this.cargar();
      },
      error: (e) => this.mostrarError(e, 'restaurar'),
    });
  }

  // ---------- IMPORTAR (CSV o Excel) ----------
  importar(evento: Event): void {
    const entrada = evento.target as HTMLInputElement;
    const archivo = entrada.files?.[0];
    if (!archivo) {
      return;
    }
    this.servicio.importar(archivo).subscribe({
      next: (resultado) => {
        this.resultadoImportacion.set(resultado);
        this.mostrarOk(`Importación terminada: ${resultado.importados} registro(s) nuevos.`);
        this.cargar();
      },
      error: (e) => this.mostrarError(e, 'importar el archivo'),
    });
    entrada.value = '';                      // permite elegir el mismo archivo otra vez
  }

  // ---------- EXPORTAR (Excel o PDF) ----------
  exportar(tipo: 'excel' | 'pdf'): void {
    this.servicio.exportar(tipo).subscribe({
      next: (archivo) => descargarArchivo(archivo, tipo === 'excel' ? 'estudiantes.xlsx' : 'estudiantes.pdf'),
      error: (e) => this.mostrarError(e, 'exportar'),
    });
  }

  // ---------- AYUDAS DE LA PANTALLA ----------
  // true si el campo se tocó y no cumple las validaciones (para mostrar su mensaje de error)
  invalido(campo: 'dni' | 'correo' | 'nombres' | 'apellidos'): boolean {
    const control = this.form.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  private mostrarOk(texto: string): void {
    this.mensaje.set({ tipo: 'ok', texto });
  }

  // El backend responde 500 cuando SQL Server rechaza el dato (UNIQUE, FK, CHECK...)
  private mostrarError(e: HttpErrorResponse, accion: string): void {
    const texto =
      e.status === 0
        ? 'No hay conexión con el backend.'
        : e.status === 500
          ? `No se pudo ${accion}. Revisa que el DNI y el correo no estén repetidos.`
          : `No se pudo ${accion} (error ${e.status}).`;
    this.mensaje.set({ tipo: 'error', texto });
  }
}
```

</details>

<details>
<summary><code>src/app/pages/estudiantes/estudiantes.component.html</code> — ver código</summary>

```html
<!--
  PANTALLA DE ESTUDIANTES. Estructura: barra de acciones · mensajes · formulario · pestañas · tabla.
  CAMBIAR AL CASO: los campos del formulario y las columnas de la tabla.
-->
<section class="panel">
  <div class="panel-cabecera">
    <h2>Estudiantes</h2>
    <div class="acciones">
      <!-- El <input type="file"> va oculto: el <label> hace de botón -->
      <label class="boton secundario">
        Importar CSV / Excel
        <input type="file" accept=".csv,.xlsx" (change)="importar($event)" hidden />
      </label>
      <button class="boton secundario" type="button" (click)="exportar('excel')">Exportar Excel</button>
      <button class="boton secundario" type="button" (click)="exportar('pdf')">Exportar PDF</button>
    </div>
  </div>

  <!-- Mensaje de éxito o de error de la última acción -->
  @if (mensaje(); as m) {
    <p class="mensaje" [class.error]="m.tipo === 'error'" role="status">{{ m.texto }}</p>
  }

  <!-- Resultado de la última importación: cuántos entraron y qué filas fallaron -->
  @if (resultadoImportacion(); as r) {
    <div class="resultado-importacion">
      <strong>Importados: {{ r.importados }}</strong>
      @if (r.errores.length > 0) {
        <ul>
          @for (error of r.errores; track error) {
            <li>{{ error }}</li>
          }
        </ul>
      }
      <button class="enlace" type="button" (click)="resultadoImportacion.set(null)">Cerrar</button>
    </div>
  }

  <!-- FORMULARIO: sirve para registrar y para editar (editandoId() distingue los dos casos) -->
  <form class="formulario" [formGroup]="form" (ngSubmit)="guardar()" novalidate>
    <h3>{{ editandoId() === null ? 'Registrar estudiante' : 'Editar estudiante' }}</h3>

    <div class="campo">
      <label for="dni">DNI</label>
      <input id="dni" formControlName="dni" maxlength="8" inputmode="numeric" placeholder="8 dígitos" />
      @if (invalido('dni')) {
        <small class="error">El DNI es obligatorio y debe tener exactamente 8 dígitos.</small>
      }
    </div>

    <div class="campo">
      <label for="correo">Correo</label>
      <input id="correo" formControlName="correo" type="email" placeholder="nombre@correo.com" />
      @if (invalido('correo')) {
        <small class="error">Escribe un correo válido.</small>
      }
    </div>

    <div class="campo">
      <label for="nombres">Nombres</label>
      <input id="nombres" formControlName="nombres" />
      @if (invalido('nombres')) {
        <small class="error">Los nombres son obligatorios.</small>
      }
    </div>

    <div class="campo">
      <label for="apellidos">Apellidos</label>
      <input id="apellidos" formControlName="apellidos" />
      @if (invalido('apellidos')) {
        <small class="error">Los apellidos son obligatorios.</small>
      }
    </div>

    <div class="botones">
      <button class="boton" type="submit">{{ editandoId() === null ? 'Registrar' : 'Guardar cambios' }}</button>
      @if (editandoId() !== null) {
        <button class="boton secundario" type="button" (click)="cancelar()">Cancelar</button>
      }
    </div>
  </form>

  <!-- PESTAÑAS: activos / eliminados (lógicamente) -->
  <div class="pestanas">
    <button type="button" [class.activa]="vista() === 'activos'" (click)="cambiarVista('activos')">Activos</button>
    <button type="button" [class.activa]="vista() === 'eliminados'" (click)="cambiarVista('eliminados')">Eliminados</button>
  </div>

  <!-- TABLA: @for recorre las filas; @empty se muestra si no hay ninguna -->
  <div class="tabla-contenedor">
    <table>
      <thead>
        <tr>
          <th>DNI</th>
          <th>Nombres</th>
          <th>Apellidos</th>
          <th>Correo</th>
          <th class="columna-acciones">Acciones</th>
        </tr>
      </thead>
      <tbody>
        @for (e of estudiantes(); track e.id) {
          <tr>
            <td>{{ e.dni }}</td>
            <td>{{ e.nombres }}</td>
            <td>{{ e.apellidos }}</td>
            <td>{{ e.correo }}</td>
            <td class="columna-acciones">
              @if (vista() === 'activos') {
                <button class="boton pequeno secundario" type="button" (click)="editar(e)">Editar</button>
                <button class="boton pequeno peligro" type="button" (click)="eliminar(e)">Eliminar</button>
              } @else {
                <button class="boton pequeno" type="button" (click)="restaurar(e)">Restaurar</button>
              }
            </td>
          </tr>
        } @empty {
          <tr>
            <td colspan="5" class="vacio">No hay registros.</td>
          </tr>
        }
      </tbody>
    </table>
  </div>
</section>
```

</details>

### 5.9 Pantalla de Matrículas (con llaves foráneas)

La diferencia con Estudiantes: **cada llave foránea es un desplegable** que se llena con otra tabla (`forkJoin` carga las 5 listas a la vez) y al guardar se envía solo el `id` elegido.

<details>
<summary><code>src/app/pages/matriculas/matriculas.component.ts</code> — ver código</summary>

```ts
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';

import { Carrera, Periodo, Promotor, Sede } from '../../models/catalogos';
import { Estudiante } from '../../models/estudiante';
import { Matricula } from '../../models/matricula';
import { CatalogoService } from '../../services/catalogo.service';
import { EstudianteService } from '../../services/estudiante.service';
import { MatriculaService } from '../../services/matricula.service';

/**
 * PANTALLA DE MATRÍCULAS: la tabla con llaves foráneas (relaciones).
 * Muestra cómo se usan los DESPLEGABLES: cada uno se llena con los datos de otra tabla y al guardar
 * se envía solo el id elegido.
 *
 * CÓMO ADAPTARLA: un desplegable (control del form + lista signal + método del CatalogoService)
 * por cada llave foránea de la tabla del caso.
 */
@Component({
  selector: 'app-matriculas',
  imports: [ReactiveFormsModule],
  templateUrl: './matriculas.component.html',
})
export class MatriculasComponent implements OnInit {
  private matriculaService = inject(MatriculaService);
  private estudianteService = inject(EstudianteService);
  private catalogo = inject(CatalogoService);
  private fb = inject(FormBuilder);

  matriculas = signal<Matricula[]>([]);
  vista = signal<'activas' | 'eliminadas'>('activas');
  mensaje = signal<{ tipo: 'ok' | 'error'; texto: string } | null>(null);

  // Las opciones de cada desplegable (se cargan una vez al abrir la pantalla)
  estudiantes = signal<Estudiante[]>([]);
  carreras = signal<Carrera[]>([]);
  periodos = signal<Periodo[]>([]);
  promotores = signal<Promotor[]>([]);
  sedes = signal<Sede[]>([]);

  // 0 = "Seleccione...": Validators.min(1) obliga a elegir una opción real
  form = this.fb.nonNullable.group({
    estudianteId: [0, Validators.min(1)],
    carreraId: [0, Validators.min(1)],
    periodoId: [0, Validators.min(1)],
    promotorId: [0, Validators.min(1)],
    sedeId: [0, Validators.min(1)],
  });

  ngOnInit(): void {
    // forkJoin lanza las 5 consultas a la vez y responde cuando todas terminaron
    forkJoin({
      estudiantes: this.estudianteService.listar(),
      carreras: this.catalogo.carreras(),
      periodos: this.catalogo.periodos(),
      promotores: this.catalogo.promotores(),
      sedes: this.catalogo.sedes(),
    }).subscribe({
      next: (datos) => {
        this.estudiantes.set(datos.estudiantes);
        this.carreras.set(datos.carreras);
        this.periodos.set(datos.periodos);
        this.promotores.set(datos.promotores);
        this.sedes.set(datos.sedes);
      },
      error: (e) => this.mostrarError(e, 'cargar las opciones'),
    });
    this.cargar();
  }

  // ---------- LISTAR ----------
  cargar(): void {
    const peticion =
      this.vista() === 'activas' ? this.matriculaService.listar() : this.matriculaService.listarEliminadas();
    peticion.subscribe({
      next: (datos) => this.matriculas.set(datos),
      error: (e) => this.mostrarError(e, 'cargar las matrículas'),
    });
  }

  cambiarVista(vista: 'activas' | 'eliminadas'): void {
    this.vista.set(vista);
    this.cargar();
  }

  // ---------- REGISTRAR ----------
  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    // Cada relación se envía como objeto con solo su id
    this.matriculaService
      .crear({
        estudiante: { id: v.estudianteId },
        carrera: { id: v.carreraId },
        periodo: { id: v.periodoId },
        promotor: { id: v.promotorId },
        sede: { id: v.sedeId },
      })
      .subscribe({
        next: () => {
          this.mostrarOk('Matrícula registrada.');
          this.form.reset();
          this.cargar();
        },
        error: (e) => this.mostrarError(e, 'registrar la matrícula'),
      });
  }

  // ---------- ELIMINAR Y RESTAURAR (lógico) ----------
  eliminar(matricula: Matricula): void {
    if (!confirm('¿Eliminar esta matrícula?')) {
      return;
    }
    this.matriculaService.eliminar(matricula.id!).subscribe({
      next: () => {
        this.mostrarOk('Matrícula eliminada. Puedes restaurarla en la pestaña "Eliminadas".');
        this.cargar();
      },
      error: (e) => this.mostrarError(e, 'eliminar'),
    });
  }

  restaurar(matricula: Matricula): void {
    this.matriculaService.restaurar(matricula.id!).subscribe({
      next: () => {
        this.mostrarOk('Matrícula restaurada.');
        this.cargar();
      },
      error: (e) => this.mostrarError(e, 'restaurar'),
    });
  }

  // ---------- AYUDAS DE LA PANTALLA ----------
  invalido(campo: 'estudianteId' | 'carreraId' | 'periodoId' | 'promotorId' | 'sedeId'): boolean {
    const control = this.form.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  private mostrarOk(texto: string): void {
    this.mensaje.set({ tipo: 'ok', texto });
  }

  private mostrarError(e: HttpErrorResponse, accion: string): void {
    const texto =
      e.status === 0
        ? 'No hay conexión con el backend.'
        : e.status === 500
          ? `No se pudo ${accion}. ¿El estudiante ya está matriculado en esa carrera y periodo?`
          : `No se pudo ${accion} (error ${e.status}).`;
    this.mensaje.set({ tipo: 'error', texto });
  }
}
```

</details>

<details>
<summary><code>src/app/pages/matriculas/matriculas.component.html</code> — ver código</summary>

```html
<!--
  PANTALLA DE MATRÍCULAS: tabla con relaciones. Cada desplegable <select> se llena con otra tabla.
  [ngValue] guarda el id como NÚMERO (con value sería texto). CAMBIAR AL CASO: un <select> por cada llave foránea.
-->
<section class="panel">
  <div class="panel-cabecera">
    <h2>Matrículas</h2>
  </div>

  @if (mensaje(); as m) {
    <p class="mensaje" [class.error]="m.tipo === 'error'" role="status">{{ m.texto }}</p>
  }

  <form class="formulario" [formGroup]="form" (ngSubmit)="guardar()" novalidate>
    <h3>Registrar matrícula</h3>

    <div class="campo">
      <label for="estudianteId">Estudiante</label>
      <select id="estudianteId" formControlName="estudianteId">
        <option [ngValue]="0">Seleccione...</option>
        @for (e of estudiantes(); track e.id) {
          <option [ngValue]="e.id">{{ e.nombres }} {{ e.apellidos }}</option>
        }
      </select>
      @if (invalido('estudianteId')) {
        <small class="error">Elige un estudiante.</small>
      }
    </div>

    <div class="campo">
      <label for="carreraId">Carrera</label>
      <select id="carreraId" formControlName="carreraId">
        <option [ngValue]="0">Seleccione...</option>
        @for (c of carreras(); track c.id) {
          <option [ngValue]="c.id">{{ c.profesion }}</option>
        }
      </select>
      @if (invalido('carreraId')) {
        <small class="error">Elige una carrera.</small>
      }
    </div>

    <div class="campo">
      <label for="periodoId">Periodo</label>
      <select id="periodoId" formControlName="periodoId">
        <option [ngValue]="0">Seleccione...</option>
        @for (p of periodos(); track p.id) {
          <option [ngValue]="p.id">{{ p.anio }}-{{ p.ciclo }}</option>
        }
      </select>
      @if (invalido('periodoId')) {
        <small class="error">Elige un periodo.</small>
      }
    </div>

    <div class="campo">
      <label for="promotorId">Promotor</label>
      <select id="promotorId" formControlName="promotorId">
        <option [ngValue]="0">Seleccione...</option>
        @for (p of promotores(); track p.id) {
          <option [ngValue]="p.id">{{ p.nombre }} {{ p.apellidos }}</option>
        }
      </select>
      @if (invalido('promotorId')) {
        <small class="error">Elige un promotor.</small>
      }
    </div>

    <div class="campo">
      <label for="sedeId">Sede</label>
      <select id="sedeId" formControlName="sedeId">
        <option [ngValue]="0">Seleccione...</option>
        @for (s of sedes(); track s.id) {
          <option [ngValue]="s.id">{{ s.nombre }} ({{ s.ciudad }})</option>
        }
      </select>
      @if (invalido('sedeId')) {
        <small class="error">Elige una sede.</small>
      }
    </div>

    <div class="botones">
      <button class="boton" type="submit">Registrar</button>
    </div>
  </form>

  <div class="pestanas">
    <button type="button" [class.activa]="vista() === 'activas'" (click)="cambiarVista('activas')">Activas</button>
    <button type="button" [class.activa]="vista() === 'eliminadas'" (click)="cambiarVista('eliminadas')">Eliminadas</button>
  </div>

  <div class="tabla-contenedor">
    <table>
      <thead>
        <tr>
          <th>Estudiante</th>
          <th>Carrera</th>
          <th>Periodo</th>
          <th>Sede</th>
          <th>Promotor</th>
          <th>Fecha</th>
          <th class="columna-acciones">Acciones</th>
        </tr>
      </thead>
      <tbody>
        <!-- m.estudiante.nombres: el backend devuelve cada relación completa, se navega con el punto -->
        @for (m of matriculas(); track m.id) {
          <tr>
            <td>{{ m.estudiante.nombres }} {{ m.estudiante.apellidos }}</td>
            <td>{{ m.carrera.profesion }}</td>
            <td>{{ m.periodo.anio }}-{{ m.periodo.ciclo }}</td>
            <td>{{ m.sede.nombre }}</td>
            <td>{{ m.promotor.nombre }} {{ m.promotor.apellidos }}</td>
            <td>{{ m.fecha }}</td>
            <td class="columna-acciones">
              @if (vista() === 'activas') {
                <button class="boton pequeno peligro" type="button" (click)="eliminar(m)">Eliminar</button>
              } @else {
                <button class="boton pequeno" type="button" (click)="restaurar(m)">Restaurar</button>
              }
            </td>
          </tr>
        } @empty {
          <tr>
            <td colspan="7" class="vacio">No hay registros.</td>
          </tr>
        }
      </tbody>
    </table>
  </div>
</section>
```

</details>

### 5.10 Docker: `Dockerfile` y `nginx.conf.template`

<details>
<summary><code>Dockerfile</code> — ver código</summary>

```dockerfile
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
```

</details>

<details>
<summary><code>nginx.conf.template</code> — ver código</summary>

```nginx
# Configuración de nginx para el frontend. ${BACKEND_URL} la reemplaza Docker al arrancar el contenedor
# (variable de entorno BACKEND_URL). Los demás $ (como $uri) los usa nginx tal cual.
server {
    listen 80;
    root /usr/share/nginx/html;
    index index.html;

    # Permite subir archivos de hasta 10 MB (importar CSV / Excel)
    client_max_body_size 10m;

    # El navegador llama a /api/... en este mismo servidor y nginx lo reenvía al backend
    # (por eso no hay problemas de CORS ni hace falta que el navegador conozca la IP del backend).
    location /api/ {
        proxy_pass ${BACKEND_URL};
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_read_timeout 60s;

        # IMPORTANTE: no reenviar la cabecera Origin. El navegador la añade en los POST/PUT/DELETE y, si llega al
        # backend, Spring la trata como una llamada "de otro sitio" (CORS) y responde 403 salvo que el origen esté
        # permitido. Aquí el navegador y nginx son el mismo origen, así que CORS no hace falta.
        proxy_set_header Origin "";
    }

    # Aplicación Angular: cualquier otra ruta devuelve index.html y Angular decide qué pantalla mostrar
    location / {
        try_files $uri $uri/ /index.html;
    }
}
```

</details>

`styles.css` no se copia aquí (es solo apariencia): los colores están en variables al inicio del archivo; cambiando `--azul` cambia todo el tema.

---

## 6. Adaptarlo al caso nuevo (checklist)

Ejemplo: el caso trae una tabla **`producto`** (`id`, `nombre`, `precio`, `stock`, `deleted_at`). Sigue este orden; después de cada paso, `npx ng build` debe terminar sin errores.

| # | Archivo | Qué hacer |
|---|---|---|
| 1 | `models/producto.ts` | Copia `estudiante.ts` y deja un atributo por columna: `nombre: string; precio: number; stock: number; deletedAt?: string \| null;` |
| 2 | `services/producto.service.ts` | Copia `estudiante.service.ts`; cambia `url = '/api/productos'` y el tipo `Estudiante` → `Producto`. Quita `importar`/`exportar` si el caso no las pide |
| 3 | `pages/productos/productos.component.ts` | Copia la pantalla de estudiantes; cambia modelo y service; en `form` deja un control por campo con sus validaciones |
| 4 | `pages/productos/productos.component.html` | Cambia los campos del formulario y las columnas de la tabla (`<th>` y `<td>`) |
| 5 | `app.routes.ts` y `app.component.html` | Agrega la ruta `{ path: 'productos', component: ProductosComponent }` y el enlace del menú |
| 6 | Backend | La ruta del `service` debe coincidir con la del `@RequestMapping` del controller |

### Validaciones más usadas (`Validators`)

| Quiero | Código |
|---|---|
| Obligatorio | `Validators.required` |
| Correo | `Validators.email` |
| Largo máximo / mínimo | `Validators.maxLength(100)` · `Validators.minLength(3)` |
| Formato (ej. 8 dígitos) | `Validators.pattern(/^\d{8}$/)` |
| Número mínimo / máximo | `Validators.min(1)` · `Validators.max(100)` |
| Solo letras | `Validators.pattern(/^[A-Za-zÁÉÍÓÚáéíóúÑñ ]+$/)` |

Mensaje de error en el `.html`: `@if (invalido('dni')) { <small class="error">Texto del error</small> }`.

### Sintaxis de Angular que se usa

| Sintaxis | Para qué |
|---|---|
| `@if (cond) { ... } @else { ... }` | Mostrar u ocultar |
| `@for (x of lista(); track x.id) { ... } @empty { ... }` | Repetir filas; `@empty` si no hay |
| `[formGroup]="form"` · `formControlName="dni"` | Formulario reactivo |
| `(click)="metodo()"` · `(ngSubmit)="guardar()"` | Eventos |
| `{{ valor }}` | Mostrar un dato |
| `signal<T>(valor)` | Variable reactiva: se lee `x()` y se cambia `x.set(...)` |
| `[ngValue]="e.id"` en `<option>` | El `<select>` guarda un **número** y no un texto |
| `forkJoin({ a: ..., b: ... })` | Hacer varias consultas a la vez |

---

## 7. Errores frecuentes (ya resueltos aquí; si reaparecen)

| Lo que ves | Causa | Solución |
|---|---|---|
| `No provider for HttpClient` | Falta `provideHttpClient()` | Agrégalo en `app.config.ts` |
| Todas las llamadas dan 404 en `npm start` | El backend no está en el 8080 | Levántalo, o cambia el `target` de `proxy.conf.json` |
| Registrar/editar/eliminar dan **403** (los listados sí funcionan) | El navegador envía la cabecera `Origin` y Spring la rechaza por CORS | En nginx: `proxy_set_header Origin "";` (ya está). En desarrollo el origen `http://localhost:4200` ya está permitido en el backend (`CorsConfig`) |
| El **PDF llega vacío** (`204`) | Chrome entrega vacío a `fetch`/XHR si la respuesta trae `Content-Disposition` | El backend **no** envía esa cabecera; el nombre del archivo lo pone `utils/descarga.ts` |
| `Can't bind to 'formGroup'` | Falta `ReactiveFormsModule` | Agrégalo en el `imports` del componente |
| `NG0100 ExpressionChangedAfter...` | Cambiaste un dato mientras Angular dibujaba | Hazlo dentro de `subscribe` o un evento |
| Los mensajes tardan un instante en aparecer | `eventCoalescing: true` agrupa eventos | Es normal; en pruebas automáticas espera el mensaje |
| `ng build` falla por *budgets* | Un archivo supera el límite de tamaño | Sube `maximumError` en `angular.json` |
| `502 Bad Gateway` en Docker/AWS | nginx no alcanza el backend | Revisa `BACKEND_URL` y que el backend esté `Up` (`docker logs`) |

---

## 8. Checklist de prueba manual

| Haz esto | Debe pasar |
|---|---|
| Abrir `/` | Redirige a `/estudiantes` y lista los estudiantes |
| Pulsar *Registrar* con el formulario vacío | Aparecen los mensajes de error y **no** se envía |
| DNI de 3 dígitos o correo sin `@` | Mensaje de formato |
| Registrar un estudiante válido | Mensaje verde y aparece en la tabla |
| Registrar el mismo DNI otra vez | Mensaje rojo (la base lo rechaza) |
| *Editar* | Carga los datos; el DNI queda bloqueado |
| *Eliminar* → pestaña *Eliminados* | Sale de *Activos* y aparece en *Eliminados* |
| *Restaurar* | Vuelve a *Activos* |
| *Exportar Excel* / *Exportar PDF* | Se descargan `estudiantes.xlsx` y `estudiantes.pdf` |
| *Importar* el CSV o Excel de ejemplo (`../docs/estudiantes-ejemplo.csv` / `.xlsx`) | Muestra "Importados: 10"; repetirlo muestra "ya existe" en cada fila |
| Pantalla *Matrículas*: registrar sin elegir | Errores en los 5 desplegables |
| Registrar la misma combinación estudiante + carrera + periodo | Mensaje de error (restricción UNIQUE) |

Este recorrido completo se automatizó con Playwright en Chrome (30 comprobaciones) y pasó al 100 %.
