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
