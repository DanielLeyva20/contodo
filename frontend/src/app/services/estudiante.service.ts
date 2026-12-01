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
