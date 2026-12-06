import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { ProblemDetail } from '../api/models';
import { ToastService } from '../state/toast.service';
import { AuthService } from './auth.service';

/** Turns RFC 9457 Problem Details into friendly toasts; a 401 on an authenticated call ends the session. */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const toasts = inject(ToastService);
  const auth = inject(AuthService);
  return next(req).pipe(
    catchError((err: unknown) => {
      if (err instanceof HttpErrorResponse) {
        const problem = (err.error ?? {}) as ProblemDetail;
        if (err.status === 401 && auth.isAuthenticated() && !req.url.endsWith('/auth/login')) {
          auth.logout();
          toasts.show('Your session has expired. Please sign in again.', 'warn');
        } else if (err.status === 0) {
          toasts.show('Cannot reach the server. Check your connection.', 'error');
        } else if (err.status !== 404 || req.method !== 'GET') {
          toasts.show(problemMessage(problem, err.status), 'error');
        }
      }
      return throwError(() => err);
    }),
  );
};

export function problemMessage(problem: ProblemDetail, status: number): string {
  if (problem.errors && Object.keys(problem.errors).length) {
    return Object.entries(problem.errors)
      .map(([field, msg]) => `${field}: ${msg}`)
      .join(' · ');
  }
  return problem.detail ?? problem.title ?? `Request failed (${status})`;
}
