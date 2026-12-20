import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthResponse, Role, Session } from './models';

const STORAGE_KEY = 'cab.session';

/** Demo accounts are seeded by the backend (see README: 1-Click Demo Credentials). */
export const DEMO_ACCOUNTS = {
  customer: { email: 'demo.customer@cabservice.demo', password: 'Demo@12345' },
  dispatcher: { email: 'demo.dispatcher@cabservice.demo', password: 'Demo@12345' },
} as const;

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly base = `${environment.apiUrl}/api/v1/auth`;

  private readonly _session = signal<Session | null>(this.restore());

  readonly session = this._session.asReadonly();
  readonly isLoggedIn = computed(() => this._session() !== null);
  readonly role = computed<Role | null>(() => this._session()?.role ?? null);
  readonly isStaff = computed(() => {
    const role = this._session()?.role;
    return role === 'DISPATCHER' || role === 'ADMIN';
  });

  get token(): string | null {
    return this._session()?.token ?? null;
  }

  login(email: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.base}/login`, { email, password }).pipe(tap((r) => this.store(r)));
  }

  register(fullName: string, email: string, password: string): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.base}/register`, { fullName, email, password })
      .pipe(tap((r) => this.store(r)));
  }

  demoLogin(kind: keyof typeof DEMO_ACCOUNTS): Observable<AuthResponse> {
    const { email, password } = DEMO_ACCOUNTS[kind];
    return this.login(email, password);
  }

  logout(): void {
    this._session.set(null);
    localStorage.removeItem(STORAGE_KEY);
    void this.router.navigate(['/login']);
  }

  /** Default landing route for a role. */
  homeFor(role: Role | null): string {
    if (role === 'DISPATCHER' || role === 'ADMIN') {
      return '/dispatcher';
    }
    return role === 'CUSTOMER' ? '/customer' : '/login';
  }

  private store(r: AuthResponse): void {
    const session: Session = { token: r.token, email: r.email, fullName: r.fullName, role: r.role };
    this._session.set(session);
    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
  }

  private restore(): Session | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) {
        return null;
      }
      const parsed = JSON.parse(raw) as Partial<Session>;
      if (typeof parsed.token === 'string' && typeof parsed.email === 'string' && typeof parsed.role === 'string') {
        return parsed as Session;
      }
    } catch {
      // Corrupt storage: fall through and start logged out.
    }
    return null;
  }
}
