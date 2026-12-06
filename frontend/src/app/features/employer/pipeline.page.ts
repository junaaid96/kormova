import { ChangeDetectionStrategy, Component, DestroyRef, effect, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { EmployerApi } from '../../core/api/employer.api';
import { Pipeline, PipelineCard, Stage, TalentCard } from '../../core/api/models';
import { LiveService } from '../../core/state/live.service';
import { ToastService } from '../../core/state/toast.service';
import { STAGE } from '../../shared/format';
import { Icon } from '../../shared/icon';
import { AgoPipe } from '../../shared/pipes';
import { Avatar, EmptyState, MatchRing } from '../../shared/ui';
import { ApplicantDrawer } from './applicant-drawer';

/** Kanban ATS: drag cards between stages (or use the keyboard-friendly menu), open an applicant, see AI talent picks. */
@Component({
  selector: 'k-pipeline',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, Icon, Avatar, MatchRing, AgoPipe, ApplicantDrawer, EmptyState],
  template: `
    <a routerLink="/employer/jobs" class="text-sm text-muted hover:text-ink inline-flex items-center gap-1"><k-icon name="back" [size]="15" /> Jobs</a>
    @if (pipeline(); as p) {
      <div class="mt-2 flex flex-wrap items-end justify-between gap-4">
        <div><h1 class="text-2xl font-bold">{{ p.jobTitle }}</h1><p class="text-muted">{{ p.total }} applicants · drag a card to change its stage</p></div>
        <div class="flex gap-2" role="tablist">
          <button type="button" role="tab" class="chip h-9" [class.active]="view() === 'board'" (click)="view.set('board')"><k-icon name="kanban" [size]="14" /> Board</button>
          <button type="button" role="tab" class="chip h-9" [class.active]="view() === 'talent'" (click)="showTalent()" data-testid="talent-tab"><k-icon name="sparkles" [size]="14" /> AI talent picks</button>
          <a [routerLink]="['/jobs', p.jobSlug]" class="chip h-9"><k-icon name="eye" [size]="14" /> Public page</a>
        </div>
      </div>
      @if (view() === 'board') {
        <div class="mt-6 flex gap-4 overflow-x-auto pb-4" data-testid="kanban">
          @for (col of p.columns; track col.stage) {
            <section class="w-72 shrink-0 rounded-2xl bg-surface-2/70 p-3 transition" [class.ring-2]="over() === col.stage" [class.ring-accent]="over() === col.stage"
              (dragover)="$event.preventDefault(); over.set(col.stage)" (dragleave)="over.set(null)" (drop)="drop(col.stage)" [attr.aria-label]="col.label" [attr.data-stage]="col.stage">
              <header class="flex items-center justify-between px-1 mb-3"><h2 class="text-sm font-bold">{{ col.label }}</h2><span class="badge" data-tone="slate">{{ col.cards.length }}</span></header>
              <div class="space-y-2 min-h-24">
                @for (c of col.cards; track c.id) {
                  <article class="card p-3 cursor-grab active:cursor-grabbing hover:border-accent/50" draggable="true" (dragstart)="dragging = c" (dragend)="dragging = null; over.set(null)"
                    (click)="open.set(c.id)" (keydown.enter)="open.set(c.id)" tabindex="0" [attr.aria-label]="c.candidateName + ', match ' + (c.matchScore ?? 'n/a')" data-testid="kanban-card">
                    <div class="flex items-center gap-2">
                      <k-avatar [name]="c.candidateName" [color]="c.avatarColor" [size]="30" />
                      <div class="flex-1 min-w-0"><p class="text-sm font-semibold truncate">{{ c.candidateName }}</p><p class="text-[11px] text-muted truncate">{{ c.headline }}</p></div>
                      @if (c.matchScore !== null && c.matchScore !== undefined) { <k-match-ring [score]="c.matchScore" [size]="30" /> }
                    </div>
                    <div class="mt-2 flex flex-wrap gap-1">@for (s of c.topSkills.slice(0, 3); track s) { <span class="skill !text-[10px]">{{ s }}</span> }</div>
                    <div class="mt-2 flex items-center justify-between text-[11px] text-muted">
                      <span>{{ c.daysInStage }}d in stage</span>
                      <span class="flex items-center gap-2">
                        @if (c.rating) { <span class="text-amber-500">★ {{ c.rating }}</span> }
                        @if (c.unreadMessages) { <span class="text-accent font-bold"><k-icon name="chat" [size]="11" /> {{ c.unreadMessages }}</span> }
                        @if (c.nextInterviewAt) { <span class="text-ai" [title]="'Interview ' + c.nextInterviewAt"><k-icon name="calendar" [size]="11" /></span> }
                        <span>{{ c.appliedAt | ago }}</span>
                      </span>
                    </div>
                    <label class="sr-only" [for]="'mv' + c.id">Move {{ c.candidateName }}</label>
                    <select [id]="'mv' + c.id" class="mt-2 w-full text-[11px] bg-transparent border border-line rounded-md h-6 focus:not-sr-only" (click)="$event.stopPropagation()" (change)="moveTo(c, $any($event.target).value)">
                      <option value="">Move to…</option>@for (s of stages; track s) { @if (s !== c.stage) { <option [value]="s">{{ stageLabel[s] }}</option> } }
                    </select>
                  </article>
                }
              </div>
            </section>
          }
        </div>
      } @else {
        <div class="mt-6">
          <p class="text-sm text-muted mb-4">Candidates who haven't applied yet, ranked by semantic + skill match to this job. Open-to-work profiles only.</p>
          <div class="grid md:grid-cols-2 xl:grid-cols-3 gap-4">
            @for (t of talent(); track t.candidateId) {
              <article class="card p-5" data-testid="talent-card">
                <div class="flex items-center gap-3"><k-avatar [name]="t.name" [color]="t.avatarColor" [size]="44" />
                  <div class="flex-1 min-w-0"><p class="font-semibold">{{ t.name }}</p><p class="text-xs text-muted truncate">{{ t.headline }}</p></div>
                  <k-match-ring [score]="t.matchScore" [size]="44" /></div>
                <p class="text-xs text-muted mt-2">{{ t.location }} · {{ t.yearsExperience }} yrs · {{ t.matchLabel }}</p>
                <div class="mt-3 flex flex-wrap gap-1">@for (s of t.skills.slice(0, 6); track s) { <span class="badge" [attr.data-tone]="t.matchedSkills.includes(s) ? 'green' : 'slate'">{{ s }}</span> }</div>
                @if (t.alreadyApplied) { <p class="text-xs text-accent font-semibold mt-3">Already in your pipeline</p> }
              </article>
            } @empty { <k-empty icon="users" title="No recommendations yet" text="Talent picks appear as candidates complete their profiles." /> }
          </div>
        </div>
      }
    } @else { <div class="mt-6 skeleton h-96"></div> }
    @if (open(); as id) { <k-applicant-drawer [applicationId]="id" (closed)="open.set(null)" (changed)="reload()" /> }`,
})
export class PipelinePage {
  private readonly api = inject(EmployerApi);
  private readonly toasts = inject(ToastService);
  private readonly live = inject(LiveService);
  readonly id = input.required<string>();
  protected readonly pipeline = signal<Pipeline | null>(null);
  protected readonly talent = signal<TalentCard[]>([]);
  protected readonly view = signal<'board' | 'talent'>('board');
  protected readonly open = signal<number | null>(null);
  protected readonly over = signal<Stage | null>(null);
  protected readonly stages: Stage[] = ['APPLIED', 'SCREENING', 'INTERVIEW', 'OFFER', 'HIRED', 'REJECTED'];
  protected readonly stageLabel = STAGE;
  protected dragging: PipelineCard | null = null;

