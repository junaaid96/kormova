import { ChangeDetectionStrategy, Component, effect, inject, input, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { JobCard, JobDetail } from '../../core/api/models';
import { PublicApi } from '../../core/api/public.api';
import { AuthService } from '../../core/auth/auth.service';
import { ConfirmService } from '../../core/state/confirm.service';
import { SeoService } from '../../core/state/seo.service';
import { ToastService } from '../../core/state/toast.service';
import { EMPLOYMENT, LEVEL, WORK_MODE, lines } from '../../shared/format';
import { Icon } from '../../shared/icon';
import { JobCardView } from '../../shared/job-card';
import { AgoPipe, MoneyPipe, SalaryPipe } from '../../shared/pipes';
import { SaveJobService } from '../../shared/save-job.service';
import { Avatar, EmptyState } from '../../shared/ui';
import { ApplyDialog } from './apply-dialog';
import { MatchPanel } from './match-panel';

@Component({
  selector: 'k-job-detail',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, Icon, Avatar, JobCardView, SalaryPipe, MoneyPipe, AgoPipe, MatchPanel, ApplyDialog, EmptyState],
  template: `
    @if (job(); as j) {
      <div class="mx-auto max-w-7xl px-4 py-8">
        <a routerLink="/jobs" class="text-sm text-muted hover:text-ink inline-flex items-center gap-1"><k-icon name="back" [size]="15" /> All jobs</a>
        <div class="mt-4 grid lg:grid-cols-[1fr_360px] gap-8">
          <article>
            <header class="card p-6">
              <div class="flex flex-wrap items-start gap-4">
                <k-avatar [name]="j.company.name" [color]="j.company.brandColor" [size]="64" [square]="true" />
                <div class="flex-1 min-w-0">
                  <h1 class="text-3xl font-bold">{{ j.title }}</h1>
                  <p class="mt-1 text-muted flex items-center gap-1.5">
                    <a [routerLink]="['/companies', j.company.slug]" class="font-semibold text-ink hover:text-accent">{{ j.company.name }}</a>
                    @if (j.company.verified) { <span class="badge" data-tone="green"><k-icon name="shield" [size]="11" /> Verified</span> }
                    · {{ j.publishedAt | ago }}
                  </p>
                </div>
                <div class="flex gap-2">
                  @if (saver.enabled) {
                    <button type="button" class="btn btn-ghost" (click)="toggleSave()" [attr.aria-pressed]="j.saved"><k-icon name="bookmark" [size]="16" [class.text-accent]="j.saved" /> {{ j.saved ? 'Saved' : 'Save' }}</button>
                  }
                  @if (canApply()) {
                    @if (j.applied) { <a routerLink="/candidate/applications" class="btn btn-ghost"><k-icon name="check" [size]="16" /> Applied</a> }
                    @else { <button type="button" class="btn btn-primary" (click)="startApply()" data-testid="apply">Apply now</button> }
                  }
                </div>
              </div>
              <dl class="mt-6 grid grid-cols-2 md:grid-cols-4 gap-4 text-sm">
                <div><dt class="text-muted text-xs">Location</dt><dd class="font-semibold">{{ j.location }}</dd></div>
                <div><dt class="text-muted text-xs">Work mode</dt><dd class="font-semibold">{{ mode[j.workMode] }}</dd></div>
                <div><dt class="text-muted text-xs">Type · level</dt><dd class="font-semibold">{{ employment[j.employmentType] }} · {{ level[j.level] }}</dd></div>
                <div><dt class="text-muted text-xs">Salary</dt><dd class="font-semibold">{{ j.salaryMin | salary: j.salaryMax : j.currency }}</dd></div>
              </dl>
              <div class="mt-5 flex flex-wrap gap-1.5">@for (s of j.skills; track s) { <span class="skill">{{ s }}</span> }</div>
            </header>

            <div class="card p-6 mt-6 space-y-8">
              <section><h2 class="text-lg font-bold">About the role</h2><p class="mt-2 text-muted leading-relaxed whitespace-pre-line">{{ j.description }}</p></section>
              @for (s of sections(j); track s.title) {
                @if (s.items.length) {
                  <section><h2 class="text-lg font-bold">{{ s.title }}</h2>
                    <ul class="mt-3 space-y-2">@for (i of s.items; track $index) { <li class="flex gap-2 text-muted"><k-icon name="check" [size]="16" class="text-accent mt-0.5" />{{ i }}</li> }</ul>
                  </section>
                }
              }
            </div>
            <div class="mt-4 flex justify-between text-xs text-muted">
              <span>{{ j.viewCount }} views · {{ j.applicants }} applicants · {{ j.openings }} opening(s)</span>
              @if (auth.isAuthenticated()) { <button type="button" class="hover:text-neg inline-flex items-center gap-1" (click)="report()"><k-icon name="flag" [size]="13" /> Report this job</button> }
            </div>

            @if (similar().length) {
              <section class="mt-10"><h2 class="text-xl font-bold">Similar jobs</h2>
                <div class="mt-4 grid md:grid-cols-2 gap-4">@for (s of similar(); track s.id) { <k-job-card [job]="s" [compact]="true" /> }</div>
              </section>
            }
          </article>

          <aside class="space-y-4">
            @if (auth.role() === 'CANDIDATE') {
              <k-match-panel [jobId]="j.id" />
              <div class="card p-5 space-y-2">
                <p class="font-semibold text-sm">Prepare with the AI coach</p>
                <a [routerLink]="['/candidate/career']" [queryParams]="{ job: j.id, tool: 'interview' }" class="btn btn-ghost w-full justify-start"><k-icon name="mic" [size]="16" /> Mock interview for this role</a>
                <a [routerLink]="['/candidate/career']" [queryParams]="{ job: j.id, tool: 'gap' }" class="btn btn-ghost w-full justify-start"><k-icon name="layers" [size]="16" /> Skill-gap plan</a>
              </div>
            } @else if (!auth.isAuthenticated()) {
              <div class="ai-card p-5"><p class="font-semibold">See how well you match</p>
                <p class="text-sm text-muted mt-1">Sign in as a candidate for an explainable match score and an AI-drafted cover letter.</p>
                <a routerLink="/login" [queryParams]="{ next: '/jobs/' + j.slug }" class="btn btn-ai btn-sm mt-3">Sign in to match</a></div>
            }
            @if (j.salary; as s) {
              <div class="card p-5">
                <p class="font-semibold text-sm flex items-center gap-2"><k-icon name="money" [size]="16" /> Salary vs market</p>
                @if (s.marketMedian) {
                  <p class="font-display text-2xl font-bold mt-2" [class.text-accent]="(s.percentDiff ?? 0) >= 0" [class.text-warn]="(s.percentDiff ?? 0) < 0">
                    {{ (s.percentDiff ?? 0) >= 0 ? '+' : '' }}{{ s.percentDiff }}%</p>
                  <p class="text-sm text-muted">{{ s.label }} — midpoint {{ s.jobMidpoint | money }} vs median {{ s.marketMedian | money }} across {{ s.sampleSize }} similar jobs.</p>
                } @else { <p class="text-sm text-muted mt-2">{{ s.label }}</p> }
              </div>
            }
            <div class="card p-5">
              <div class="flex items-center gap-3"><k-avatar [name]="j.company.name" [color]="j.company.brandColor" [square]="true" />
                <div><p class="font-semibold">{{ j.company.name }}</p><p class="text-xs text-muted">{{ j.company.industry }} · {{ j.companySize }}</p></div></div>
              @if (j.companyTagline) { <p class="text-sm text-muted mt-3">{{ j.companyTagline }}</p> }
              <div class="mt-3 text-sm flex items-center gap-2"><k-icon name="clock" [size]="15" class="text-muted" />
                <span><b>{{ j.responsiveness.label }}</b>@if (j.responsiveness.avgResponseDays) { · replies in ~{{ j.responsiveness.avgResponseDays }} days }</span></div>
              <a [routerLink]="['/companies', j.company.slug]" class="btn btn-ghost btn-sm mt-4 w-full">Company profile</a>
            </div>
          </aside>
        </div>
      </div>
      @if (applying()) {
        <k-apply-dialog [jobId]="j.id" [jobTitle]="j.title" (closed)="applying.set(false)" (applied)="onApplied()" />
      }
    } @else if (missing()) {
      <div class="mx-auto max-w-xl px-4 py-20"><k-empty icon="search" title="This job is no longer available" text="It may have been filled or closed."><a routerLink="/jobs" class="btn btn-primary">Browse open jobs</a></k-empty></div>
    } @else {
      <div class="mx-auto max-w-7xl px-4 py-8 grid lg:grid-cols-[1fr_360px] gap-8"><div class="skeleton h-96"></div><div class="skeleton h-72"></div></div>
    }`,
})
export class JobDetailPage {
  private readonly api = inject(PublicApi);
  private readonly seo = inject(SeoService);
  private readonly router = inject(Router);
  private readonly confirm = inject(ConfirmService);
  private readonly toasts = inject(ToastService);
  protected readonly auth = inject(AuthService);
  protected readonly saver = inject(SaveJobService);
  readonly slug = input.required<string>();
  protected readonly job = signal<JobDetail | null>(null);
  protected readonly similar = signal<JobCard[]>([]);
  protected readonly missing = signal(false);
  protected readonly applying = signal(false);
  protected readonly mode = WORK_MODE;
  protected readonly employment = EMPLOYMENT;
  protected readonly level = LEVEL;

