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
