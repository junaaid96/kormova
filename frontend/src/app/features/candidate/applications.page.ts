import { ChangeDetectionStrategy, Component, computed, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { CandidateApi } from '../../core/api/candidate.api';
import { CandidateApplication, Stage } from '../../core/api/models';
import { ConfirmService } from '../../core/state/confirm.service';
import { LiveService } from '../../core/state/live.service';
import { ToastService } from '../../core/state/toast.service';
import { STAGE, STAGE_TONE } from '../../shared/format';
import { Icon } from '../../shared/icon';
import { AgoPipe } from '../../shared/pipes';
import { Avatar, EmptyState, MatchRing } from '../../shared/ui';

const ORDER: Stage[] = ['APPLIED', 'SCREENING', 'INTERVIEW', 'OFFER', 'HIRED'];

@Component({
  selector: 'k-applications',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, Icon, Avatar, MatchRing, AgoPipe, EmptyState],
  template: `
    <h1 class="text-2xl font-bold">Applications</h1>
    <p class="text-muted">Every stage change shows up here live, with the full timeline.</p>
    <div class="mt-5 flex flex-wrap gap-2" role="tablist">
      @for (t of tabs; track t.key) {
        <button type="button" role="tab" class="chip" [class.active]="tab() === t.key" [attr.aria-selected]="tab() === t.key" (click)="tab.set(t.key)">{{ t.label }} <span class="opacity-60">{{ count(t.key) }}</span></button>
      }
    </div>
    <div class="mt-5 space-y-4">
      @for (a of visible(); track a.id) {
        <article class="card p-5" data-testid="application">
          <div class="flex flex-wrap items-center gap-4">
            <k-avatar [name]="a.job.company.name" [color]="a.job.company.brandColor" [square]="true" [size]="44" />
            <div class="flex-1 min-w-0">
              <a [routerLink]="['/jobs', a.job.slug]" class="font-display font-semibold hover:text-accent">{{ a.job.title }}</a>
              <p class="text-sm text-muted">{{ a.job.company.name }} · {{ a.job.location }} · applied {{ a.createdAt | ago }}</p>
            </div>
            @if (a.matchScore) { <k-match-ring [score]="a.matchScore" [size]="40" /> }
            <span class="badge" [attr.data-tone]="tone[a.stage]">{{ a.stageLabel }}</span>
          </div>
          @if (a.stage !== 'REJECTED' && a.stage !== 'WITHDRAWN') {
            <ol class="mt-5 grid grid-cols-5 gap-1" aria-label="Progress">
              @for (s of order; track s; let i = $index) {
                <li class="text-center">
                  <div class="h-1.5 rounded-full" [class]="i <= order.indexOf(a.stage) ? 'bg-accent' : 'bg-line'"></div>
                  <span class="text-[11px] mt-1 block" [class]="i <= order.indexOf(a.stage) ? 'text-ink font-semibold' : 'text-muted'">{{ stage[s] }}</span>
                </li>
              }
            </ol>
          }
          @if (a.nextInterview; as iv) {
            <div class="mt-4 rounded-xl bg-ai-soft p-3 text-sm flex items-center gap-2"><k-icon name="calendar" class="text-ai" />
              <b>{{ iv.title }}</b> · {{ fmt(iv.scheduledAt) }} · {{ iv.mode }} @if (iv.location) { · {{ iv.location }} }</div>
          }
          <details class="mt-4">
            <summary class="text-sm font-semibold cursor-pointer text-muted">Timeline ({{ a.timeline.length }})</summary>
            <ol class="mt-3 border-l-2 border-line pl-4 space-y-3">
              @for (t of a.timeline; track $index) {
                <li class="relative"><span class="absolute -left-[1.4rem] top-1 size-2.5 rounded-full bg-accent"></span>
                  <p class="text-sm font-semibold">{{ t.label }}</p>
                  @if (t.note) { <p class="text-xs text-muted">{{ t.note }}</p> }
                  <p class="text-[11px] text-muted">{{ t.createdAt | ago }}</p></li>
              }
            </ol>
          </details>
          <div class="mt-4 flex flex-wrap gap-2">
            <a routerLink="/messages" [queryParams]="{ thread: a.id }" class="btn btn-ghost btn-sm"><k-icon name="chat" [size]="14" /> Message recruiter
              @if (a.unreadMessages) { <span class="badge" data-tone="red">{{ a.unreadMessages }}</span> }</a>
            <a routerLink="/candidate/career" [queryParams]="{ job: a.job.id, tool: 'interview' }" class="btn btn-ghost btn-sm"><k-icon name="mic" [size]="14" /> Practise interview</a>
            @if (a.canWithdraw) { <button type="button" class="btn btn-ghost btn-sm hover:!text-neg" (click)="withdraw(a)">Withdraw</button> }
          </div>
        </article>
      } @empty {
        <k-empty icon="layers" title="No applications here" text="Apply to a job and track every stage right here."><a routerLink="/jobs" class="btn btn-primary">Find jobs</a></k-empty>
      }
    </div>`,
})
export class ApplicationsPage implements OnInit {
  private readonly api = inject(CandidateApi);
  private readonly confirm = inject(ConfirmService);
  private readonly toasts = inject(ToastService);
  private readonly live = inject(LiveService);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly items = signal<CandidateApplication[]>([]);
  protected readonly tab = signal<'active' | 'closed' | 'all'>('active');
  protected readonly order = ORDER;
  protected readonly stage = STAGE;
  protected readonly tone = STAGE_TONE;
  protected readonly tabs = [
    { key: 'active' as const, label: 'Active' },
    { key: 'closed' as const, label: 'Closed' },
    { key: 'all' as const, label: 'All' },
  ];
  protected readonly visible = computed(() => this.items().filter((a) => this.matches(a, this.tab())));

  ngOnInit(): void {
    this.load();
    this.live.application$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => this.load());
  }

  protected count(tab: 'active' | 'closed' | 'all'): number {
    return this.items().filter((a) => this.matches(a, tab)).length;
  }

  protected fmt(iso: string): string {
    return new Date(iso).toLocaleString(undefined, { weekday: 'short', month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' });
  }

  async withdraw(a: CandidateApplication): Promise<void> {
    if (await this.confirm.ask('Withdraw application?', `The recruiter at ${a.job.company.name} will see that you withdrew.`, { danger: true, confirmText: 'Withdraw' })) {
      this.api.withdraw(a.id).subscribe((u) => {
        this.items.update((l) => l.map((x) => (x.id === u.id ? u : x)));
        this.toasts.show('Application withdrawn');
      });
    }
  }

  private matches(a: CandidateApplication, tab: string): boolean {
    const closed = a.stage === 'REJECTED' || a.stage === 'WITHDRAWN' || a.stage === 'HIRED';
    return tab === 'all' || (tab === 'closed' ? closed : !closed);
  }

  private load(): void {
    this.api.applications().subscribe((a) => this.items.set(a));
  }
}
