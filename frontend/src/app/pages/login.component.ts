import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Observable } from 'rxjs';
import { AuthService, DEMO_ACCOUNTS } from '../core/auth.service';
import { AuthResponse, errorMessage } from '../core/models';

@Component({
  selector: 'app-login',
  imports: [FormsModule],
  template: `
    <h1>{{ mode() === 'login' ? 'Sign in' : 'Create account' }}</h1>
    <p class="lead">Try the app in one click with a demo account.</p>

    <section class="card" aria-label="Demo accounts">
      <h2>1-click demo</h2>
      <div class="row">
        <button class="btn" type="button" [disabled]="loading()" (click)="demo('customer')">Demo Customer</button>
        <button class="btn secondary" type="button" [disabled]="loading()" (click)="demo('dispatcher')">
          Demo Dispatcher
        </button>
      </div>
      <p class="muted">Demo data is seeded by the backend. First request may take up to 30 seconds on the free tier.</p>
    </section>

    <form class="card" (ngSubmit)="submit()" #f="ngForm">
      @if (mode() === 'register') {
        <div class="field">
          <label for="fullName">Full name</label>
          <input id="fullName" name="fullName" required maxlength="120" autocomplete="name" [(ngModel)]="fullName" />
        </div>
      }
      <div class="field">
        <label for="email">Email</label>
        <input id="email" name="email" type="email" required maxlength="255" autocomplete="email" [(ngModel)]="email" />
      </div>
      <div class="field">
        <label for="password">Password</label>
        <input
          id="password"
          name="password"
          type="password"
          required
          minlength="8"
          maxlength="72"
          [attr.autocomplete]="mode() === 'login' ? 'current-password' : 'new-password'"
          [(ngModel)]="password"
        />
        @if (mode() === 'register') {
          <small class="muted">8 to 72 characters.</small>
        }
      </div>
      <div class="row">
        <button class="btn" type="submit" [disabled]="loading() || !f.valid">
          {{ loading() ? 'Please wait...' : mode() === 'login' ? 'Sign in' : 'Register' }}
        </button>
        <button class="btn ghost" type="button" (click)="toggle()">
          {{ mode() === 'login' ? 'Need an account? Register' : 'Have an account? Sign in' }}
        </button>
      </div>
      @if (error()) {
        <div class="alert error" role="alert">{{ error() }}</div>
      }
    </form>
  `,
})
export class LoginComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly mode = signal<'login' | 'register'>('login');
  readonly loading = signal(false);
  readonly error = signal('');

  fullName = '';
  email = '';
  password = '';

  toggle(): void {
    this.mode.set(this.mode() === 'login' ? 'register' : 'login');
    this.error.set('');
  }

  demo(kind: keyof typeof DEMO_ACCOUNTS): void {
    this.run(this.auth.demoLogin(kind));
  }

  submit(): void {
    const request =
      this.mode() === 'login'
        ? this.auth.login(this.email.trim(), this.password)
        : this.auth.register(this.fullName.trim(), this.email.trim(), this.password);
    this.run(request);
  }

  private run(request: Observable<AuthResponse>): void {
    this.loading.set(true);
    this.error.set('');
    request.subscribe({
      next: (r) => {
        this.loading.set(false);
        void this.router.navigate([this.auth.homeFor(r.role)]);
      },
      error: (e: unknown) => {
        this.loading.set(false);
        this.error.set(errorMessage(e, 'Sign in failed. Check your details and try again.'));
      },
    });
  }
}
