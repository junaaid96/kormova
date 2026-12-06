import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { JobCard } from '../core/api/models';
import { EMPLOYMENT, LEVEL, WORK_MODE } from './format';
import { Icon } from './icon';
import { AgoPipe, SalaryPipe } from './pipes';
import { Avatar, MatchRing } from './ui';

@Component({
  selector: 'k-job-card',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, Icon, Avatar, MatchRing, SalaryPipe, AgoPipe],
  template: `
    @let j = job();
    <article class="card card-hover p-5 h-full flex flex-col gap-3 relative" data-testid="job-card">
      <div class="flex items-start gap-3">
        <k-avatar [name]="j.company.name" [color]="j.company.brandColor" [size]="44" [square]="true" />
        <div class="min-w-0 flex-1">
          <h3 class="font-display font-semibold leading-snug">
            <a [routerLink]="['/jobs', j.slug]" class="hover:text-accent after:absolute after:inset-0">{{ j.title }}</a>
          </h3>
          <p class="text-sm text-muted flex items-center gap-1">
            {{ j.company.name }}
            @if (j.company.verified) { <k-icon name="shield" [size]="13" class="text-accent" title="Verified company" /> }
          </p>
        </div>
        @if (j.matchScore !== null && j.matchScore !== undefined) {
          <k-match-ring [score]="j.matchScore" [size]="42" title="Your match" />
        }
      </div>
      <div class="flex flex-wrap gap-x-4 gap-y-1 text-xs text-muted">
        <span class="inline-flex items-center gap-1"><k-icon name="pin" [size]="13" />{{ j.location }}</span>
        <span class="inline-flex items-center gap-1"><k-icon name="globe" [size]="13" />{{ mode[j.workMode] }}</span>
        <span class="inline-flex items-center gap-1"><k-icon name="briefcase" [size]="13" />{{ employment[j.employmentType] }} · {{ level[j.level] }}</span>
      </div>
      @if (!compact()) { <p class="text-sm text-muted line-clamp-2">{{ j.summary }}</p> }
      <div class="flex flex-wrap gap-1.5">
        @for (s of j.skills.slice(0, 4); track s) { <span class="skill">{{ s }}</span> }
      </div>
      <div class="mt-auto pt-2 flex items-center justify-between gap-2">
        <span class="font-semibold text-sm">{{ j.salaryMin | salary: j.salaryMax : j.currency }}</span>
        <div class="flex items-center gap-2 relative z-10">
          @if (j.applied) { <span class="badge" data-tone="green"><k-icon name="check" [size]="12" /> Applied</span> }
          @if (j.featured) { <span class="badge" data-tone="amber">Featured</span> }
          <span class="text-xs text-muted">{{ j.publishedAt | ago }}</span>
          @if (canSave()) {
            <button type="button" class="btn-icon size-8" [class.text-accent]="j.saved" (click)="toggleSave.emit(j)"
              [attr.aria-pressed]="j.saved" [attr.aria-label]="j.saved ? 'Remove from saved jobs' : 'Save job'">
              <k-icon name="bookmark" [size]="16" />
            </button>
          }
        </div>
      </div>
    </article>`,
})
export class JobCardView {
  readonly job = input.required<JobCard>();
  readonly compact = input(false);
  readonly canSave = input(false);
  readonly toggleSave = output<JobCard>();
  protected readonly mode = WORK_MODE;
  protected readonly employment = EMPLOYMENT;
  protected readonly level = LEVEL;
}
