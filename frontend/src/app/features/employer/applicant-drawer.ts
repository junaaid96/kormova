import { ChangeDetectionStrategy, Component, effect, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { EmployerApi } from '../../core/api/employer.api';
import { ApplicantDetail, InterviewMode, Stage } from '../../core/api/models';
import { ToastService } from '../../core/state/toast.service';
import { STAGE, STAGE_TONE } from '../../shared/format';
import { Icon } from '../../shared/icon';
import { AgoPipe, MoneyPipe } from '../../shared/pipes';
import { Avatar, MatchRing } from '../../shared/ui';

/** Slide-over with everything about one applicant: match breakdown, resume, review, stage moves and interview booking. */
@Component({
  selector: 'k-applicant-drawer',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, RouterLink, Icon, Avatar, MatchRing, AgoPipe, MoneyPipe],
  template: `
    <button type="button" class="fixed inset-0 z-50 w-full bg-black/30 cursor-default" tabindex="-1" aria-label="Close applicant" (click)="closed.emit()"></button>
    <aside class="fixed right-0 top-0 bottom-0 z-50 w-full max-w-xl bg-surface border-l border-line shadow-2xl overflow-y-auto animate-rise" role="dialog" aria-modal="true" aria-label="Applicant" (keydown.escape)="closed.emit()">
      @if (a(); as a) {
        <header class="sticky top-0 bg-surface/95 backdrop-blur border-b border-line p-5 flex items-start gap-4">
          <k-avatar [name]="a.candidate.fullName" [color]="a.candidate.avatarColor" [size]="52" />
          <div class="flex-1 min-w-0">
            <h2 class="font-display text-xl font-bold">{{ a.candidate.fullName }}</h2>
            <p class="text-sm text-muted">{{ a.candidate.headline }}</p>
            <p class="text-xs text-muted">{{ a.candidate.location }} · {{ a.candidate.yearsExperience ?? 0 }} yrs · applied {{ a.appliedAt | ago }}</p>
          </div>
          <button type="button" class="btn-icon" (click)="closed.emit()" aria-label="Close"><k-icon name="x" /></button>
        </header>
        <div class="p-5 space-y-6">
          <div class="flex flex-wrap items-center gap-2">
            <span class="badge" [attr.data-tone]="tone[a.stage]">{{ stage[a.stage] }}</span>
            @for (m of a.allowedMoves; track m) {
              <button type="button" class="btn btn-sm" [class]="m === 'REJECTED' ? 'btn-ghost hover:!text-neg' : 'btn-ghost'" (click)="move(m)" [attr.data-testid]="'move-' + m.toLowerCase()">→ {{ stage[m] }}</button>
            }
          </div>

          @if (a.match; as m) {
            <section class="ai-card p-4">
              <div class="flex items-center gap-3"><k-match-ring [score]="m.score" [size]="52" /><div><p class="font-semibold">{{ m.label }}</p><p class="text-xs text-muted">Explainable match for {{ a.jobTitle }}</p></div></div>
              <div class="mt-3 grid grid-cols-2 gap-2">
                @for (f of m.factors; track f.key) {
                  <div class="text-xs"><div class="flex justify-between"><span>{{ f.label }}</span><b>{{ f.score }}</b></div>
                    <div class="h-1 rounded-full bg-line mt-1"><div class="h-1 rounded-full bg-ai" [style.width.%]="f.score"></div></div></div>
                }
              </div>
              <div class="mt-3 flex flex-wrap gap-1">
                @for (s of m.matchedSkills; track s) { <span class="badge" data-tone="green">{{ s }}</span> }
                @for (s of m.missingSkills; track s) { <span class="badge" data-tone="amber">{{ s }}</span> }
              </div>
            </section>
          }

          <section class="grid grid-cols-2 gap-2">
            @if (a.resume) { <button type="button" class="btn btn-ghost" (click)="resume()"><k-icon name="file" [size]="16" /> Resume</button> }
            <a class="btn btn-ghost" routerLink="/messages" [queryParams]="{ thread: a.id }"><k-icon name="chat" [size]="16" /> Message</a>
          </section>

          <section>
            <h3 class="font-semibold">Review</h3>
            <div class="flex gap-1 mt-2" role="radiogroup" aria-label="Rating">
              @for (n of [1, 2, 3, 4, 5]; track n) {
                <button type="button" role="radio" [attr.aria-checked]="rating === n" [attr.aria-label]="n + ' stars'" (click)="rating = n" [class]="n <= (rating ?? 0) ? 'text-amber-500' : 'text-line'"><k-icon name="star" [size]="22" /></button>
              }
            </div>
            <textarea class="input mt-2" rows="3" [(ngModel)]="notes" placeholder="Private notes for your team" aria-label="Notes"></textarea>
            <button type="button" class="btn btn-ghost btn-sm mt-2" (click)="review()">Save review</button>
          </section>

          <section>
            <h3 class="font-semibold">Schedule interview</h3>
            <form class="grid grid-cols-2 gap-2 mt-2" (ngSubmit)="schedule()">
              <input class="input col-span-2" [(ngModel)]="iv.title" name="ivt" placeholder="Title" aria-label="Interview title" required />
              <input class="input" type="datetime-local" [(ngModel)]="iv.when" name="ivw" aria-label="Date and time" required />
              <select class="input" [(ngModel)]="iv.duration" name="ivd" aria-label="Duration"><option [ngValue]="30">30 min</option><option [ngValue]="45">45 min</option><option [ngValue]="60">60 min</option><option [ngValue]="90">90 min</option></select>
              <select class="input" [(ngModel)]="iv.mode" name="ivm" aria-label="Mode"><option value="VIDEO">Video</option><option value="PHONE">Phone</option><option value="ONSITE">On-site</option></select>
              <input class="input" [(ngModel)]="iv.location" name="ivl" placeholder="Link or address" aria-label="Location" />
              <button class="btn btn-ai col-span-2" type="submit" [disabled]="!iv.when" data-testid="schedule-interview"><k-icon name="calendar" [size]="16" /> Book & notify candidate</button>
            </form>
            @for (i of a.interviews; track i.id) { <p class="text-xs text-muted mt-2">• {{ i.title }} — {{ i.scheduledAt | ago }} ({{ i.status }})</p> }
          </section>

          @if (a.coverLetter) { <section><h3 class="font-semibold">Cover letter</h3><p class="text-sm text-muted whitespace-pre-line mt-2">{{ a.coverLetter }}</p></section> }

          <section>
            <h3 class="font-semibold">Profile</h3>
            @if (a.candidate.summary) { <p class="text-sm text-muted mt-2">{{ a.candidate.summary }}</p> }
            <div class="flex flex-wrap gap-1.5 mt-3">@for (s of a.candidate.skills; track s) { <span class="skill">{{ s }}</span> }</div>
            <p class="text-xs text-muted mt-3">Wants {{ a.candidate.desiredTitle }} · {{ a.candidate.desiredSalary | money }} · {{ a.candidate.preferredWorkMode }}</p>
            <ul class="mt-3 space-y-2">@for (e of a.candidate.experiences; track $index) { <li class="text-sm"><b>{{ e.title }}</b> · {{ e.company }} <span class="text-xs text-muted">{{ e.startDate?.slice(0, 4) }}–{{ e.current ? 'now' : e.endDate?.slice(0, 4) }}</span></li> }</ul>
          </section>

          <section>
            <h3 class="font-semibold">Timeline</h3>
            <ol class="mt-2 border-l-2 border-line pl-4 space-y-2">@for (t of a.timeline; track $index) { <li class="text-sm">{{ t.label }} <span class="text-xs text-muted">· {{ t.createdAt | ago }}</span>@if (t.note) { <p class="text-xs text-muted">{{ t.note }}</p> }</li> }</ol>
          </section>
        </div>
      } @else { <div class="p-6"><div class="skeleton h-96"></div></div> }
    </aside>`,
})
export class ApplicantDrawer {
  private readonly api = inject(EmployerApi);
  private readonly toasts = inject(ToastService);
  readonly applicationId = input.required<number>();
  readonly closed = output<void>();
  readonly changed = output<void>();
  protected readonly a = signal<ApplicantDetail | null>(null);
  protected readonly stage = STAGE;
  protected readonly tone = STAGE_TONE;
  protected rating: number | null = null;
  protected notes = '';
  protected iv = { title: 'Technical interview', when: '', duration: 45, mode: 'VIDEO' as InterviewMode, location: '' };

