import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Subject, debounceTime } from 'rxjs';
import { AdminApi } from '../../core/api/admin.api';
import { Page, UserRow } from '../../core/api/models';
import { ToastService } from '../../core/state/toast.service';
import { AgoPipe, LabelPipe } from '../../shared/pipes';
import { Avatar } from '../../shared/ui';

@Component({
  selector: 'k-users',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, Avatar, AgoPipe, LabelPipe],
  template: `
    <h1 class="text-2xl font-bold">Users</h1>
    <div class="mt-4 flex flex-wrap gap-3">
      <input class="input w-72" placeholder="Search name or email" [(ngModel)]="q" (ngModelChange)="search$.next()" aria-label="Search users" />
      <select class="input w-44" [(ngModel)]="role" (ngModelChange)="load(0)" aria-label="Role"><option value="">All roles</option><option value="CANDIDATE">Candidates</option><option value="EMPLOYER">Employers</option><option value="ADMIN">Admins</option></select>
    </div>
    <div class="card mt-4 overflow-x-auto">
      <table class="table"><thead><tr><th>User</th><th>Role</th><th>Company</th><th>Joined</th><th>Last login</th><th>Active</th></tr></thead>
        <tbody>@for (r of page()?.content ?? []; track r.user.id) {
          <tr><td><div class="flex items-center gap-3"><k-avatar [name]="r.user.fullName" [color]="r.user.avatarColor" [size]="32" /><div><p class="font-semibold">{{ r.user.fullName }}</p><p class="text-xs text-muted">{{ r.user.email }}</p></div></div></td>
            <td><span class="badge" [attr.data-tone]="r.user.role === 'ADMIN' ? 'violet' : r.user.role === 'EMPLOYER' ? 'blue' : 'green'">{{ r.user.role | label }}</span></td>
            <td class="text-muted">{{ r.user.companyName ?? '—' }}</td><td class="text-muted">{{ r.createdAt | ago }}</td><td class="text-muted">{{ r.lastLoginAt ? (r.lastLoginAt | ago) : 'never' }}</td>
            <td><label class="inline-flex items-center gap-2"><input type="checkbox" class="accent-[var(--accent)] size-4" [checked]="r.active" (change)="toggle(r)" [disabled]="r.user.role === 'ADMIN'" [attr.aria-label]="(r.active ? 'Deactivate ' : 'Activate ') + r.user.fullName" /></label></td></tr>
        }</tbody></table>
    </div>
    @if ((page()?.totalPages ?? 0) > 1) {
      <div class="mt-4 flex justify-center gap-2 items-center">
        <button class="btn btn-ghost btn-sm" type="button" [disabled]="page()!.page === 0" (click)="load(page()!.page - 1)">Previous</button>
        <span class="text-sm text-muted">Page {{ page()!.page + 1 }} / {{ page()!.totalPages }}</span>
        <button class="btn btn-ghost btn-sm" type="button" [disabled]="page()!.page + 1 >= page()!.totalPages" (click)="load(page()!.page + 1)">Next</button>
      </div>
    }`,
})
export class UsersPage implements OnInit {
  private readonly api = inject(AdminApi);
  private readonly toasts = inject(ToastService);
  protected readonly page = signal<Page<UserRow> | null>(null);
  protected readonly search$ = new Subject<void>();
  protected q = '';
  protected role = '';

  ngOnInit(): void {
    this.search$.pipe(debounceTime(300)).subscribe(() => this.load(0));
    this.load(0);
  }

  load(page: number): void {
    this.api.users(this.role || undefined, this.q || undefined, page).subscribe((p) => this.page.set(p));
  }

  toggle(r: UserRow): void {
    this.api.setActive(r.user.id, !r.active).subscribe(() => (this.toasts.show(`${r.user.fullName} ${r.active ? 'deactivated' : 'activated'}`), this.load(this.page()?.page ?? 0)));
  }
}
