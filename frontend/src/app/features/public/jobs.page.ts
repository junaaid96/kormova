import { ChangeDetectionStrategy, Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { CandidateApi } from '../../core/api/candidate.api';
import { Category, FacetValue, Level, SearchResult, WorkMode } from '../../core/api/models';
import { PublicApi } from '../../core/api/public.api';
import { AuthService } from '../../core/auth/auth.service';
import { SeoService } from '../../core/state/seo.service';
import { ToastService } from '../../core/state/toast.service';
import { Icon } from '../../shared/icon';
import { JobCardView } from '../../shared/job-card';
import { SaveJobService } from '../../shared/save-job.service';
import { EmptyState } from '../../shared/ui';

interface Filters {
  q: string;
  location: string;
  category: string[];
  type: string[];
  mode: string[];
  level: string[];
  minSalary: number | null;
  postedWithin: number | null;
  sort: string;
  page: number;
}

const MULTI = ['category', 'type', 'mode', 'level'] as const;
type MultiKey = (typeof MULTI)[number];

@Component({
  selector: 'k-jobs',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, Icon, JobCardView, EmptyState],
  template: `
    <div class="mx-auto max-w-7xl px-4 py-8">
      <form class="card p-2 flex flex-col md:flex-row gap-2" role="search" (ngSubmit)="apply({ page: 0 })">
        <label class="flex items-center gap-2 flex-1 px-3"><k-icon name="search" class="text-muted" /><span class="sr-only">Keywords</span>
          <input class="w-full h-11 outline-none bg-transparent" placeholder="Try “backend engineer who knows Kafka”" [(ngModel)]="draft.q" name="q" data-testid="search-q" /></label>
        <label class="flex items-center gap-2 md:w-64 px-3 md:border-l border-line"><k-icon name="pin" class="text-muted" /><span class="sr-only">Location</span>
          <input class="w-full h-11 outline-none bg-transparent" placeholder="Location" [(ngModel)]="draft.location" name="location" /></label>
        <button class="btn btn-primary h-11 px-6" type="submit">Search</button>
      </form>

      <div class="mt-6 grid lg:grid-cols-[260px_1fr] gap-8">
        <aside class="space-y-6" aria-label="Filters">
          <div class="flex items-center justify-between">
            <p class="font-display font-semibold flex items-center gap-2"><k-icon name="filter" [size]="16" /> Filters</p>
            @if (activeCount() > 0) { <button type="button" class="text-xs font-semibold text-accent" (click)="clear()">Clear all ({{ activeCount() }})</button> }
          </div>
          @for (group of groups; track group.key) {
            <fieldset>
              <legend class="label uppercase tracking-wider">{{ group.label }}</legend>
              <div class="space-y-1">
                @for (f of facet(group.key); track f.value) {
                  <label class="flex items-center gap-2 text-sm py-1 cursor-pointer">
                    <input type="checkbox" class="accent-[var(--accent)] size-4" [checked]="filters()[group.key].includes(f.value)" (change)="toggle(group.key, f.value)" />
                    <span class="flex-1">{{ f.label }}</span><span class="text-xs text-muted tabular-nums">{{ f.count }}</span>
                  </label>
                }
              </div>
            </fieldset>
          }
          <div>
            <label class="label uppercase tracking-wider" for="minSalary">Minimum salary (USD / yr)</label>
            <select id="minSalary" class="input" [ngModel]="filters().minSalary" (ngModelChange)="apply({ minSalary: $event, page: 0 })">
              <option [ngValue]="null">Any</option>
              @for (s of [20000, 40000, 60000, 80000, 100000, 130000]; track s) { <option [ngValue]="s">{{ s / 1000 }}k+</option> }
            </select>
          </div>
          <div>
            <label class="label uppercase tracking-wider" for="posted">Posted within</label>
            <select id="posted" class="input" [ngModel]="filters().postedWithin" (ngModelChange)="apply({ postedWithin: $event, page: 0 })">
              <option [ngValue]="null">Any time</option><option [ngValue]="1">24 hours</option><option [ngValue]="7">7 days</option><option [ngValue]="30">30 days</option>
            </select>
          </div>
          @if (auth.role() === 'CANDIDATE') {
            <button type="button" class="btn btn-ghost w-full" (click)="saveAlert()"><k-icon name="bell" [size]="16" /> Alert me about new matches</button>
          }
        </aside>

        <section aria-live="polite">
          <div class="flex flex-wrap items-center justify-between gap-3 mb-4">
            <div>
              <h1 class="text-2xl font-bold">{{ heading() }}</h1>
              <p class="text-sm text-muted flex items-center gap-2 flex-wrap">
                {{ result()?.page?.totalElements ?? 0 }} jobs
                @if (result()?.semantic) { <span class="badge" data-tone="violet"><k-icon name="sparkles" [size]="12" /> semantic search on</span> }
                @if (result()?.personalized) { <span class="badge" data-tone="green">match scores for you</span> }
              </p>
            </div>
            <label class="flex items-center gap-2 text-sm"><span class="text-muted">Sort</span>
              <select class="input w-44" [ngModel]="filters().sort" (ngModelChange)="apply({ sort: $event, page: 0 })" aria-label="Sort by">
                <option value="">Best</option><option value="newest">Newest</option><option value="salary">Highest salary</option>
                @if (auth.role() === 'CANDIDATE') { <option value="match">Best match for me</option> }
              </select>
            </label>
          </div>
          @if (loading()) {
            <div class="grid md:grid-cols-2 gap-4">@for (i of [1, 2, 3, 4]; track i) { <div class="skeleton h-56"></div> }</div>
          } @else {
            <div class="grid md:grid-cols-2 gap-4">
              @for (j of result()?.page?.content ?? []; track j.id) {
                <k-job-card [job]="j" [canSave]="saver.enabled" (toggleSave)="toggleSave($event)" />
              }
            </div>
            @if (!result()?.page?.content?.length) {
              <k-empty icon="search" title="No jobs match those filters" text="Loosen a filter or try a broader keyword — semantic search also finds related titles." />
            }
          }
          @if ((result()?.page?.totalPages ?? 0) > 1) {
            <nav class="mt-8 flex items-center justify-center gap-2" aria-label="Pagination">
              <button class="btn btn-ghost btn-sm" type="button" [disabled]="filters().page === 0" (click)="apply({ page: filters().page - 1 })">Previous</button>
              <span class="text-sm text-muted">Page {{ filters().page + 1 }} of {{ result()?.page?.totalPages }}</span>
              <button class="btn btn-ghost btn-sm" type="button" [disabled]="filters().page + 1 >= (result()?.page?.totalPages ?? 0)" (click)="apply({ page: filters().page + 1 })">Next</button>
            </nav>
          }
        </section>
      </div>
    </div>`,
})
export class JobsPage implements OnInit {
  private readonly api = inject(PublicApi);
  private readonly candidate = inject(CandidateApi);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly toasts = inject(ToastService);
  private readonly seo = inject(SeoService);
  protected readonly auth = inject(AuthService);
  protected readonly saver = inject(SaveJobService);

