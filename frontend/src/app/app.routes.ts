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
