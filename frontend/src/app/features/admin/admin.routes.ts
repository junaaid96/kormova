import { Routes } from '@angular/router';

export const ADMIN_ROUTES: Routes = [
  { path: '', loadComponent: () => import('./dashboard.page').then((m) => m.AdminDashboardPage), title: 'Platform · Kormova' },
  { path: 'moderation', loadComponent: () => import('./moderation.page').then((m) => m.ModerationPage), title: 'Moderation · Kormova' },
  { path: 'reports', loadComponent: () => import('./reports.page').then((m) => m.ReportsPage), title: 'Reports · Kormova' },
  { path: 'users', loadComponent: () => import('./users.page').then((m) => m.UsersPage), title: 'Users · Kormova' },
  { path: 'companies', loadComponent: () => import('./companies.page').then((m) => m.AdminCompaniesPage), title: 'Companies · Kormova' },
];