  constructor() {
    effect(() => this.load(Number(this.id())));
    this.live.pipeline$.pipe(takeUntilDestroyed(inject(DestroyRef))).subscribe((e) => {
      if (e.jobId === Number(this.id())) this.reload();
    });
  }

  drop(stage: Stage): void {
    const card = this.dragging;
    this.over.set(null);
    if (card && card.stage !== stage) this.moveTo(card, stage);
  }

  moveTo(card: PipelineCard, stage: string): void {
    if (!stage) return;
    const target = stage as Stage;
    // Optimistic update; the server validates the transition and we reload either way.
    this.pipeline.update((p) =>
      p ? { ...p, columns: p.columns.map((c) => ({ ...c, cards: c.stage === target ? [{ ...card, stage: target, daysInStage: 0 }, ...c.cards] : c.cards.filter((x) => x.id !== card.id) })) } : p,
    );
    this.api.move(card.id, target).subscribe({
      next: () => (this.toasts.show(`${card.candidateName} → ${STAGE[target]}`), this.reload()),
      error: () => this.reload(),
    });
  }

  showTalent(): void {
    this.view.set('talent');
    if (!this.talent().length) this.api.talent(Number(this.id())).subscribe((t) => this.talent.set(t));
  }

  reload(): void {
    this.load(Number(this.id()));
  }

  private load(jobId: number): void {
    this.api.pipeline(jobId).subscribe((p) => this.pipeline.set(p));
  }
}
