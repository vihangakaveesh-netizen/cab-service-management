import { Component, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header class="topbar">
      <a class="brand" routerLink="/fare">Cab Service</a>
      <button
        type="button"
        class="btn ghost menu-toggle"
        aria-label="Toggle navigation"
        [attr.aria-expanded]="menuOpen()"
        (click)="menuOpen.set(!menuOpen())"
      >
        Menu
      </button>
      <nav [class.open]="menuOpen()" (click)="menuOpen.set(false)">
        <a routerLink="/fare" routerLinkActive="active">Fare estimator</a>
        @if (auth.session(); as s) {
          <a [routerLink]="auth.homeFor(s.role)" routerLinkActive="active">
            {{ auth.isStaff() ? 'Dispatch' : 'My rides' }}
          </a>
          <span class="who">{{ s.fullName }} <small>{{ s.role }}</small></span>
          <button type="button" class="btn ghost" (click)="auth.logout()">Sign out</button>
        } @else {
          <a routerLink="/login" routerLinkActive="active">Sign in</a>
        }
      </nav>
    </header>
    <main class="container">
      <router-outlet />
    </main>
    <footer class="footer">Cab Service Management System. Spring Boot 3.4 + Angular 19.</footer>
  `,
})
export class AppComponent {
  readonly auth = inject(AuthService);
  readonly menuOpen = signal(false);
}
