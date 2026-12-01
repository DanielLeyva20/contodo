import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { AppComponent } from './app/app.component';

/**
 * PUNTO DE ARRANQUE de Angular: monta el componente raíz (AppComponent) con la configuración global (appConfig).
 * No se suele tocar. Para agregar algo global (como HttpClient) se edita app/app.config.ts.
 */
bootstrapApplication(AppComponent, appConfig)
  .catch((err) => console.error(err));
