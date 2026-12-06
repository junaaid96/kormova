import { Routes } from '@angular/router';

export const CANDIDATE_ROUTES: Routes = [
  { path: '', loadComponent: () => import('./dashboard.page').then((m) => m.CandidateDashboardPage), title: 'Overview · Kormova' },
  { path: 'profile', loadComponent: () => import('./profile.page').then((m) => m.ProfilePage), title: 'Profile · Kormova' },
  { path: 'applications', loadComponent: () => import('./applications.page').then((m) => m.ApplicationsPage), title: 'Applications · Kormova' },
  { path: 'saved', loadComponent: () => import('./saved.page').then((m) => m.SavedPage), title: 'Saved jobs · Kormova' },
  { path: 'alerts', loadComponent: () => import('./alerts.page').then((m) => m.AlertsPage), title: 'Job alerts · Kormova' },
  { path: 'interviews', loadComponent: () => import('./interviews.page').then((m) => m.CandidateInterviewsPage), title: 'Interviews · Kormova' },
  { path: 'career', loadComponent: () => import('./career.page').then((m) => m.CareerPage), title: 'AI career coach · Kormova' },
];
