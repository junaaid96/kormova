import { ChangeDetectionStrategy, Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { PublicApi } from '../../core/api/public.api';
import { Band, SalaryInsights, Taxonomy } from '../../core/api/models';
import { SeoService } from '../../core/state/seo.service';
import { ChartView, barConfig } from '../../shared/chart';
import { Icon } from '../../shared/icon';
import { MoneyPipe } from '../../shared/pipes';

@Component({
  selector: 'k-salaries',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, Icon, MoneyPipe, ChartView],
  template: `
    <div class="mx-auto max-w-7xl px-4 py-10">
      <p class="eyebrow">Salary transparency</p>
      <h1 class="text-3xl font-bold mt-1">What roles really pay</h1>
      <p class="text-muted mt-1 max-w-2xl">Monthly USD percentiles computed live from every published job that discloses a salary. Filter to compare.</p>
      <div class="mt-6 flex flex-wrap gap-3">
        <select class="input w-52" [(ngModel)]="category" (ngModelChange)="load()" aria-label="Category">
          <option value="">All categories</option>@for (o of taxonomy()?.categories ?? []; track o.value) { <option [value]="o.value">{{ o.label }}</option> }</select>
        <select class="input w-44" [(ngModel)]="level" (ngModelChange)="load()" aria-label="Level">
          <option value="">All levels</option>@for (o of taxonomy()?.levels ?? []; track o.value) { <option [value]="o.value">{{ o.label }}</option> }</select>
        <select class="input w-44" [(ngModel)]="workMode" (ngModelChange)="load()" aria-label="Work mode">
          <option value="">Any work mode</option>@for (o of taxonomy()?.workModes ?? []; track o.value) { <option [value]="o.value">{{ o.label }}</option> }</select>
      </div>
      @if (data(); as d) {
        <div class="mt-6 card p-6">
          <div class="flex flex-wrap items-end justify-between gap-4">
            <div><p class="text-sm text-muted">Median monthly salary</p><p class="font-display text-5xl font-bold">{{ d.median | money }}</p>
              <p class="text-xs text-muted mt-1">from {{ d.sampleSize }} jobs · {{ d.jobsWithoutSalary }} jobs hide their salary</p></div>
            @if (d.remotePremiumPercent !== null && d.remotePremiumPercent !== undefined) {
              <span class="badge" data-tone="violet">Remote premium {{ d.remotePremiumPercent >= 0 ? '+' : '' }}{{ d.remotePremiumPercent }}%</span>
            }
          </div>
          <div class="mt-6 relative h-3 rounded-full bg-surface-2" role="img" [attr.aria-label]="'Range from ' + d.min + ' to ' + d.max">
            <div class="absolute h-3 rounded-full bg-accent/30" [style.left.%]="pos(d.p25)" [style.width.%]="pos(d.p75) - pos(d.p25)"></div>
            <div class="absolute -top-1 h-5 w-1 rounded bg-accent" [style.left.%]="pos(d.median)"></div>
          </div>
          <div class="mt-2 flex justify-between text-xs text-muted"><span>min {{ d.min | money }}</span><span>p25 {{ d.p25 | money }}</span><span>p75 {{ d.p75 | money }}</span><span>max {{ d.max | money }}</span></div>
          @if (d.highlights.length) {
            <ul class="mt-6 grid md:grid-cols-2 gap-2">@for (h of d.highlights; track h) { <li class="flex gap-2 text-sm"><k-icon name="sparkles" [size]="15" class="text-ai mt-0.5" />{{ h }}</li> }</ul>
          }
        </div>
        <div class="mt-6 grid lg:grid-cols-2 gap-6">
          <div class="card p-6"><h2 class="font-bold">Median by level</h2><k-chart class="h-64 mt-4" [config]="levelChart()" label="Median salary by level" /></div>
          <div class="card p-6"><h2 class="font-bold">Median by category</h2><k-chart class="h-64 mt-4" [config]="categoryChart()" label="Median salary by category" /></div>
          <div class="card p-6"><h2 class="font-bold">By work mode</h2>
            <table class="table mt-2"><thead><tr><th>Mode</th><th class="text-right">p25</th><th class="text-right">Median</th><th class="text-right">p75</th><th class="text-right">Jobs</th></tr></thead>
              <tbody>@for (b of d.byWorkMode; track b.key) { <tr><td>{{ b.label }}</td><td class="text-right">{{ b.p25 | money }}</td><td class="text-right font-semibold">{{ b.median | money }}</td><td class="text-right">{{ b.p75 | money }}</td><td class="text-right">{{ b.count }}</td></tr> }</tbody></table></div>
          <div class="card p-6"><h2 class="font-bold">Best-paid skills</h2>
            <ul class="mt-3 space-y-2">@for (s of d.topSkills; track s.skill) {
              <li class="flex items-center gap-3 text-sm"><span class="w-28 truncate font-semibold">{{ s.skill }}</span>
                <span class="flex-1 h-2 rounded-full bg-surface-2"><span class="block h-2 rounded-full bg-ai" [style.width.%]="(s.median / topSkillMax()) * 100"></span></span>
                <span class="w-16 text-right tabular-nums">{{ s.median | money }}</span></li> }</ul></div>
        </div>
      } @else { <div class="skeleton h-72 mt-6"></div> }
    </div>`,
})
export class SalariesPage implements OnInit {
  private readonly api = inject(PublicApi);
  private readonly seo = inject(SeoService);
  protected readonly data = signal<SalaryInsights | null>(null);
  protected readonly taxonomy = signal<Taxonomy | null>(null);
  protected category = '';
  protected level = '';
  protected workMode = '';
  protected readonly topSkillMax = computed(() => Math.max(1, ...(this.data()?.topSkills ?? []).map((s) => s.median)));

  protected readonly levelChart = computed(() => this.bandChart(this.data()?.byLevel ?? []));
  protected readonly categoryChart = computed(() => this.bandChart(this.data()?.byCategory ?? [], true));

  ngOnInit(): void {
    this.seo.set('Salary insights', 'Live salary percentiles by role, level, work mode and skill.');
    this.api.taxonomy().subscribe((t) => this.taxonomy.set(t));
    this.load();
  }

  load(): void {
    this.api.salaries({ category: this.category, level: this.level, workMode: this.workMode }).subscribe((d) => this.data.set(d));
  }

  protected pos(v?: number): number {
    const d = this.data();
    if (!d || v === undefined || d.min === undefined || d.max === undefined || d.max === d.min) return 0;
    return ((v - d.min) / (d.max - d.min)) * 100;
  }

  protected bandChart(bands: Band[], horizontal = false) {
    return barConfig(bands.map((b) => b.label), bands.map((b) => b.median), 'Median', horizontal);
  }
}
