import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role } from '../api/models';
import { AuthService } from './auth.service';

/** Requires a session with one of the given roles; otherwise sends the visitor to sign in (and back afterwards). */
export function roleGuard(...roles: Role[]): CanActivateFn {
  return (_route, state) => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.isAuthenticated()) return router.createUrlTree(['/login'], { queryParams: { next: state.url } });
    const role = auth.role();
    return role && roles.includes(role) ? true : router.createUrlTree([auth.home()]);
  };
}

/** Signed-in users skip the login/register pages. */
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.isAuthenticated() ? inject(Router).createUrlTree([auth.home()]) : true;
};