  protected readonly filters = signal<Filters>(this.empty());
  protected readonly result = signal<SearchResult | null>(null);
  protected readonly loading = signal(true);
  protected draft = { q: '', location: '' };
  protected readonly groups: { key: MultiKey; label: string; facet: 'category' | 'employmentType' | 'workMode' | 'level' }[] = [
    { key: 'category', label: 'Category', facet: 'category' },
    { key: 'mode', label: 'Work mode', facet: 'workMode' },
    { key: 'type', label: 'Employment type', facet: 'employmentType' },
    { key: 'level', label: 'Experience', facet: 'level' },
  ];
  protected readonly activeCount = computed(() => {
    const f = this.filters();
    return MULTI.reduce((n, k) => n + f[k].length, 0) + (f.minSalary ? 1 : 0) + (f.postedWithin ? 1 : 0) + (f.location ? 1 : 0);
  });
  protected readonly heading = computed(() => (this.filters().q ? `Jobs for “${this.filters().q}”` : 'All open jobs'));

  ngOnInit(): void {
    this.route.queryParamMap.subscribe((p) => {
      const f: Filters = {
        q: p.get('q') ?? '',
        location: p.get('location') ?? '',
        category: p.getAll('category'),
        type: p.getAll('type'),
        mode: p.getAll('mode'),
        level: p.getAll('level'),
        minSalary: p.get('minSalary') ? Number(p.get('minSalary')) : null,
        postedWithin: p.get('postedWithin') ? Number(p.get('postedWithin')) : null,
        sort: p.get('sort') ?? '',
        page: Number(p.get('page') ?? 0),
      };
      this.filters.set(f);
      this.draft = { q: f.q, location: f.location };
      this.seo.set(f.q ? `${f.q} jobs` : 'Find jobs', 'Search open roles with facets, salary filters and AI match scores.');
      this.load(f);
    });
  }

  protected facet(key: MultiKey): FacetValue[] {
    const facets = this.result()?.facets;
    const group = this.groups.find((g) => g.key === key)!;
    return facets ? facets[group.facet] : [];
  }

  protected toggle(key: MultiKey, value: string): void {
    const current = this.filters()[key];
    this.apply({ [key]: current.includes(value) ? current.filter((v) => v !== value) : [...current, value], page: 0 });
  }

  protected apply(patch: Partial<Filters>): void {
    const next = { ...this.filters(), ...this.draft, ...patch };
    void this.router.navigate([], {
      queryParams: {
        q: next.q || null,
        location: next.location || null,
        category: next.category.length ? next.category : null,
        type: next.type.length ? next.type : null,
        mode: next.mode.length ? next.mode : null,
        level: next.level.length ? next.level : null,
        minSalary: next.minSalary || null,
        postedWithin: next.postedWithin || null,
        sort: next.sort || null,
        page: next.page || null,
      },
    });
  }

  protected clear(): void {
    this.draft = { q: this.filters().q, location: '' };
    void this.router.navigate([], { queryParams: { q: this.filters().q || null } });
  }

  protected toggleSave(job: Parameters<SaveJobService['toggle']>[0] & { id: number }): void {
    this.saver.toggle(job).subscribe((updated) =>
      this.result.update((r) =>
        r ? { ...r, page: { ...r.page, content: r.page.content.map((j) => (j.id === updated.id ? { ...j, saved: updated.saved } : j)) } } : r,
      ),
    );
  }

  protected saveAlert(): void {
    const f = this.filters();
    this.candidate
      .createAlert({
        name: f.q || 'My search',
        keywords: f.q,
        category: (f.category[0] as Category) ?? null,
        workMode: (f.mode[0] as WorkMode) ?? null,
        experienceLevel: (f.level[0] as Level) ?? null,
        location: f.location,
        minSalary: f.minSalary,
        active: true,
      })
      .subscribe(() => this.toasts.show('Alert saved — we will notify you when new jobs match.'));
  }

  private load(f: Filters): void {
    this.loading.set(true);
    this.api
      .searchJobs({ ...f, size: 12 })
      .subscribe({ next: (r) => (this.result.set(r), this.loading.set(false)), error: () => this.loading.set(false) });
  }

  private empty(): Filters {
    return { q: '', location: '', category: [], type: [], mode: [], level: [], minSalary: null, postedWithin: null, sort: '', page: 0 };
  }
}
