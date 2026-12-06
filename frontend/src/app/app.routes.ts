import { Routes } from '@angular/router';
import { guestGuard, roleGuard } from './core/auth/guards';
import { DashLayout, NavItem } from './core/layout/dash-layout';

const candidateNav: NavItem[] = [
  { path: '/candidate', label: 'Overview', icon: 'home', exact: true },
  { path: '/candidate/profile', label: 'Profile & resume', icon: 'user' },
  { path: '/candidate/applications', label: 'Applications', icon: 'layers' },
  { path: '/candidate/saved', label: 'Saved jobs', icon: 'bookmark' },
  { path: '/candidate/alerts', label: 'Job alerts', icon: 'bell' },
  { path: '/candidate/interviews', label: 'Interviews', icon: 'calendar' },
  { path: '/candidate/career', label: 'AI career coach', icon: 'sparkles' },
  { path: '/messages', label: 'Messages', icon: 'chat' },
];
const employerNav: NavItem[] = [
  { path: '/employer', label: 'Analytics', icon: 'chart', exact: true },
  { path: '/employer/jobs', label: 'Jobs & pipelines', icon: 'kanban' },
  { path: '/employer/jobs/new', label: 'Post a job', icon: 'plus', exact: true },
  { path: '/employer/interviews', label: 'Interviews', icon: 'calendar' },
  { path: '/employer/company', label: 'Company profile', icon: 'building' },
  { path: '/messages', label: 'Messages', icon: 'chat' },
];
const adminNav: NavItem[] = [
  { path: '/admin', label: 'Platform', icon: 'chart', exact: true },
  { path: '/admin/moderation', label: 'Job moderation', icon: 'shield' },
  { path: '/admin/reports', label: 'Reports', icon: 'flag' },
  { path: '/admin/users', label: 'Users', icon: 'users' },
  { path: '/admin/companies', label: 'Companies', icon: 'building' },
];

export const routes: Routes = [
  { path: '', loadComponent: () => import('./features/public/home.page').then((m) => m.HomePage) },
  { path: 'jobs', loadComponent: () => import('./features/public/jobs.page').then((m) => m.JobsPage), title: 'Find jobs · Kormova' },
  { path: 'jobs/:slug', loadComponent: () => import('./features/public/job-detail.page').then((m) => m.JobDetailPage) },
  { path: 'companies', loadComponent: () => import('./features/public/companies.page').then((m) => m.CompaniesPage), title: 'Companies · Kormova' },
  { path: 'companies/:slug', loadComponent: () => import('./features/public/company.page').then((m) => m.CompanyPage) },
  { path: 'salaries', loadComponent: () => import('./features/public/salaries.page').then((m) => m.SalariesPage), title: 'Salary insights · Kormova' },
  { path: 'login', canActivate: [guestGuard], loadComponent: () => import('./features/auth/login.page').then((m) => m.LoginPage), title: 'Sign in · Kormova' },
  { path: 'register', canActivate: [guestGuard], loadComponent: () => import('./features/auth/register.page').then((m) => m.RegisterPage), title: 'Create account · Kormova' },
  {
    path: 'messages',
    canActivate: [roleGuard('CANDIDATE', 'EMPLOYER')],
    loadComponent: () => import('./features/messages/messages.page').then((m) => m.MessagesPage),
    title: 'Messages · Kormova',
  },
  {
    path: 'candidate',
    component: DashLayout,
    canActivate: [roleGuard('CANDIDATE')],
    data: { title: 'Candidate', nav: candidateNav },
    loadChildren: () => import('./features/candidate/candidate.routes').then((m) => m.CANDIDATE_ROUTES),
  },
  {
    path: 'employer',
    component: DashLayout,
    canActivate: [roleGuard('EMPLOYER')],
    data: { title: 'Employer', nav: employerNav },
    loadChildren: () => import('./features/employer/employer.routes').then((m) => m.EMPLOYER_ROUTES),
  },
  {
    path: 'admin',
    component: DashLayout,
    canActivate: [roleGuard('ADMIN')],
    data: { title: 'Admin', nav: adminNav },
    loadChildren: () => import('./features/admin/admin.routes').then((m) => m.ADMIN_ROUTES),
  },
  { path: '**', loadComponent: () => import('./features/public/not-found.page').then((m) => m.NotFoundPage), title: 'Not found · Kormova' },
];
