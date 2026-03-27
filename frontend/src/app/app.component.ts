import { Component } from '@angular/core';

@Component({
  selector: 'app-root',
  template: `
    <nav class="navbar">
      <a routerLink="/beneficios" routerLinkActive="nav-active" [routerLinkActiveOptions]="{exact: true}">Beneficios</a>
      <a routerLink="/transferencia" routerLinkActive="nav-active">Transferencia</a>
      <a routerLink="/historico" routerLinkActive="nav-active">Historico</a>
    </nav>
    <div class="container">
      <router-outlet></router-outlet>
    </div>
  `
})
export class AppComponent {}
