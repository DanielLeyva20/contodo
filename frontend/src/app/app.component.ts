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
