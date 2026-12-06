import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CandidateApi } from '../../core/api/candidate.api';
import { JobCard } from '../../core/api/models';
import { JobCardView } from '../../shared/job-card';
import { SaveJobService } from '../../shared/save-job.service';
import { EmptyState } from '../../shared/ui';

@Component({
  selector: 'k-saved',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, JobCardView, EmptyState],
  template: `
    <h1 class="text-2xl font-bold">Saved jobs</h1>
    <p class="text-muted">Your shortlist, with live match scores.</p>
    <div class="mt-6 grid md:grid-cols-2 gap-4">
      @for (j of jobs(); track j.id) { <k-job-card [job]="j" [canSave]="true" (toggleSave)="unsave($event)" /> }
    </div>
    @if (loaded() && !jobs().length) {
      <k-empty icon="bookmark" title="No saved jobs yet" text="Tap the bookmark on any job to keep it here."><a routerLink="/jobs" class="btn btn-primary">Browse jobs</a></k-empty>
    }`,
})
export class SavedPage implements OnInit {
  private readonly api = inject(CandidateApi);
  private readonly saver = inject(SaveJobService);
  protected readonly jobs = signal<JobCard[]>([]);
  protected readonly loaded = signal(false);

  ngOnInit(): void {
    this.api.saved().subscribe((j) => (this.jobs.set(j), this.loaded.set(true)));
  }

  unsave(job: JobCard): void {
    this.saver.toggle(job).subscribe(() => this.jobs.update((l) => l.filter((j) => j.id !== job.id)));
  }
}
