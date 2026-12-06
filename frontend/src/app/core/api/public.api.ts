import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { API, Query, toParams } from './http-utils';
import { CompanyDetail, CompanySummary, JobCard, JobDetail, SalaryInsights, SearchResult, Stats, Taxonomy } from './models';

/** Public, anonymous-friendly endpoints: job search, companies, taxonomy and salary insights. */
@Injectable({ providedIn: 'root' })
export class PublicApi {
  private readonly http = inject(HttpClient);

  searchJobs(query: Query) {
    return this.http.get<SearchResult>(`${API}/jobs`, { params: toParams(query) });
  }
  featured() {
    return this.http.get<JobCard[]>(`${API}/jobs/featured`);
  }
  job(slug: string) {
    return this.http.get<JobDetail>(`${API}/jobs/${slug}`);
  }
  similar(slug: string) {
    return this.http.get<JobCard[]>(`${API}/jobs/${slug}/similar`);
  }
  report(slug: string, reason: string, details: string) {
    return this.http.post<void>(`${API}/jobs/${slug}/report`, { reason, details });
  }
  companies(q?: string) {
    return this.http.get<CompanySummary[]>(`${API}/companies`, { params: toParams({ q }) });
  }
  company(slug: string) {
    return this.http.get<CompanyDetail>(`${API}/companies/${slug}`);
  }
  taxonomy() {
    return this.http.get<Taxonomy>(`${API}/meta/taxonomy`);
  }
  stats() {
    return this.http.get<Stats>(`${API}/meta/stats`);
  }
  salaries(query: Query) {
    return this.http.get<SalaryInsights>(`${API}/insights/salaries`, { params: toParams(query) });
  }
}
