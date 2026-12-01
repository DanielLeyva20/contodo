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
