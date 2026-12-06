import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminApi } from '../../core/api/admin.api';
import { ReportRow } from '../../core/api/models';
import { ToastService } from '../../core/state/toast.service';
import { AgoPipe, LabelPipe } from '../../shared/pipes';
import { EmptyState } from '../../shared/ui';

@Component({
  selector: 'k-reports',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, AgoPipe, LabelPipe, EmptyState],
  template: `
    <h1 class="text-2xl font-bold">Reports</h1><p class="text-muted">Jobs flagged by users as scams, discriminatory or misleading.</p>
    @if (rows().length) {
      <div class="card mt-6 overflow-x-auto">
        <table class="table"><thead><tr><th>Job</th><th>Reason</th><th>Reported</th><th>Job status</th><th></th></tr></thead>
          <tbody>@for (r of rows(); track r.id) {
            <tr><td><a [routerLink]="['/jobs', r.jobSlug]" class="font-semibold hover:text-accent">{{ r.jobTitle }}</a><p class="text-xs text-muted">{{ r.companyName }}</p></td>
              <td><span class="badge" data-tone="red">{{ r.reason | label }}</span>@if (r.details) { <p class="text-xs text-muted mt-1 max-w-sm">{{ r.details }}</p> }</td>
              <td class="text-muted">{{ r.createdAt | ago }}</td><td>{{ r.jobStatus | label }}</td>
              <td class="whitespace-nowrap text-right"><button type="button" class="btn btn-ghost btn-sm" (click)="resolve(r, false)">Dismiss</button>
                <button type="button" class="btn btn-danger btn-sm ml-1" (click)="resolve(r, true)">Close job</button></td></tr>
          }</tbody></table>
      </div>
    } @else if (loaded()) { <div class="mt-6"><k-empty icon="flag" title="No open reports" /></div> }`,
})
export class ReportsPage implements OnInit {
  private readonly api = inject(AdminApi);
  private readonly toasts = inject(ToastService);
  protected readonly rows = signal<ReportRow[]>([]);
  protected readonly loaded = signal(false);

  ngOnInit(): void {
    this.load();
  }

  resolve(r: ReportRow, closeJob: boolean): void {
    this.api.resolveReport(r.id, closeJob).subscribe(() => (this.toasts.show(closeJob ? 'Job closed and report resolved' : 'Report dismissed'), this.load()));
  }

  private load(): void {
    this.api.reports().subscribe((r) => (this.rows.set(r), this.loaded.set(true)));
  }
}
