import { ChangeDetectionStrategy, Component, effect, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CompanyDetail } from '../../core/api/models';
import { PublicApi } from '../../core/api/public.api';
import { SeoService } from '../../core/state/seo.service';
import { Icon } from '../../shared/icon';
import { JobCardView } from '../../shared/job-card';
import { Avatar, EmptyState } from '../../shared/ui';

@Component({
  selector: 'k-company',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, Icon, Avatar, JobCardView, EmptyState],
  template: `
    @if (company(); as c) {
      <div class="h-40" [style.background]="'linear-gradient(120deg, ' + c.brandColor + ', ' + c.brandColor + '55)'"></div>
      <div class="mx-auto max-w-7xl px-4 -mt-12">
        <div class="card p-6 flex flex-wrap items-end gap-5">
          <k-avatar [name]="c.name" [color]="c.brandColor" [size]="88" [square]="true" class="ring-4 ring-surface rounded-xl" />
          <div class="flex-1 min-w-0">
            <h1 class="text-3xl font-bold flex items-center gap-2">{{ c.name }} @if (c.verified) { <span class="badge" data-tone="green"><k-icon name="shield" [size]="12" /> Verified</span> }</h1>
            <p class="text-muted">{{ c.tagline }}</p>
          </div>
          @if (c.website) { <a [href]="c.website" target="_blank" rel="noopener" class="btn btn-ghost"><k-icon name="external" [size]="16" /> Website</a> }
        </div>
        <div class="mt-6 grid lg:grid-cols-[1fr_320px] gap-8">
          <div>
            <section class="card p-6"><h2 class="text-lg font-bold">About</h2><p class="mt-2 text-muted leading-relaxed whitespace-pre-line">{{ c.description }}</p>
              @if (c.perks.length) {
                <h3 class="font-semibold mt-6">Perks</h3>
                <div class="mt-2 flex flex-wrap gap-2">@for (p of c.perks; track p) { <span class="badge" data-tone="green">{{ p }}</span> }</div>
              }
            </section>
            <h2 class="text-xl font-bold mt-10">Open roles ({{ c.openJobs.length }})</h2>
            <div class="mt-4 grid md:grid-cols-2 gap-4">@for (j of c.openJobs; track j.id) { <k-job-card [job]="j" [compact]="true" /> }</div>
            @if (!c.openJobs.length) { <k-empty icon="briefcase" title="No open roles right now" /> }
          </div>
          <aside class="card p-5 h-fit">
            <dl class="space-y-3 text-sm">
              <div class="flex justify-between"><dt class="text-muted">Industry</dt><dd class="font-semibold">{{ c.industry }}</dd></div>
              <div class="flex justify-between"><dt class="text-muted">Size</dt><dd class="font-semibold">{{ c.sizeRange }}</dd></div>
              <div class="flex justify-between"><dt class="text-muted">Headquarters</dt><dd class="font-semibold">{{ c.headquarters }}</dd></div>
              @if (c.foundedYear) { <div class="flex justify-between"><dt class="text-muted">Founded</dt><dd class="font-semibold">{{ c.foundedYear }}</dd></div> }
              <div class="flex justify-between"><dt class="text-muted">Hires on Kormova</dt><dd class="font-semibold">{{ c.hires }}</dd></div>
            </dl>
            <div class="mt-5 rounded-xl bg-accent-soft p-4">
              <p class="text-xs font-semibold text-accent uppercase tracking-wider">Applicant responsiveness</p>
              <p class="font-display text-xl font-bold mt-1">{{ c.responsiveness.label }}</p>
              <p class="text-xs text-muted mt-1">
                @if (c.responsiveness.responseRate !== null && c.responsiveness.responseRate !== undefined) { Replies to {{ c.responsiveness.responseRate }}% of applicants }
                @if (c.responsiveness.avgResponseDays) { · in ~{{ c.responsiveness.avgResponseDays }} days } (based on {{ c.responsiveness.sampleSize }} applications)</p>
            </div>
          </aside>
        </div>
      </div>
    } @else if (missing()) {
      <div class="mx-auto max-w-xl px-4 py-20"><k-empty icon="building" title="Company not found"><a routerLink="/companies" class="btn btn-primary">All companies</a></k-empty></div>
    } @else {
      <div class="mx-auto max-w-7xl px-4 py-8"><div class="skeleton h-80"></div></div>
    }`,
})
export class CompanyPage {
  private readonly api = inject(PublicApi);
  private readonly seo = inject(SeoService);
  readonly slug = input.required<string>();
  protected readonly company = signal<CompanyDetail | null>(null);
  protected readonly missing = signal(false);

  constructor() {
    effect(() => {
      const slug = this.slug();
      this.api.company(slug).subscribe({
        next: (c) => {
          this.company.set(c);
          this.seo.set(`${c.name} jobs`, c.tagline, { '@context': 'https://schema.org', '@type': 'Organization', name: c.name, url: c.website, description: c.tagline });
        },
        error: () => this.missing.set(true),
      });
    });
  }
}
