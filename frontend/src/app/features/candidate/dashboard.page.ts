import { ChangeDetectionStrategy, Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CandidateApi } from '../../core/api/candidate.api';
import { CandidateDashboard, JobCard } from '../../core/api/models';
import { AuthService } from '../../core/auth/auth.service';
import { ChartView, doughnutConfig } from '../../shared/chart';
import { STAGE_TONE } from '../../shared/format';
import { Icon } from '../../shared/icon';
import { JobCardView } from '../../shared/job-card';
import { AgoPipe } from '../../shared/pipes';
import { SaveJobService } from '../../shared/save-job.service';
import { Avatar, MatchRing, Stat } from '../../shared/ui';

@Component({
  selector: 'k-candidate-dashboard',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, Icon, Stat, JobCardView, ChartView, Avatar, MatchRing, AgoPipe],
  template: `
    <h1 class="text-2xl font-bold">Hi {{ auth.user()?.fullName?.split(' ')?.[0] }} 👋</h1>
    <p class="text-muted">Here's where your search stands.</p>
    @if (data(); as d) {
      <div class="mt-6 grid grid-cols-2 md:grid-cols-4 gap-4">
        <k-stat label="Applications" [value]="d.applications" icon="layers" [hint]="d.active + ' active'" />
        <k-stat label="Interviews" [value]="d.interviews" icon="calendar" />
        <k-stat label="Offers" [value]="d.offers" icon="star" />
        <k-stat label="Saved · alerts" [value]="d.saved + ' · ' + d.alerts" icon="bookmark" />
      </div>
      <div class="mt-6 grid lg:grid-cols-3 gap-6">
        <div class="card p-6">
          <div class="flex items-center justify-between"><h2 class="font-bold">Profile strength</h2><span class="font-display text-2xl font-bold text-accent">{{ d.completeness.percent }}%</span></div>
          <div class="h-2 rounded-full bg-surface-2 mt-3"><div class="h-2 rounded-full bg-accent" [style.width.%]="d.completeness.percent"></div></div>
          <ul class="mt-4 space-y-2 text-sm">@for (t of d.completeness.tips; track t) { <li class="flex gap-2 text-muted"><k-icon name="plus" [size]="15" class="text-accent mt-0.5" />{{ t }}</li> }</ul>
          <a routerLink="/candidate/profile" class="btn btn-ghost btn-sm mt-4">Improve profile</a>
        </div>
        <div class="card p-6"><h2 class="font-bold">Applications by stage</h2>
          @if (d.byStage.length) { <k-chart class="h-48 mt-3" [config]="stageChart()" label="Applications by stage" /> } @else { <p class="text-sm text-muted mt-3">No applications yet.</p> }
        </div>
        <div class="ai-card p-6">
          <h2 class="font-bold flex items-center gap-2"><k-icon name="sparkles" class="text-ai" /> AI career coach</h2>
          <p class="text-sm text-muted mt-2">Find your skill gaps for a target role, practise interviews and draft cover letters.</p>
          <div class="mt-4 flex flex-col gap-2">
            <a routerLink="/candidate/career" [queryParams]="{ tool: 'gap' }" class="btn btn-ai btn-sm">Skill-gap analysis</a>
            <a routerLink="/candidate/career" [queryParams]="{ tool: 'interview' }" class="btn btn-ghost btn-sm">Mock interview</a>
          </div>
        </div>
      </div>
      <section class="mt-8">
        <div class="flex items-end justify-between"><h2 class="text-xl font-bold">Recommended for you</h2><a routerLink="/jobs" [queryParams]="{ sort: 'match' }" class="text-sm font-semibold text-accent">See all by match</a></div>
        <div class="mt-4 grid md:grid-cols-2 xl:grid-cols-3 gap-4">
          @for (j of recommended(); track j.id) { <k-job-card [job]="j" [compact]="true" [canSave]="true" (toggleSave)="toggle($event)" /> }
        </div>
      </section>
      <section class="mt-8">
        <h2 class="text-xl font-bold">Recent applications</h2>
        <div class="mt-4 card divide-y divide-line">
          @for (a of d.recentApplications; track a.id) {
            <a routerLink="/candidate/applications" class="flex items-center gap-4 p-4 hover:bg-surface-2">
              <k-avatar [name]="a.job.company.name" [color]="a.job.company.brandColor" [square]="true" />
              <div class="flex-1 min-w-0"><p class="font-semibold truncate">{{ a.job.title }}</p><p class="text-xs text-muted">{{ a.job.company.name }} · applied {{ a.createdAt | ago }}</p></div>
              @if (a.matchScore) { <k-match-ring [score]="a.matchScore" [size]="36" /> }
              <span class="badge" [attr.data-tone]="tone[a.stage]">{{ a.stageLabel }}</span>
            </a>
          } @empty { <p class="p-6 text-sm text-muted">Nothing yet — <a routerLink="/jobs" class="text-accent font-semibold">browse jobs</a>.</p> }
        </div>
      </section>
    } @else { <div class="mt-6 skeleton h-96"></div> }`,
})
export class CandidateDashboardPage implements OnInit {
  private readonly api = inject(CandidateApi);
  private readonly saver = inject(SaveJobService);
  protected readonly auth = inject(AuthService);
  protected readonly data = signal<CandidateDashboard | null>(null);
  protected readonly recommended = signal<JobCard[]>([]);
  protected readonly tone = STAGE_TONE;
  protected readonly stageChart = computed(() => {
    const s = this.data()?.byStage ?? [];
    return doughnutConfig(s.map((x) => x.label), s.map((x) => x.value));
  });

  ngOnInit(): void {
    this.api.dashboard().subscribe((d) => (this.data.set(d), this.recommended.set(d.recommended)));
  }

  toggle(job: JobCard): void {
    this.saver.toggle(job).subscribe((u) => this.recommended.update((l) => l.map((j) => (j.id === u.id ? u : j))));
  }
}
