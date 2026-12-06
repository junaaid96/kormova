import { ChangeDetectionStrategy, ChangeDetectorRef, Component, DestroyRef, inject, input, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Subject, debounceTime, switchMap } from 'rxjs';
import { AiApi } from '../../core/api/ai.api';
import { EmployerApi } from '../../core/api/employer.api';
import { BiasReport, JobForm } from '../../core/api/models';
import { AuthService } from '../../core/auth/auth.service';
import { ToastService } from '../../core/state/toast.service';
import { CATEGORY, EMPLOYMENT, LEVEL, WORK_MODE } from '../../shared/format';
import { Icon } from '../../shared/icon';
import { TagInput } from '../../shared/tag-input';
import { SourceBadge } from '../../shared/ui';

@Component({
  selector: 'k-job-form',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, RouterLink, Icon, TagInput, SourceBadge],
  template: `
    <a routerLink="/employer/jobs" class="text-sm text-muted hover:text-ink inline-flex items-center gap-1"><k-icon name="back" [size]="15" /> Jobs</a>
    <h1 class="text-2xl font-bold mt-2">{{ id() ? 'Edit job' : 'Post a job' }}</h1>
    <form class="mt-6 grid xl:grid-cols-[1fr_340px] gap-6" (ngSubmit)="save(true)" #f="ngForm">
      <div class="space-y-6">
        <section class="card p-6 grid md:grid-cols-2 gap-4">
          <div class="md:col-span-2"><label class="label" for="title">Job title</label><input id="title" class="input" [(ngModel)]="form.title" name="title" required maxlength="140" placeholder="e.g. Senior Backend Engineer" data-testid="job-title" /></div>
          <div><label class="label" for="category">Category</label><select id="category" class="input" [(ngModel)]="form.category" name="category">@for (c of categories; track c[0]) { <option [value]="c[0]">{{ c[1] }}</option> }</select></div>
          <div><label class="label" for="level">Level</label><select id="level" class="input" [(ngModel)]="form.level" name="level">@for (c of levels; track c[0]) { <option [value]="c[0]">{{ c[1] }}</option> }</select></div>
          <div><label class="label" for="type">Employment type</label><select id="type" class="input" [(ngModel)]="form.employmentType" name="type">@for (c of types; track c[0]) { <option [value]="c[0]">{{ c[1] }}</option> }</select></div>
          <div><label class="label" for="mode">Work mode</label><select id="mode" class="input" [(ngModel)]="form.workMode" name="mode">@for (c of modes; track c[0]) { <option [value]="c[0]">{{ c[1] }}</option> }</select></div>
          <div class="md:col-span-2"><label class="label" for="location">Location</label><input id="location" class="input" [(ngModel)]="form.location" name="location" required /></div>
          <div class="md:col-span-2"><label class="label" for="skills">Skills</label><k-tag-input [(tags)]="form.skills" inputId="skills" /></div>
          <div class="md:col-span-2 ai-card p-4 flex flex-wrap items-center gap-3">
            <k-icon name="sparkles" class="text-ai" />
            <p class="flex-1 min-w-56 text-sm"><b>AI job-description writer.</b> Fill the basics above, add notes, and get a complete, inclusive draft.</p>
            <input class="input flex-1 min-w-48" [(ngModel)]="notes" name="notes" placeholder="Notes: team, stack, mission (optional)" aria-label="Notes for the AI writer" />
            <button type="button" class="btn btn-ai" (click)="write()" [disabled]="writing() || !form.title" data-testid="ai-write">{{ writing() ? 'Writing…' : 'Write it for me' }}</button>
            @if (draftSource()) { <k-source [source]="draftSource()" /> }
          </div>
        </section>
        <section class="card p-6 space-y-4">
          <div><label class="label" for="summary">Summary <span class="font-normal">(one or two sentences, shown on cards)</span></label><textarea id="summary" class="input" rows="2" [(ngModel)]="form.summary" name="summary" required maxlength="400"></textarea></div>
          <div><label class="label" for="description">Description</label><textarea id="description" class="input" rows="7" [(ngModel)]="form.description" name="description" required (ngModelChange)="check$.next()" data-testid="job-description"></textarea></div>
          <div><label class="label" for="resp">Responsibilities <span class="font-normal">(one per line)</span></label><textarea id="resp" class="input" rows="5" [(ngModel)]="form.responsibilities" name="resp" (ngModelChange)="check$.next()"></textarea></div>
          <div><label class="label" for="req">Requirements <span class="font-normal">(one per line)</span></label><textarea id="req" class="input" rows="5" [(ngModel)]="form.requirements" name="req" (ngModelChange)="check$.next()"></textarea></div>
          <div><label class="label" for="benefits">Benefits <span class="font-normal">(one per line)</span></label><textarea id="benefits" class="input" rows="4" [(ngModel)]="form.benefits" name="benefits"></textarea></div>
        </section>
        <section class="card p-6 grid md:grid-cols-4 gap-4">
          <div><label class="label" for="smin">Salary min (USD / month)</label><input id="smin" type="number" min="0" class="input" [(ngModel)]="form.salaryMin" name="smin" (ngModelChange)="check$.next()" /></div>
          <div><label class="label" for="smax">Salary max</label><input id="smax" type="number" min="0" class="input" [(ngModel)]="form.salaryMax" name="smax" (ngModelChange)="check$.next()" /></div>
          <div><label class="label" for="openings">Openings</label><input id="openings" type="number" min="1" max="100" class="input" [(ngModel)]="form.openings" name="openings" /></div>
          <div><label class="label" for="expires">Closes on</label><input id="expires" type="date" class="input" [(ngModel)]="form.expiresAt" name="expires" /></div>
          @if (form.salaryMin && form.salaryMax && form.salaryMin > form.salaryMax) { <p class="md:col-span-4 text-sm text-neg">Minimum salary is above the maximum.</p> }
        </section>
      </div>

      <aside class="space-y-4 xl:sticky xl:top-24 h-fit">
        <div class="card p-5" data-testid="bias-panel" aria-live="polite">
          <div class="flex items-center justify-between"><p class="font-semibold flex items-center gap-2"><k-icon name="shield" [size]="16" class="text-ai" /> Inclusivity check</p>
            @if (bias(); as b) { <span class="badge" [attr.data-tone]="b.score >= 85 ? 'green' : b.score >= 65 ? 'amber' : 'red'">{{ b.label }}</span> }</div>
          @if (bias(); as b) {
            <p class="font-display text-4xl font-bold mt-2">{{ b.score }}<span class="text-base text-muted">/100</span></p>
            <p class="text-xs text-muted">{{ b.words }} words · avg sentence {{ b.avgSentenceLength }} words · “you” {{ b.youCount }}× vs “we” {{ b.weCount }}×</p>
            <ul class="mt-4 space-y-3 max-h-80 overflow-y-auto">
              @for (i of b.issues; track $index) {
                <li class="text-sm border-l-2 pl-3" [class]="i.severity === 'HIGH' ? 'border-neg' : i.severity === 'WARNING' ? 'border-warn' : 'border-line'">
                  <p><b>“{{ i.phrase }}”</b> <span class="text-xs text-muted">· {{ i.category }}</span></p>
                  <p class="text-xs text-muted">{{ i.message }}</p>
                  @if (i.suggestions.length) {
                    <div class="mt-1 flex flex-wrap gap-1">@for (s of i.suggestions; track s) { <button type="button" class="chip h-6 text-[11px]" (click)="replace(i.phrase, s)">→ {{ s }}</button> }</div>
                  }
                </li>
              } @empty { <li class="text-sm text-accent">No biased or exclusionary language found. ✓</li> }
            </ul>
          } @else { <p class="text-sm text-muted mt-2">Start writing — gendered wording, ageism, ableism, jargon and missing salary are flagged as you type.</p> }
        </div>
        <div class="card p-5 space-y-2">
          <button class="btn btn-primary w-full" type="submit" [disabled]="saving() || f.invalid" data-testid="publish-job">{{ saving() ? 'Saving…' : 'Save & publish' }}</button>
          <button class="btn btn-ghost w-full" type="button" (click)="save(false)" [disabled]="saving() || f.invalid">Save as draft</button>
          <p class="text-xs text-muted">Jobs from verified companies go live immediately; others are reviewed by a moderator first.</p>
        </div>
      </aside>
    </form>`,
})
export class JobFormPage implements OnInit {
  private readonly api = inject(EmployerApi);
  private readonly ai = inject(AiApi);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly toasts = inject(ToastService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly cdr = inject(ChangeDetectorRef);
  readonly id = input<string>();
  protected readonly categories = Object.entries(CATEGORY);
  protected readonly levels = Object.entries(LEVEL);
  protected readonly types = Object.entries(EMPLOYMENT);
  protected readonly modes = Object.entries(WORK_MODE);
  protected readonly bias = signal<BiasReport | null>(null);
  protected readonly writing = signal(false);
  protected readonly saving = signal(false);
  protected readonly draftSource = signal('');
  protected readonly check$ = new Subject<void>();
  protected notes = '';
  protected form: JobForm = {
    title: '', summary: '', description: '', responsibilities: '', requirements: '', benefits: '', skills: [], category: 'ENGINEERING',
    employmentType: 'FULL_TIME', workMode: 'HYBRID', level: 'MID', location: '', salaryMin: null, salaryMax: null, openings: 1, expiresAt: null, publish: true,
  };

  ngOnInit(): void {
    this.check$
      .pipe(
        debounceTime(600),
        switchMap(() => this.ai.biasCheck(this.fullText(), !!(this.form.salaryMin || this.form.salaryMax))),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((b) => this.bias.set(b));
    const id = this.id();
    if (id) {
      this.api.job(Number(id)).subscribe((j) => {
        const { id: _id, slug: _s, status: _st, moderationNote: _m, ...rest } = j;
        this.form = { ...rest, publish: true };
        this.cdr.markForCheck();
        this.check$.next();
      });
    } else {
      this.form.location = this.auth.user()?.location ?? '';
    }
  }

  write(): void {
    this.writing.set(true);
    const f = this.form;
    this.ai
      .writeJob({ title: f.title, category: f.category, level: f.level, employmentType: f.employmentType, workMode: f.workMode, location: f.location, skills: f.skills, companyName: this.auth.user()?.companyName, notes: this.notes })
      .subscribe({
        next: (d) => {
          this.form = { ...this.form, summary: d.summary, description: d.description, responsibilities: d.responsibilities, requirements: d.requirements, benefits: d.benefits, skills: d.skills.length ? d.skills : f.skills };
          this.draftSource.set(d.source);
          this.cdr.markForCheck();
          this.bias.set(d.inclusivity);
          this.writing.set(false);
        },
        error: () => this.writing.set(false),
      });
  }

  replace(phrase: string, suggestion: string): void {
    const re = new RegExp(phrase.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'), 'gi');
    for (const key of ['description', 'responsibilities', 'requirements', 'summary'] as const) this.form[key] = this.form[key].replace(re, suggestion);
    this.form = { ...this.form };
    this.check$.next();
  }

  save(publish: boolean): void {
    this.saving.set(true);
    const body = { ...this.form, publish };
    const id = this.id();
    (id ? this.api.updateJob(Number(id), body) : this.api.createJob(body)).subscribe({
      next: (j) => {
        this.toasts.show(j.status === 'PUBLISHED' ? 'Job is live!' : j.status === 'PENDING_REVIEW' ? 'Submitted for moderation' : 'Draft saved');
        void this.router.navigate(['/employer/jobs']);
      },
      error: () => this.saving.set(false),
    });
  }

  private fullText(): string {
    const f = this.form;
    return [f.title, f.summary, f.description, f.responsibilities, f.requirements].filter(Boolean).join('\n');
  }
}
