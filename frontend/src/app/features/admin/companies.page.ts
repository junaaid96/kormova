import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminApi } from '../../core/api/admin.api';
import { CompanyRow } from '../../core/api/models';
import { ToastService } from '../../core/state/toast.service';
import { Icon } from '../../shared/icon';
import { AgoPipe } from '../../shared/pipes';

@Component({
  selector: 'k-admin-companies',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, Icon, AgoPipe],
  template: `
    <h1 class="text-2xl font-bold">Companies</h1><p class="text-muted">Verified companies publish without moderation and get a trust badge.</p>
    <div class="card mt-6 overflow-x-auto">
      <table class="table"><thead><tr><th>Company</th><th>Industry</th><th>HQ</th><th class="text-right">Open jobs</th><th class="text-right">Team</th><th>Joined</th><th>Verified</th></tr></thead>
        <tbody>@for (c of rows(); track c.id) {
          <tr><td><a [routerLink]="['/companies', c.slug]" class="font-semibold hover:text-accent">{{ c.name }}</a></td><td class="text-muted">{{ c.industry }}</td><td class="text-muted">{{ c.headquarters }}</td>
            <td class="text-right tabular-nums">{{ c.openJobs }}</td><td class="text-right tabular-nums">{{ c.team }}</td><td class="text-muted">{{ c.createdAt | ago }}</td>
            <td><button type="button" class="btn btn-sm" [class]="c.verified ? 'btn-ghost text-accent' : 'btn-primary'" (click)="toggle(c)"><k-icon [name]="c.verified ? 'shield' : 'check'" [size]="14" /> {{ c.verified ? 'Verified' : 'Verify' }}</button></td></tr>
        }</tbody></table>
    </div>`,
})
export class AdminCompaniesPage implements OnInit {
  private readonly api = inject(AdminApi);
  private readonly toasts = inject(ToastService);
  protected readonly rows = signal<CompanyRow[]>([]);

  ngOnInit(): void {
    this.load();
  }

  toggle(c: CompanyRow): void {
    this.api.setVerified(c.id, !c.verified).subscribe(() => (this.toasts.show(`${c.name} ${c.verified ? 'unverified' : 'verified'}`), this.load()));
  }

  private load(): void {
    this.api.companies().subscribe((r) => this.rows.set(r));
  }
}
