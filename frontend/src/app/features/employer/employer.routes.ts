import { Routes } from '@angular/router';

export const EMPLOYER_ROUTES: Routes = [
  { path: '', loadComponent: () => import('./analytics.page').then((m) => m.EmployerAnalyticsPage), title: 'Analytics · Kormova' },
  { path: 'jobs', loadComponent: () => import('./jobs.page').then((m) => m.EmployerJobsPage), title: 'Jobs · Kormova' },
  { path: 'jobs/new', loadComponent: () => import('./job-form.page').then((m) => m.JobFormPage), title: 'Post a job · Kormova' },
  { path: 'jobs/:id/edit', loadComponent: () => import('./job-form.page').then((m) => m.JobFormPage), title: 'Edit job · Kormova' },
  { path: 'jobs/:id/pipeline', loadComponent: () => import('./pipeline.page').then((m) => m.PipelinePage), title: 'Pipeline · Kormova' },
  { path: 'interviews', loadComponent: () => import('./interviews.page').then((m) => m.EmployerInterviewsPage), title: 'Interviews · Kormova' },
  { path: 'company', loadComponent: () => import('./company.page').then((m) => m.CompanyProfilePage), title: 'Company profile · Kormova' },
];
