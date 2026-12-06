import { ChangeDetectionStrategy, Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminApi } from '../../core/api/admin.api';
import { AiApi } from '../../core/api/ai.api';
import { AdminDashboard } from '../../core/api/models';
import { ToastService } from '../../core/state/toast.service';
import { ChartView, barConfig, doughnutConfig, lineConfig, PALETTE } from '../../shared/chart';
import { Icon } from '../../shared/icon';
import { Stat } from '../../shared/ui';

@Component({
  selector: 'k-admin-dashboard',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, Icon, Stat, ChartView],
  template: `
    <h1 class="text-2xl font-bold">Platform overview</h1>
    @if (d(); as d) {
      <div class="mt-6 grid grid-cols-2 md:grid-cols-4 gap-4">
        <k-stat label="Candidates" [value]="d.candidates" icon="users" />
        <k-stat label="Employers" [value]="d.employers" icon="building" [hint]="d.verifiedCompanies + '/' + d.companies + ' companies verified'" />
        <k-stat label="Published jobs" [value]="d.publishedJobs" icon="briefcase" />
        <k-stat label="Applications" [value]="d.applications" icon="layers" [hint]="d.hires + ' hires'" />
      </div>
      <div class="mt-4 grid md:grid-cols-3 gap-4">
        <a routerLink="/admin/moderation" class="card card-hover p-5 flex items-center gap-4"><span class="size-11 rounded-xl bg-amber-500/15 text-amber-600 grid place-items-center"><k-icon name="shield" /></span>
          <span><span class="block font-display text-2xl font-bold">{{ d.pendingJobs }}</span><span class="text-sm text-muted">jobs awaiting moderation</span></span></a>
        <a routerLink="/admin/reports" class="card card-hover p-5 flex items-center gap-4"><span class="size-11 rounded-xl bg-red-500/12 text-red-600 grid place-items-center"><k-icon name="flag" /></span>
          <span><span class="block font-display text-2xl font-bold">{{ d.openReports }}</span><span class="text-sm text-muted">open reports</span></span></a>
        <div class="ai-card p-5">
          <p class="text-sm font-semibold flex items-center gap-2"><k-icon name="sparkles" class="text-ai" [size]="16" /> Spring AI</p>
          <p class="text-xs mt-2">Chat: <b>{{ d.aiChat ? d.aiChatModel : 'offline → fallback' }}</b></p>
          <p class="text-xs">Embeddings: <b>{{ d.aiEmbeddings ? d.aiEmbeddingModel : 'offline → keyword search' }}</b></p>
          <p class="text-xs">{{ d.liveConnections }} live SSE connections</p>
          <button type="button" class="btn btn-ai btn-sm mt-3" (click)="reindex()" [disabled]="reindexing()">{{ reindexing() ? 'Indexing…' : 'Re-index jobs (pgvector)' }}</button>
        </div>
      </div>
      <div class="mt-6 grid lg:grid-cols-2 gap-6">
        <div class="card p-6"><h2 class="font-bold">Signups & applications · 30 days</h2><k-chart class="h-64 mt-4" [config]="activity()" label="Signups and applications per day" /></div>
        <div class="card p-6"><h2 class="font-bold">Jobs by category</h2><k-chart class="h-64 mt-4" [config]="byCategory()" label="Jobs by category" /></div>
        <div class="card p-6"><h2 class="font-bold">Jobs by status</h2><k-chart class="h-56 mt-4" [config]="byStatus()" label="Jobs by status" /></div>
        <div class="card p-6"><h2 class="font-bold">Platform pipeline</h2><k-chart class="h-56 mt-4" [config]="pipeline()" label="Applications by stage" /></div>
      </div>
    } @else { <div class="mt-6 skeleton h-96"></div> }`,
})
export class AdminDashboardPage implements OnInit {
  private readonly api = inject(AdminApi);
  private readonly ai = inject(AiApi);
  private readonly toasts = inject(ToastService);
  protected readonly d = signal<AdminDashboard | null>(null);
  protected readonly reindexing = signal(false);
  protected readonly activity = computed(() => {
    const s = this.d()?.signupsPerDay ?? [];
    const a = this.d()?.applicationsPerDay ?? [];
    const cfg = lineConfig(s.map((x) => x.date.slice(5)), s.map((x) => x.value), 'Signups');
    cfg.data.datasets.push({ label: 'Applications', data: a.map((x) => x.value), borderColor: PALETTE[1], backgroundColor: PALETTE[1] + '22', fill: true, tension: 0.3, cubicInterpolationMode: 'monotone', pointRadius: 0 } as never);
    cfg.options = { ...cfg.options, plugins: { legend: { display: true } } };
    return cfg;
  });
  protected readonly byCategory = computed(() => {
    const c = this.d()?.jobsByCategory ?? [];
    return barConfig(c.map((x) => x.label), c.map((x) => x.value), 'Jobs', true);
  });
  protected readonly byStatus = computed(() => {
    const c = this.d()?.jobsByStatus ?? [];
    return doughnutConfig(c.map((x) => x.label), c.map((x) => x.value));
  });
  protected readonly pipeline = computed(() => {
    const c = this.d()?.pipeline ?? [];
    return barConfig(c.map((x) => x.label), c.map((x) => x.value), 'Applications');
  });

  ngOnInit(): void {
    this.api.dashboard().subscribe((d) => this.d.set(d));
  }

  reindex(): void {
    this.reindexing.set(true);
    this.ai.reindex().subscribe({
      next: (r) => (this.reindexing.set(false), this.toasts.show(`Re-indexed: ${JSON.stringify(r)}`)),
      error: () => this.reindexing.set(false),
    });
  }
}
