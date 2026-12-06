import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminApi } from '../../core/api/admin.api';
import { PendingJob } from '../../core/api/models';
import { ConfirmService } from '../../core/state/confirm.service';
import { ToastService } from '../../core/state/toast.service';
import { Icon } from '../../shared/icon';
import { AgoPipe } from '../../shared/pipes';
import { EmptyState } from '../../shared/ui';

@Component({
  selector: 'k-moderation',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, Icon, AgoPipe, EmptyState],
  template: `
    <h1 class="text-2xl font-bold">Job moderation</h1>
    <p class="text-muted">Jobs from unverified companies wait here. The inclusivity checker pre-screens each one.</p>
    <div class="mt-6 space-y-4">
      @for (j of jobs(); track j.id) {
        <article class="card p-5" data-testid="pending-job">
          <div class="flex flex-wrap items-start gap-4">
            <div class="flex-1 min-w-64">
              <a [routerLink]="['/jobs', j.slug]" class="font-display font-semibold text-lg hover:text-accent">{{ j.title }}</a>
              <p class="text-sm text-muted">{{ j.companyName }} @if (!j.companyVerified) { <span class="badge" data-tone="amber">unverified</span> } · {{ j.location }} · by {{ j.postedBy }} · {{ j.createdAt | ago }}</p>
              <p class="text-sm mt-2">{{ j.summary }}</p>
            </div>
            <div class="text-center"><p class="font-display text-3xl font-bold" [class]="j.inclusivityScore >= 85 ? 'text-accent' : j.inclusivityScore >= 65 ? 'text-warn' : 'text-neg'">{{ j.inclusivityScore }}</p><p class="text-[11px] text-muted uppercase">{{ j.inclusivityLabel }}</p></div>
          </div>
          <div class="mt-3 flex flex-wrap gap-1.5">
            @if (!j.salaryPublished) { <span class="badge" data-tone="amber">No salary</span> }
            @for (f of j.flags; track f) { <span class="badge" data-tone="red">{{ f }}</span> }
          </div>
          <div class="mt-4 flex gap-2">
            <button type="button" class="btn btn-primary btn-sm" (click)="approve(j)" data-testid="approve"><k-icon name="check" [size]="14" /> Approve</button>
            <button type="button" class="btn btn-ghost btn-sm hover:!text-neg" (click)="reject(j)"><k-icon name="x" [size]="14" /> Reject with note</button>
          </div>
        </article>
      }
    </div>
    @if (loaded() && !jobs().length) { <k-empty icon="shield" title="Queue is clear" text="New jobs from unverified companies will appear here." /> }`,
})
export class ModerationPage implements OnInit {
  private readonly api = inject(AdminApi);
  private readonly toasts = inject(ToastService);
  private readonly confirm = inject(ConfirmService);
  protected readonly jobs = signal<PendingJob[]>([]);
  protected readonly loaded = signal(false);

  ngOnInit(): void {
    this.load();
  }

  approve(j: PendingJob): void {
    this.api.approve(j.id).subscribe(() => (this.toasts.show(`“${j.title}” is live`), this.load()));
  }

  async reject(j: PendingJob): Promise<void> {
    const note = await this.confirm.prompt('Reject job', `Tell ${j.companyName} what to fix before resubmitting.`, 'Note to employer', 'Reject');
    if (note) this.api.reject(j.id, note).subscribe(() => (this.toasts.show('Rejected — employer notified'), this.load()));
  }

  private load(): void {
    this.api.pendingJobs().subscribe((j) => (this.jobs.set(j), this.loaded.set(true)));
  }
}
