import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { API } from './http-utils';
import {
  ApplicantDetail, CompanyDetail, CompanyForm, EmployerAnalytics, EmployerJobRow, EmployerJobView, InterviewStatus, InterviewView, JobForm,
  Pipeline, ScheduleRequest, Stage, TalentCard,
} from './models';

export type JobAction = 'submit' | 'reopen' | 'close';

@Injectable({ providedIn: 'root' })
export class EmployerApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${API}/employer`;

  analytics() {
    return this.http.get<EmployerAnalytics>(`${this.base}/analytics`);
  }
  jobs() {
    return this.http.get<EmployerJobRow[]>(`${this.base}/jobs`);
  }
  job(id: number) {
    return this.http.get<EmployerJobView>(`${this.base}/jobs/${id}`);
  }
  createJob(form: JobForm) {
    return this.http.post<EmployerJobView>(`${this.base}/jobs`, form);
  }
  updateJob(id: number, form: JobForm) {
    return this.http.put<EmployerJobView>(`${this.base}/jobs/${id}`, form);
  }
  deleteJob(id: number) {
    return this.http.delete<void>(`${this.base}/jobs/${id}`);
  }
  jobAction(id: number, action: JobAction) {
    return this.http.post<EmployerJobView>(`${this.base}/jobs/${id}/${action}`, {});
  }
  duplicate(id: number) {
    return this.http.post<EmployerJobView>(`${this.base}/jobs/${id}/duplicate`, {});
  }
  pipeline(jobId: number) {
    return this.http.get<Pipeline>(`${this.base}/jobs/${jobId}/pipeline`);
  }
  talent(jobId: number) {
    return this.http.get<TalentCard[]>(`${this.base}/jobs/${jobId}/talent`);
  }
  applicant(id: number) {
    return this.http.get<ApplicantDetail>(`${this.base}/applications/${id}`);
  }
  move(id: number, stage: Stage, note?: string) {
    return this.http.patch<ApplicantDetail>(`${this.base}/applications/${id}/stage`, { stage, note });
  }
  review(id: number, rating: number | null, notes: string) {
    return this.http.put<ApplicantDetail>(`${this.base}/applications/${id}/review`, { rating, notes });
  }
  resumeFile(id: number) {
    return this.http.get(`${this.base}/applications/${id}/resume/file`, { responseType: 'blob' });
  }
  company() {
    return this.http.get<CompanyDetail>(`${this.base}/company`);
  }
  saveCompany(form: CompanyForm) {
    return this.http.put<CompanyDetail>(`${this.base}/company`, form);
  }
  interviews() {
    return this.http.get<InterviewView[]>(`${this.base}/interviews`);
  }
  schedule(req: ScheduleRequest) {
    return this.http.post<InterviewView>(`${this.base}/interviews`, req);
  }
  setInterviewStatus(id: number, status: InterviewStatus) {
    return this.http.patch<InterviewView>(`${this.base}/interviews/${id}`, { status });
  }
}
