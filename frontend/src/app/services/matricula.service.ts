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