  constructor() {
    effect(() => this.load(this.slug()));
  }

  protected canApply(): boolean {
    return this.auth.role() === 'CANDIDATE' || !this.auth.isAuthenticated();
  }

  protected sections(j: JobDetail) {
    return [
      { title: 'What you will do', items: lines(j.responsibilities) },
      { title: 'What you bring', items: lines(j.requirements) },
      { title: 'Benefits & perks', items: lines(j.benefits) },
    ];
  }

  protected startApply(): void {
    if (!this.auth.isAuthenticated()) {
      void this.router.navigate(['/login'], { queryParams: { next: `/jobs/${this.slug()}` } });
      return;
    }
    this.applying.set(true);
  }

  protected onApplied(): void {
    this.applying.set(false);
    this.job.update((j) => (j ? { ...j, applied: true, applicants: j.applicants + 1 } : j));
    this.toasts.show('Application sent! Track it under Applications.');
  }

  protected toggleSave(): void {
    const j = this.job();
    if (j) this.saver.toggle(j).subscribe((u) => this.job.set(u));
  }

  protected async report(): Promise<void> {
    const reason = await this.confirm.prompt('Report this job', 'Tell our moderators what is wrong (scam, discriminatory, misleading…).', 'Reason', 'Send report');
    if (reason) this.api.report(this.slug(), 'OTHER', reason).subscribe(() => this.toasts.show('Thanks — a moderator will review it.'));
  }

