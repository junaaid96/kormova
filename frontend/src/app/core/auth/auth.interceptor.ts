import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { API } from '../api/http-utils';
import { AuthService } from './auth.service';

/** Attaches the bearer token to our own API calls (public endpoints use it to personalise, e.g. match scores). */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = inject(AuthService).token();
  if (!token || !req.url.startsWith(API) || req.url.endsWith('/auth/login') || req.url.endsWith('/auth/register')) {
    return next(req);
  }
  return next(req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }));
};
