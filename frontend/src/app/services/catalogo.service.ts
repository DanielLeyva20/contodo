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