  private load(slug: string): void {
    this.job.set(null);
    this.missing.set(false);
    this.api.job(slug).subscribe({
      next: (j) => {
        this.job.set(j);
        this.seo.set(`${j.title} at ${j.company.name}`, j.summary, this.jsonLd(j));
      },
      error: () => this.missing.set(true),
    });
    this.api.similar(slug).subscribe((s) => this.similar.set(s.slice(0, 4)));
  }

  /** schema.org JobPosting so search engines can show rich job results. */
  private jsonLd(j: JobDetail): object {
    return {
      '@context': 'https://schema.org',
      '@type': 'JobPosting',
      title: j.title,
      description: j.description,
      datePosted: j.publishedAt,
      validThrough: j.expiresAt,
      employmentType: j.employmentType,
      hiringOrganization: { '@type': 'Organization', name: j.company.name },
      jobLocationType: j.workMode === 'REMOTE' ? 'TELECOMMUTE' : undefined,
      jobLocation: { '@type': 'Place', address: j.location },
      baseSalary: j.salaryMin
        ? { '@type': 'MonetaryAmount', currency: j.currency, value: { '@type': 'QuantitativeValue', minValue: j.salaryMin, maxValue: j.salaryMax, unitText: 'YEAR' } }
        : undefined,
      skills: j.skills.join(', '),
    };
  }
}
