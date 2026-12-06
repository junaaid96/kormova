import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { API } from '../core/api/http-utils';
import { InterviewStatus, InterviewView } from '../core/api/models';
import { AuthService } from '../core/auth/auth.service';
import { Icon } from './icon';
import { Avatar, EmptyState } from './ui';

/** Upcoming/past interviews grouped by day, with calendar (.ics) export; employers can complete/cancel. */
@Component({
  selector: 'k-interview-list',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, Icon, Avatar, EmptyState],
  template: `
    @for (g of groups(); track g.title) {
      <h2 class="text-sm font-bold uppercase tracking-wider text-muted mt-6 mb-3">{{ g.title }}</h2>
      <div class="space-y-3">
        @for (i of g.items; track i.id) {
          <article class="card p-4 flex flex-wrap items-center gap-4" [class.opacity-60]="i.status !== 'SCHEDULED'">
            <div class="w-16 text-center shrink-0">
              <p class="text-xs font-bold uppercase text-accent">{{ month(i.scheduledAt) }}</p>
              <p class="font-display text-2xl font-bold leading-none">{{ day(i.scheduledAt) }}</p>
              <p class="text-xs text-muted">{{ time(i.scheduledAt) }}</p>
            </div>
            <k-avatar [name]="employer() ? i.candidateName : i.companyName" [color]="i.brandColor" [square]="!employer()" />
            <div class="flex-1 min-w-0">
              <p class="font-semibold">{{ i.title }}</p>
              <p class="text-sm text-muted">{{ employer() ? i.candidateName : i.companyName }} · <a [routerLink]="['/jobs', i.jobSlug]" class="hover:text-accent">{{ i.jobTitle }}</a></p>
              <p class="text-xs text-muted mt-0.5 flex items-center gap-1"><k-icon [name]="i.mode === 'VIDEO' ? 'eye' : i.mode === 'PHONE' ? 'mic' : 'pin'" [size]="12" />{{ i.mode }} · {{ i.durationMinutes }} min @if (i.location) { · {{ i.location }} }</p>
            </div>
            <span class="badge" [attr.data-tone]="i.status === 'SCHEDULED' ? 'violet' : i.status === 'COMPLETED' ? 'green' : 'slate'">{{ i.status }}</span>
            <div class="flex gap-1">
              <a class="btn btn-ghost btn-sm" [href]="ics(i)" download><k-icon name="calendar" [size]="14" /> .ics</a>
              @if (employer() && i.status === 'SCHEDULED') {
                <button type="button" class="btn btn-ghost btn-sm" (click)="status.emit({ id: i.id, status: 'COMPLETED' })">Done</button>
                <button type="button" class="btn btn-ghost btn-sm hover:!text-neg" (click)="status.emit({ id: i.id, status: 'CANCELLED' })">Cancel</button>
              }
            </div>
          </article>
        }
      </div>
    }
    @if (!items().length) { <k-empty icon="calendar" title="No interviews scheduled" text="When an interview is booked it appears here with a calendar invite." /> }`,
})
export class InterviewList {
  private readonly auth = inject(AuthService);
  readonly items = input<InterviewView[]>([]);
  readonly employer = input(false);
  readonly status = output<{ id: number; status: InterviewStatus }>();
  protected readonly groups = computed(() => {
    const now = Date.now();
    const sorted = [...this.items()].sort((a, b) => a.scheduledAt.localeCompare(b.scheduledAt));
    const upcoming = sorted.filter((i) => new Date(i.scheduledAt).getTime() >= now && i.status === 'SCHEDULED');
    const past = sorted.filter((i) => !upcoming.includes(i)).reverse();
    return [
      { title: 'Upcoming', items: upcoming },
      { title: 'Past & closed', items: past },
    ].filter((g) => g.items.length);
  });

  protected ics(i: InterviewView): string {
    return `${API}/interviews/${i.id}.ics?access_token=${encodeURIComponent(this.auth.token() ?? '')}`;
  }
  protected month(iso: string): string {
    return new Date(iso).toLocaleString(undefined, { month: 'short' });
  }
  protected day(iso: string): string {
    return String(new Date(iso).getDate());
  }
  protected time(iso: string): string {
    return new Date(iso).toLocaleTimeString(undefined, { hour: '2-digit', minute: '2-digit' });
  }
}
