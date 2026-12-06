import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { API } from './http-utils';
import {
  AlertForm, AlertView, CandidateApplication, CandidateDashboard, InterviewView, JobCard, ProfileForm, ProfileView, ResumeView,
} from './models';

@Injectable({ providedIn: 'root' })
export class CandidateApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${API}/candidate`;

  dashboard() {
    return this.http.get<CandidateDashboard>(`${this.base}/dashboard`);
  }
  profile() {
    return this.http.get<ProfileView>(`${this.base}/profile`);
  }
  saveProfile(form: ProfileForm) {
    return this.http.put<ProfileView>(`${this.base}/profile`, form);
  }
  uploadResume(file: File) {
    const body = new FormData();
    body.append('file', file);
    return this.http.post<ResumeView>(`${this.base}/resumes`, body);
  }
  setDefaultResume(id: number) {
    return this.http.put<void>(`${this.base}/resumes/${id}/default`, {});
  }
  deleteResume(id: number) {
    return this.http.delete<void>(`${this.base}/resumes/${id}`);
  }
  resumeFile(id: number) {
    return this.http.get(`${this.base}/resumes/${id}/file`, { responseType: 'blob' });
  }
  applications() {
    return this.http.get<CandidateApplication[]>(`${this.base}/applications`);
  }
  apply(jobId: number, resumeId: number | null, coverLetter: string) {
    return this.http.post<CandidateApplication>(`${this.base}/jobs/${jobId}/apply`, { resumeId, coverLetter });
  }
  withdraw(id: number) {
    return this.http.post<CandidateApplication>(`${this.base}/applications/${id}/withdraw`, {});
  }
  saved() {
    return this.http.get<JobCard[]>(`${this.base}/saved-jobs`);
  }
  save(jobId: number) {
    return this.http.put<void>(`${this.base}/saved-jobs/${jobId}`, {});
  }
  unsave(jobId: number) {
    return this.http.delete<void>(`${this.base}/saved-jobs/${jobId}`);
  }
  alerts() {
    return this.http.get<AlertView[]>(`${this.base}/alerts`);
  }
  createAlert(form: AlertForm) {
    return this.http.post<AlertView>(`${this.base}/alerts`, form);
  }
  updateAlert(id: number, form: AlertForm) {
    return this.http.put<AlertView>(`${this.base}/alerts/${id}`, form);
  }
  deleteAlert(id: number) {
    return this.http.delete<void>(`${this.base}/alerts/${id}`);
  }
  interviews() {
    return this.http.get<InterviewView[]>(`${this.base}/interviews`);
  }
}
