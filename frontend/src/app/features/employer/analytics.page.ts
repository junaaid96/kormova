import { ChangeDetectionStrategy, Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { EmployerApi } from '../../core/api/employer.api';
import { EmployerAnalytics } from '../../core/api/models';
import { AuthService } from '../../core/auth/auth.service';
import { ChartView, barConfig, lineConfig } from '../../shared/chart';
import { Icon } from '../../shared/icon';
import { Stat } from '../../shared/ui';

@Component({
  selector: 'k-employer-analytics',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, Icon, Stat, ChartView],
  template: `
    <div class="flex flex-wrap items-end justify-between gap-4">
      <div><h1 class="text-2xl font-bold">{{ auth.user()?.companyName }} hiring analytics</h1><p class="text-muted">Funnel, velocity and where your best applicants come from.</p></div>
      <a routerLink="/employer/jobs/new" class="btn btn-primary"><k-icon name="plus" [size]="16" /> Post a job</a>
    </div>
    @if (data(); as d) {
      <div class="mt-6 grid grid-cols-2 md:grid-cols-3 xl:grid-cols-6 gap-4">
        <k-stat label="Open jobs" [value]="d.openJobs" icon="briefcase" />
        <k-stat label="Applicants" [value]="d.totalApplicants" icon="users" [hint]="'+' + d.newThisWeek + ' this week'" />
        <k-stat label="To review" [value]="d.pendingReview" icon="eye" />
        <k-stat label="Interviews" [value]="d.upcomingInterviews" icon="calendar" hint="upcoming" />
        <k-stat label="Hires" [value]="d.hires" icon="star" [hint]="d.avgDaysToHire ? '~' + d.avgDaysToHire.toFixed(0) + ' days to hire' : ''" />
        <k-stat label="Avg match" [value]="d.avgMatchScore ?? '—'" icon="target" [hint]="d.responsiveness.label" />
      </div>
      <div class="mt-6 grid lg:grid-cols-2 gap-6">
        <div class="card p-6"><h2 class="font-bold">Applications · last 30 days</h2><k-chart class="h-64 mt-4" [config]="perDay()" label="Applications per day" /></div>
        <div class="card p-6"><h2 class="font-bold">Hiring funnel</h2><k-chart class="h-64 mt-4" [config]="funnel()" label="Hiring funnel" /></div>
        <div class="card p-6"><h2 class="font-bold">Top applicant skills</h2><k-chart class="h-64 mt-4" [config]="skills()" label="Top applicant skills" /></div>
        <div class="card p-6 overflow-x-auto"><h2 class="font-bold">Job performance</h2>
          <table class="table mt-2"><thead><tr><th>Job</th><th class="text-right">Views</th><th class="text-right">Applicants</th><th class="text-right">Conv.</th><th class="text-right">Avg match</th><th class="text-right">Hired</th></tr></thead>
            <tbody>@for (j of d.jobs; track j.jobId) {
              <tr><td><a [routerLink]="['/employer/jobs', j.jobId, 'pipeline']" class="font-semibold hover:text-accent">{{ j.title }}</a></td>
                <td class="text-right tabular-nums">{{ j.views }}</td><td class="text-right tabular-nums">{{ j.applicants }}</td>
                <td class="text-right tabular-nums">{{ (j.conversion * 100).toFixed(1) }}%</td><td class="text-right tabular-nums">{{ j.avgMatch ?? '—' }}</td><td class="text-right tabular-nums">{{ j.hired }}</td></tr>
            }</tbody></table></div>
      </div>
    } @else { <div class="mt-6 skeleton h-96"></div> }`,
})
export class EmployerAnalyticsPage implements OnInit {
  private readonly api = inject(EmployerApi);
  protected readonly auth = inject(AuthService);
  protected readonly data = signal<EmployerAnalytics | null>(null);
  protected readonly perDay = computed(() => {
    const p = this.data()?.applicationsPerDay ?? [];
    return lineConfig(p.map((x) => x.date.slice(5)), p.map((x) => x.value), 'Applications');
  });
  protected readonly funnel = computed(() => {
    const f = this.data()?.funnel ?? [];
    return barConfig(f.map((x) => x.label), f.map((x) => x.value), 'Candidates', true);
  });
  protected readonly skills = computed(() => {
    const s = this.data()?.topApplicantSkills ?? [];
    return barConfig(s.map((x) => x.label), s.map((x) => x.value), 'Applicants');
  });

  ngOnInit(): void {
    this.api.analytics().subscribe((d) => this.data.set(d));
  }
}
