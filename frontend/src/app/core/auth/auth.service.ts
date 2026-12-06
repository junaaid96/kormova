import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { API } from '../api/http-utils';
import { AuthResponse, Role, UserView } from '../api/models';

const STORAGE_KEY = 'kormova.session';

interface Session {
  token: string;
  user: UserView;
}

export interface RegisterForm {
  fullName: string;
  email: string;
  password: string;
  role: Role;
  companyName?: string;
}

/** The signed-in session as signals, persisted to localStorage; expired tokens are dropped on restore. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly session = signal<Session | null>(this.restore());

  readonly user = computed(() => this.session()?.user ?? null);
  readonly token = computed(() => this.session()?.token ?? null);
  readonly isAuthenticated = computed(() => this.session() !== null);
  readonly role = computed<Role | null>(() => this.user()?.role ?? null);

  login(email: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${API}/auth/login`, { email, password }).pipe(tap((res) => this.store(res)));
  }

  register(form: RegisterForm): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${API}/auth/register`, form).pipe(tap((res) => this.store(res)));
  }

  updateUser(user: UserView): void {
    const s = this.session();
    if (s) this.persist({ ...s, user });
  }

  logout(redirect = true): void {
    localStorage.removeItem(STORAGE_KEY);
    this.session.set(null);
    if (redirect) void this.router.navigate(['/login']);
  }

  /** Where each role lands after signing in. */
  home(role: Role | null = this.role()): string {
    switch (role) {
      case 'EMPLOYER':
        return '/employer';
      case 'ADMIN':
        return '/admin';
      case 'CANDIDATE':
        return '/candidate';
      default:
        return '/';
    }
  }

  private store(res: AuthResponse): void {
    this.persist({ token: res.token, user: res.user });
  }

  private persist(session: Session): void {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    this.session.set(session);
  }

  private restore(): Session | null {
    try {
      const raw = typeof localStorage === 'undefined' ? null : localStorage.getItem(STORAGE_KEY);
      if (!raw) return null;
      const session = JSON.parse(raw) as Session;
      const payload = JSON.parse(atob(session.token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/'))) as { exp?: number };
      return !payload.exp || payload.exp * 1000 > Date.now() ? session : null;
    } catch {
      return null;
    }
  }
}
