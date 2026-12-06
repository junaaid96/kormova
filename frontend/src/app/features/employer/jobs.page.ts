import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { EmployerApi, JobAction } from '../../core/api/employer.api';
import { EmployerJobRow } from '../../core/api/models';
import { ConfirmService } from '../../core/state/confirm.service';
import { ToastService } from '../../core/state/toast.service';
import { JOB_STATUS_TONE, WORK_MODE } from '../../shared/format';
import { Icon } from '../../shared/icon';
import { AgoPipe, LabelPipe } from '../../shared/pipes';
import { EmptyState } from '../../shared/ui';

@Component({
  selector: 'k-employer-jobs',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, Icon, AgoPipe, LabelPipe, EmptyState],
  template: `
    <div class="flex flex-wrap items-end justify-between gap-4">
      <div><h1 class="text-2xl font-bold">Jobs & pipelines</h1><p class="text-muted">Open a pipeline to move candidates through your kanban.</p></div>
      <a routerLink="/employer/jobs/new" class="btn btn-primary"><k-icon name="plus" [size]="16" /> Post a job</a>
    </div>
    <div class="mt-6 space-y-3">
      @for (j of jobs(); track j.id) {
        <article class="card p-5 flex flex-wrap items-center gap-4" data-testid="employer-job">
          <div class="flex-1 min-w-60">
            <div class="flex items-center gap-2"><a [routerLink]="['/employer/jobs', j.id, 'pipeline']" class="font-display font-semibold text-lg hover:text-accent">{{ j.title }}</a>
              <span class="badge" [attr.data-tone]="tone[j.status]">{{ j.status | label }}</span></div>
            <p class="text-sm text-muted">{{ j.location }} · {{ mode[j.workMode] }} · {{ j.publishedAt ? 'published ' : 'created ' }}{{ (j.publishedAt ?? j.createdAt) | ago }}@if (j.expiresAt) { · closes {{ j.expiresAt }} }</p>
            @if (j.moderationNote) { <p class="text-xs text-neg mt-1">Moderator: {{ j.moderationNote }}</p> }
          </div>
          <div class="flex gap-6 text-center">
            <div><p class="font-display text-xl font-bold">{{ j.applicants }}</p><p class="text-[11px] text-muted uppercase">applicants</p></div>
            <div><p class="font-display text-xl font-bold text-accent">{{ j.newApplicants }}</p><p class="text-[11px] text-muted uppercase">new</p></div>
            <div><p class="font-display text-xl font-bold">{{ j.views }}</p><p class="text-[11px] text-muted uppercase">views</p></div>
          </div>
          <div class="flex flex-wrap gap-1">
            <a [routerLink]="['/employer/jobs', j.id, 'pipeline']" class="btn btn-primary btn-sm"><k-icon name="kanban" [size]="14" /> Pipeline</a>
            <a [routerLink]="['/employer/jobs', j.id, 'edit']" class="btn btn-ghost btn-sm" aria-label="Edit"><k-icon name="edit" [size]="14" /></a>
            @if (j.status === 'DRAFT' || j.status === 'REJECTED') { <button type="button" class="btn btn-ghost btn-sm" (click)="act(j, 'submit')">Publish</button> }
            @if (j.status === 'PUBLISHED') { <button type="button" class="btn btn-ghost btn-sm" (click)="act(j, 'close')">Close</button> }
            @if (j.status === 'CLOSED') { <button type="button" class="btn btn-ghost btn-sm" (click)="act(j, 'reopen')">Reopen</button> }
            <button type="button" class="btn btn-ghost btn-sm" (click)="duplicate(j)" aria-label="Duplicate" title="Duplicate"><k-icon name="copy" [size]="14" /></button>
            <button type="button" class="btn btn-ghost btn-sm hover:!text-neg" (click)="remove(j)" aria-label="Delete" title="Delete"><k-icon name="trash" [size]="14" /></button>
          </div>
        </article>
      }
    </div>
    @if (loaded() && !jobs().length) { <k-empty icon="briefcase" title="No jobs yet" text="Post your first job — the AI writer drafts it in seconds."><a routerLink="/employer/jobs/new" class="btn btn-primary">Post a job</a></k-empty> }`,
})
export class EmployerJobsPage implements OnInit {
  private readonly api = inject(EmployerApi);
  private readonly router = inject(Router);
  private readonly toasts = inject(ToastService);
  private readonly confirm = inject(ConfirmService);
  protected readonly jobs = signal<EmployerJobRow[]>([]);
  protected readonly loaded = signal(false);
  protected readonly tone = JOB_STATUS_TONE;
  protected readonly mode = WORK_MODE;

  ngOnInit(): void {
    this.load();
  }

  act(j: EmployerJobRow, action: JobAction): void {
    this.api.jobAction(j.id, action).subscribe((v) => {
      this.toasts.show(v.status === 'PENDING_REVIEW' ? 'Submitted for moderation (company not verified yet)' : `Job ${v.status.toLowerCase().replace('_', ' ')}`);
      this.load();
    });
  }

  duplicate(j: EmployerJobRow): void {
    this.api.duplicate(j.id).subscribe((v) => {
      this.toasts.show('Duplicated as a draft');
      void this.router.navigate(['/employer/jobs', v.id, 'edit']);
    });
  }

  async remove(j: EmployerJobRow): Promise<void> {
    if (await this.confirm.ask('Delete job?', `“${j.title}” and its pipeline will be removed.`, { danger: true, confirmText: 'Delete' })) {
      this.api.deleteJob(j.id).subscribe(() => (this.toasts.show('Job deleted'), this.load()));
    }
  }

  private load(): void {
    this.api.jobs().subscribe((j) => (this.jobs.set(j), this.loaded.set(true)));
  }
}
