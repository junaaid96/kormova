import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, provideRouter, RouterStateSnapshot, UrlTree } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AuthService } from './auth.service';
import { guestGuard, roleGuard } from './guards';

const KEY = 'kormova.session';

function jwt(expSecondsFromNow: number): string {
  const payload = btoa(JSON.stringify({ sub: '1', exp: Math.floor(Date.now() / 1000) + expSecondsFromNow })).replace(/=+$/, '');
  return `eyJhbGciOiJIUzI1NiJ9.${payload}.sig`;
}

function session(role: 'CANDIDATE' | 'EMPLOYER' | 'ADMIN', exp = 3600) {
  return JSON.stringify({ token: jwt(exp), user: { id: 1, email: 'a@b.c', fullName: 'A B', role } });
}

function setup() {
  TestBed.configureTestingModule({ providers: [provideZonelessChangeDetection(), provideHttpClient(), provideHttpClientTesting(), provideRouter([])] });
  return TestBed.inject(AuthService);
}

function runGuard(guard: ReturnType<typeof roleGuard>, url = '/employer') {
  return TestBed.runInInjectionContext(() => guard({} as ActivatedRouteSnapshot, { url } as RouterStateSnapshot));
}

describe('AuthService', () => {
  beforeEach(() => localStorage.clear());
  afterEach(() => TestBed.resetTestingModule());

  it('restores a valid session and maps each role to its home', () => {
    localStorage.setItem(KEY, session('EMPLOYER'));
    const auth = setup();
    expect(auth.isAuthenticated()).toBe(true);
    expect(auth.home()).toBe('/employer');
    expect(auth.home('ADMIN')).toBe('/admin');
    expect(auth.home('CANDIDATE')).toBe('/candidate');
    expect(auth.home(null)).toBe('/');
  });

  it('ignores expired or corrupt sessions', () => {
    localStorage.setItem(KEY, session('CANDIDATE', -60));
    expect(setup().isAuthenticated()).toBe(false);
    TestBed.resetTestingModule();
    localStorage.setItem(KEY, '{not json');
    expect(setup().isAuthenticated()).toBe(false);
  });

  it('stores the session after login and clears it on logout', () => {
    const auth = setup();
    const http = TestBed.inject(HttpTestingController);
    auth.login('a@b.c', 'Secret123').subscribe();
    http.expectOne('/api/auth/login').flush({ token: jwt(3600), user: { id: 2, email: 'a@b.c', fullName: 'A', role: 'CANDIDATE' } });
    expect(auth.role()).toBe('CANDIDATE');
    expect(localStorage.getItem(KEY)).toContain('CANDIDATE');
    auth.logout(false);
    expect(auth.isAuthenticated()).toBe(false);
    expect(localStorage.getItem(KEY)).toBeNull();
    http.verify();
  });
});

describe('guards', () => {
  beforeEach(() => localStorage.clear());
  afterEach(() => TestBed.resetTestingModule());

  it('sends anonymous visitors to sign in with a return URL', () => {
    setup();
    const result = runGuard(roleGuard('EMPLOYER')) as UrlTree;
    expect(result.toString()).toBe('/login?next=%2Femployer');
  });

  it('lets the right role in and redirects others home', () => {
    localStorage.setItem(KEY, session('CANDIDATE'));
    setup();
    expect(runGuard(roleGuard('CANDIDATE'), '/candidate')).toBe(true);
    expect((runGuard(roleGuard('ADMIN'), '/admin') as UrlTree).toString()).toBe('/candidate');
    expect((TestBed.runInInjectionContext(() => guestGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot)) as UrlTree).toString()).toBe('/candidate');
  });
});
