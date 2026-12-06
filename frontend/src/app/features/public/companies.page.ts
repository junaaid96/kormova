import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Subject, debounceTime, switchMap } from 'rxjs';
import { CompanySummary } from '../../core/api/models';
import { PublicApi } from '../../core/api/public.api';
import { SeoService } from '../../core/state/seo.service';
import { Icon } from '../../shared/icon';
import { Avatar, EmptyState } from '../../shared/ui';

@Component({
  selector: 'k-companies',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, RouterLink, Icon, Avatar, EmptyState],
  template: `
    <div class="mx-auto max-w-7xl px-4 py-10">
      <p class="eyebrow">Companies</p>
      <div class="flex flex-wrap items-end justify-between gap-4">
        <h1 class="text-3xl font-bold mt-1">Who's hiring on Kormova</h1>
        <label class="relative w-full sm:w-80"><span class="sr-only">Search companies</span>
          <k-icon name="search" class="absolute left-3 top-3 text-muted" [size]="16" />
          <input class="input pl-9" placeholder="Search companies or industries" [ngModel]="q" (ngModelChange)="search$.next($event)" /></label>
      </div>
      <div class="mt-8 grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
        @for (c of companies(); track c.id) {
          <a [routerLink]="['/companies', c.slug]" class="card card-hover p-6 flex flex-col gap-3">
            <div class="flex items-center gap-3">
              <k-avatar [name]="c.name" [color]="c.brandColor" [square]="true" [size]="48" />
              <div class="min-w-0"><p class="font-display font-semibold text-lg flex items-center gap-1.5">{{ c.name }}
                @if (c.verified) { <k-icon name="shield" [size]="14" class="text-accent" /> }</p>
                <p class="text-xs text-muted">{{ c.industry }} · {{ c.sizeRange }} people</p></div>
            </div>
            <p class="text-sm text-muted line-clamp-2">{{ c.tagline }}</p>
            <div class="mt-auto pt-2 flex items-center justify-between text-xs">
              <span class="inline-flex items-center gap-1 text-muted"><k-icon name="pin" [size]="13" />{{ c.headquarters }}</span>
              <span class="badge" data-tone="green">{{ c.openJobs }} open</span>
            </div>
            <p class="text-xs text-muted flex items-center gap-1"><k-icon name="clock" [size]="13" /> {{ c.responsiveness }}</p>
          </a>
        }
      </div>
      @if (loaded() && !companies().length) { <k-empty icon="building" title="No companies found" /> }
    </div>`,
})
export class CompaniesPage implements OnInit {
  private readonly api = inject(PublicApi);
  private readonly seo = inject(SeoService);
  protected readonly companies = signal<CompanySummary[]>([]);
  protected readonly loaded = signal(false);
  protected readonly search$ = new Subject<string>();
  protected q = '';

  ngOnInit(): void {
    this.seo.set('Companies', 'Company profiles with open roles, perks and how quickly they respond to applicants.');
    this.search$.pipe(debounceTime(250), switchMap((q) => this.api.companies(q))).subscribe((c) => this.companies.set(c));
    this.api.companies().subscribe((c) => (this.companies.set(c), this.loaded.set(true)));
  }
}
