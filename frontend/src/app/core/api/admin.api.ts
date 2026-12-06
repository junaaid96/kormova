import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { API, toParams } from './http-utils';
import { AdminDashboard, CompanyRow, Page, PendingJob, ReportRow, UserRow } from './models';

@Injectable({ providedIn: 'root' })
export class AdminApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${API}/admin`;

  dashboard() {
    return this.http.get<AdminDashboard>(`${this.base}/dashboard`);
  }
  pendingJobs() {
    return this.http.get<PendingJob[]>(`${this.base}/jobs/pending`);
  }
  approve(id: number) {
    return this.http.post<void>(`${this.base}/jobs/${id}/approve`, {});
  }
  reject(id: number, note: string) {
    return this.http.post<void>(`${this.base}/jobs/${id}/reject`, { note });
  }
  reports() {
    return this.http.get<ReportRow[]>(`${this.base}/reports`);
  }
  resolveReport(id: number, closeJob: boolean) {
    return this.http.post<void>(`${this.base}/reports/${id}/resolve`, {}, { params: toParams({ closeJob }) });
  }
  users(role?: string, q?: string, page = 0) {
    return this.http.get<Page<UserRow>>(`${this.base}/users`, { params: toParams({ role, q, page }) });
  }
  setActive(id: number, value: boolean) {
    return this.http.put<void>(`${this.base}/users/${id}/active`, {}, { params: toParams({ value }) });
  }
  companies() {
    return this.http.get<CompanyRow[]>(`${this.base}/companies`);
  }
  setVerified(id: number, value: boolean) {
    return this.http.put<void>(`${this.base}/companies/${id}/verified`, {}, { params: toParams({ value }) });
  }
}