  constructor() {
    effect(() => this.load(this.applicationId()));
  }

  move(stage: Stage): void {
    this.api.move(this.applicationId(), stage).subscribe((a) => {
      this.set(a);
      this.toasts.show(`Moved to ${STAGE[stage]} — the candidate was notified`);
      this.changed.emit();
    });
  }

  review(): void {
    this.api.review(this.applicationId(), this.rating, this.notes).subscribe((a) => (this.set(a), this.toasts.show('Review saved'), this.changed.emit()));
  }

  schedule(): void {
    this.api
      .schedule({ applicationId: this.applicationId(), title: this.iv.title, scheduledAt: new Date(this.iv.when).toISOString(), durationMinutes: this.iv.duration, mode: this.iv.mode, location: this.iv.location })
      .subscribe(() => {
        this.toasts.show('Interview booked and calendar invite sent');
        this.iv.when = '';
        this.load(this.applicationId());
        this.changed.emit();
      });
  }

  resume(): void {
    this.api.resumeFile(this.applicationId()).subscribe((b) => window.open(URL.createObjectURL(b), '_blank'));
  }

  private load(id: number): void {
    this.api.applicant(id).subscribe((a) => this.set(a));
  }

  private set(a: ApplicantDetail): void {
    this.rating = a.rating ?? null;
    this.notes = a.notes ?? '';
    this.a.set(a);
  }
}
