import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { PublicApi } from '../../core/api/public.api';
import { CompanySummary, JobCard, Stats, Taxonomy } from '../../core/api/models';
import { AuthService } from '../../core/auth/auth.service';
import { SeoService } from '../../core/state/seo.service';
import { Icon } from '../../shared/icon';
import { JobCardView } from '../../shared/job-card';
import { SaveJobService } from '../../shared/save-job.service';
import { Avatar } from '../../shared/ui';

@Component({
  selector: 'k-home',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, RouterLink, Icon, JobCardView, Avatar],
  template: `
    <section class="relative overflow-hidden bg-hero text-white">
      <div class="absolute inset-0 opacity-60" style="background: radial-gradient(60% 80% at 85% 10%, #7c3aed55, transparent 60%), radial-gradient(50% 70% at 10% 90%, #05966966, transparent 60%)"></div>
      <div class="relative mx-auto max-w-7xl px-4 py-20 lg:py-28 grid lg:grid-cols-[1.2fr_1fr] gap-12 items-center">
        <div>
          <span class="inline-flex items-center gap-2 rounded-full bg-white/10 px-3 py-1 text-xs font-semibold"><k-icon name="sparkles" [size]="14" /> Spring AI matching · explainable scores</span>
          <h1 class="mt-5 text-4xl sm:text-6xl font-bold leading-[1.05]">Work that fits <span class="text-emerald-300">you</span>,<br />explained.</h1>
          <p class="mt-5 text-lg text-white/70 max-w-xl">Kormova reads your resume, matches you semantically to every opening, tells you <em>why</em> it's a fit, and coaches you through the gaps.</p>
          <form class="mt-8 flex flex-col sm:flex-row gap-2 bg-white rounded-3xl sm:rounded-full p-2 text-ink shadow-2xl" role="search" (ngSubmit)="search()">
            <label class="flex items-center gap-2 flex-1 px-3"><k-icon name="search" class="text-muted" />
              <span class="sr-only">Keywords</span>
              <input class="w-full h-11 outline-none bg-transparent" placeholder="Title, skill or company" [(ngModel)]="q" name="q" data-testid="hero-q" /></label>
            <label class="flex items-center gap-2 flex-1 px-3 sm:border-l border-line"><k-icon name="pin" class="text-muted" />
              <span class="sr-only">Location</span>
              <input class="w-full h-11 outline-none bg-transparent" placeholder="City or remote" [(ngModel)]="location" name="location" /></label>
            <button class="btn btn-primary h-11 px-6" type="submit">Search jobs</button>
          </form>
          <div class="mt-5 flex flex-wrap gap-2 text-sm">
            @for (t of trending; track t) {
              <a [routerLink]="['/jobs']" [queryParams]="{ q: t }" class="rounded-full border border-white/20 px-3 py-1 text-white/80 hover:bg-white/10">{{ t }}</a>
            }
          </div>
        </div>
        <div class="hidden lg:block">
          <div class="rounded-3xl bg-white/5 border border-white/10 p-6 backdrop-blur space-y-4">
            <div class="flex items-center gap-3">
              <div class="size-14 rounded-full border-4 border-emerald-400 grid place-items-center font-display font-bold text-xl">92</div>
              <div><p class="font-semibold">Senior Backend Engineer</p><p class="text-sm text-white/60">Nimbus Labs · Remote</p></div>
            </div>
            <ul class="space-y-2 text-sm">
              <li class="flex gap-2"><k-icon name="check" class="text-emerald-300" [size]="16" /> 6 of 7 required skills: Java, Spring Boot, PostgreSQL…</li>
              <li class="flex gap-2"><k-icon name="check" class="text-emerald-300" [size]="16" /> 7 years experience fits the senior level</li>
              <li class="flex gap-2"><k-icon name="x" class="text-amber-300" [size]="16" /> Missing Kubernetes — a 3-week plan is ready</li>
            </ul>
            <div class="grid grid-cols-3 gap-2 text-center text-xs">
              @for (f of factors; track f.l) {
                <div class="rounded-xl bg-white/5 p-3"><p class="font-display text-lg font-bold">{{ f.v }}</p><p class="text-white/60">{{ f.l }}</p></div>
              }
            </div>
          </div>
        </div>
      </div>
    </section>

    @if (stats(); as s) {
      <section class="mx-auto max-w-7xl px-4 -mt-8 relative">
        <div class="card grid grid-cols-2 md:grid-cols-4 divide-x divide-line shadow-xl">
          @for (x of [{ v: s.openJobs, l: 'Open jobs' }, { v: s.companies, l: 'Companies' }, { v: s.candidates, l: 'Candidates' }, { v: s.hires, l: 'Hires made' }]; track x.l) {
            <div class="p-5 text-center"><p class="font-display text-3xl font-bold">{{ x.v }}</p><p class="text-xs text-muted font-semibold uppercase tracking-wider">{{ x.l }}</p></div>
          }
        </div>
      </section>
    }

    <section class="mx-auto max-w-7xl px-4 mt-16">
      <p class="eyebrow">Browse by category</p>
      <div class="mt-3 flex flex-wrap gap-2">
        @for (c of taxonomy()?.categories ?? []; track c.value) {
          <a [routerLink]="['/jobs']" [queryParams]="{ category: c.value }" class="chip h-10 px-4 text-sm">{{ c.label }} <span class="text-muted">{{ c.count }}</span></a>
        }
      </div>
    </section>

    <section class="mx-auto max-w-7xl px-4 mt-14">
      <div class="flex items-end justify-between">
        <div><p class="eyebrow">Featured</p><h2 class="text-2xl font-bold mt-1">{{ auth.role() === 'CANDIDATE' ? 'Picked for you, with your match score' : 'Featured openings' }}</h2></div>
        <a routerLink="/jobs" class="text-sm font-semibold text-accent inline-flex items-center gap-1">All jobs <k-icon name="arrow" [size]="16" /></a>
      </div>
      <div class="mt-6 grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
        @for (j of featured(); track j.id) {
          <k-job-card [job]="j" [canSave]="saver.enabled" (toggleSave)="toggle($event)" />
        } @empty {
          @for (i of [1, 2, 3]; track i) { <div class="skeleton h-56"></div> }
        }
      </div>
    </section>

    <section class="mx-auto max-w-7xl px-4 mt-20">
      <p class="eyebrow text-ai">Spring AI inside</p>
      <h2 class="text-2xl font-bold mt-1">A career copilot, not just a job board</h2>
      <div class="mt-6 grid sm:grid-cols-2 lg:grid-cols-4 gap-4">
        @for (f of aiFeatures; track f.title) {
          <div class="ai-card p-5">
            <span class="size-10 rounded-xl bg-ai text-white grid place-items-center"><k-icon [name]="f.icon" /></span>
            <h3 class="font-semibold mt-4">{{ f.title }}</h3>
            <p class="text-sm text-muted mt-1">{{ f.text }}</p>
          </div>
        }
      </div>
    </section>

    <section class="mx-auto max-w-7xl px-4 mt-20">
      <div class="flex items-end justify-between">
        <div><p class="eyebrow">Companies hiring</p><h2 class="text-2xl font-bold mt-1">Teams that answer applicants</h2></div>
        <a routerLink="/companies" class="text-sm font-semibold text-accent">All companies</a>
      </div>
      <div class="mt-6 grid sm:grid-cols-2 lg:grid-cols-4 gap-4">
        @for (c of companies(); track c.id) {
          <a [routerLink]="['/companies', c.slug]" class="card card-hover p-5 flex flex-col gap-3">
            <div class="flex items-center gap-3"><k-avatar [name]="c.name" [color]="c.brandColor" [square]="true" [size]="40" />
              <div><p class="font-semibold">{{ c.name }}</p><p class="text-xs text-muted">{{ c.industry }}</p></div></div>
            <p class="text-sm text-muted line-clamp-2">{{ c.tagline }}</p>
            <div class="mt-auto flex justify-between text-xs"><span class="font-semibold text-accent">{{ c.openJobs }} open jobs</span><span class="text-muted">{{ c.responsiveness }}</span></div>
          </a>
        }
      </div>
    </section>

    @if (!auth.isAuthenticated()) {
      <section class="mx-auto max-w-7xl px-4 mt-20">
        <div class="rounded-3xl bg-accent text-accent-ink p-10 grid md:grid-cols-[1fr_auto] gap-6 items-center">
          <div><h2 class="text-3xl font-bold">Hiring? Post a job with an AI writer and a bias checker.</h2>
            <p class="mt-2 opacity-80">Kanban applicant tracking, semantic talent recommendations and analytics included.</p></div>
          <div class="flex gap-2"><a routerLink="/register" [queryParams]="{ role: 'EMPLOYER' }" class="btn bg-white text-ink">Start hiring</a>
            <a routerLink="/login" class="btn border border-white/40">Try a demo</a></div>
        </div>
      </section>
    }
  `,
})
export class HomePage implements OnInit {
  private readonly api = inject(PublicApi);
  private readonly router = inject(Router);
  private readonly seo = inject(SeoService);
  protected readonly auth = inject(AuthService);
  protected readonly saver = inject(SaveJobService);
  protected readonly featured = signal<JobCard[]>([]);
  protected readonly companies = signal<CompanySummary[]>([]);
  protected readonly stats = signal<Stats | null>(null);
  protected readonly taxonomy = signal<Taxonomy | null>(null);
  protected q = '';
  protected location = '';
  protected readonly trending = ['Spring Boot', 'Angular', 'Remote', 'Data engineer', 'Product designer'];
  protected readonly factors = [
    { v: '95', l: 'Skills' },
    { v: '88', l: 'Semantic' },
    { v: '100', l: 'Work mode' },
  ];
  protected readonly aiFeatures = [
    { icon: 'file', title: 'Resume → profile', text: 'Upload a PDF; the LLM extracts skills, experience and education into your profile.' },
    { icon: 'target', title: 'Explainable matching', text: 'pgvector semantic similarity plus skill, level, salary and work-mode factors — with reasons.' },
    { icon: 'layers', title: 'Skill-gap plan', text: 'See which in-demand skills you lack for a role and get a week-by-week learning plan.' },
    { icon: 'mic', title: 'Mock interviews', text: 'Role-specific questions and STAR-method feedback on your answers.' },
  ];

  ngOnInit(): void {
    this.seo.set('', 'Find jobs with explainable AI matching, salary transparency and a resume-to-profile parser.');
    this.api.featured().subscribe((j) => this.featured.set(j));
    this.api.companies().subscribe((c) => this.companies.set(c.slice(0, 8)));
    this.api.stats().subscribe((s) => this.stats.set(s));
    this.api.taxonomy().subscribe((t) => this.taxonomy.set(t));
  }

  search(): void {
    void this.router.navigate(['/jobs'], { queryParams: { q: this.q || null, location: this.location || null } });
  }

  toggle(job: JobCard): void {
    this.saver.toggle(job).subscribe((updated) => this.featured.update((list) => list.map((j) => (j.id === updated.id ? updated : j))));
  }
}
