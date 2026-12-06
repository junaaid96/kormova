import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { API, toParams } from './http-utils';
import {
  AiStatus, AnswerFeedback, BiasReport, CoverLetter, JobDraft, MatchExplanation, ParsedResume, QuestionSet, SkillGapReport,
} from './models';

export interface WriteRequest {
  title: string; category: string; level: string; employmentType: string; workMode: string; location: string; skills: string[];
  companyName?: string; notes?: string;
}

/** Spring AI features. Every endpoint answers even without an LLM (deterministic fallback, flagged via `source`). */
@Injectable({ providedIn: 'root' })
export class AiApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${API}/ai`;

  status() {
    return this.http.get<AiStatus>(`${this.base}/status`);
  }
  parseResume(resumeId: number) {
    return this.http.post<ParsedResume>(`${this.base}/resume/parse`, { resumeId });
  }
  match(jobId: number, explain = false) {
    return this.http.get<MatchExplanation>(`${this.base}/match/${jobId}`, { params: toParams({ explain }) });
  }
  writeJob(req: WriteRequest) {
    return this.http.post<JobDraft>(`${this.base}/job-writer`, req);
  }
  biasCheck(text: string, salaryPublished: boolean) {
    return this.http.post<BiasReport>(`${this.base}/bias-check`, { text, salaryPublished });
  }
  coverLetter(jobId: number) {
    return this.http.post<CoverLetter>(`${this.base}/cover-letter`, { jobId });
  }
  mockInterview(jobId: number) {
    return this.http.post<QuestionSet>(`${this.base}/mock-interview`, { jobId });
  }
  feedback(question: string, answer: string) {
    return this.http.post<AnswerFeedback>(`${this.base}/interview-feedback`, { question, answer });
  }
  skillGap(jobId: number | null, targetRole: string | null) {
    return this.http.post<SkillGapReport>(`${this.base}/skill-gap`, { jobId, targetRole });
  }
  reindex() {
    return this.http.post<Record<string, unknown>>(`${this.base}/reindex`, {});
  }
}
