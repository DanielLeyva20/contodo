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
