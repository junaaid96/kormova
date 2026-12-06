import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CandidateApi } from '../../core/api/candidate.api';
import { AlertForm, AlertView } from '../../core/api/models';
import { ConfirmService } from '../../core/state/confirm.service';
import { ToastService } from '../../core/state/toast.service';
import { CATEGORY, LEVEL, WORK_MODE } from '../../shared/format';
import { Icon } from '../../shared/icon';
import { AgoPipe } from '../../shared/pipes';
import { EmptyState, Modal } from '../../shared/ui';

@Component({
  selector: 'k-alerts',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, RouterLink, Icon, AgoPipe, EmptyState, Modal],
  template: `
    <div class="flex items-end justify-between gap-4">
      <div><h1 class="text-2xl font-bold">Job alerts</h1><p class="text-muted">Get a live notification the moment a matching job is published.</p></div>
      <button type="button" class="btn btn-primary" (click)="edit(null)"><k-icon name="plus" [size]="16" /> New alert</button>
    </div>
    <div class="mt-6 grid md:grid-cols-2 gap-4">
      @for (a of alerts(); track a.id) {
        <article class="card p-5">
          <div class="flex items-start justify-between gap-3">
            <div><h2 class="font-display font-semibold">{{ a.name }}</h2>
              <p class="text-xs text-muted mt-1">{{ describe(a) }}</p></div>
            <label class="inline-flex items-center gap-2 text-xs font-semibold"><input type="checkbox" class="accent-[var(--accent)]" [checked]="a.active" (change)="toggle(a)" /> Active</label>
          </div>
          <div class="mt-4 flex items-center justify-between text-sm">
            <a routerLink="/jobs" [queryParams]="query(a)" class="text-accent font-semibold">{{ a.currentMatches }} jobs match now</a>
            <span class="text-xs text-muted">{{ a.matchCount }} notified @if (a.lastMatchedAt) { · last {{ a.lastMatchedAt | ago }} }</span>
          </div>
          <div class="mt-3 flex gap-2"><button type="button" class="btn btn-ghost btn-sm" (click)="edit(a)">Edit</button>
            <button type="button" class="btn btn-ghost btn-sm hover:!text-neg" (click)="remove(a)">Delete</button></div>
        </article>
      }
    </div>
    @if (loaded() && !alerts().length) { <k-empty icon="bell" title="No alerts yet" text="Create one here, or from any search with “Alert me”." /> }

    @if (form(); as f) {
      <k-modal [title]="editingId() ? 'Edit alert' : 'New alert'" (closed)="form.set(null)">
        <form class="grid grid-cols-2 gap-4" (ngSubmit)="save(f)">
          <div class="col-span-2"><label class="label" for="aname">Name</label><input id="aname" class="input" [(ngModel)]="f.name" name="name" required /></div>
          <div class="col-span-2"><label class="label" for="akw">Keywords</label><input id="akw" class="input" [(ngModel)]="f.keywords" name="keywords" placeholder="e.g. spring boot, kafka" /></div>
          <div><label class="label" for="acat">Category</label><select id="acat" class="input" [(ngModel)]="f.category" name="category"><option [ngValue]="null">Any</option>@for (c of categories; track c[0]) { <option [value]="c[0]">{{ c[1] }}</option> }</select></div>
          <div><label class="label" for="amode">Work mode</label><select id="amode" class="input" [(ngModel)]="f.workMode" name="workMode"><option [ngValue]="null">Any</option>@for (c of modes; track c[0]) { <option [value]="c[0]">{{ c[1] }}</option> }</select></div>
          <div><label class="label" for="alevel">Level</label><select id="alevel" class="input" [(ngModel)]="f.experienceLevel" name="level"><option [ngValue]="null">Any</option>@for (c of levels; track c[0]) { <option [value]="c[0]">{{ c[1] }}</option> }</select></div>
          <div><label class="label" for="asal">Min salary (USD / month)</label><input id="asal" type="number" class="input" [(ngModel)]="f.minSalary" name="minSalary" /></div>
          <div class="col-span-2"><label class="label" for="aloc">Location</label><input id="aloc" class="input" [(ngModel)]="f.location" name="location" /></div>
          <div class="col-span-2 flex justify-end gap-2"><button type="button" class="btn btn-ghost" (click)="form.set(null)">Cancel</button><button class="btn btn-primary" type="submit">Save alert</button></div>
        </form>
      </k-modal>
    }`,
})
export class AlertsPage implements OnInit {
  private readonly api = inject(CandidateApi);
  private readonly toasts = inject(ToastService);
  private readonly confirm = inject(ConfirmService);
  protected readonly alerts = signal<AlertView[]>([]);
  protected readonly loaded = signal(false);
  protected readonly form = signal<AlertForm | null>(null);
  protected readonly editingId = signal<number | null>(null);
  protected readonly categories = Object.entries(CATEGORY);
  protected readonly modes = Object.entries(WORK_MODE);
  protected readonly levels = Object.entries(LEVEL);

  ngOnInit(): void {
    this.load();
  }

  describe(a: AlertView): string {
    return [a.keywords, a.category && CATEGORY[a.category], a.workMode && WORK_MODE[a.workMode], a.experienceLevel && LEVEL[a.experienceLevel], a.location, a.minSalary && `${a.minSalary / 1000}k+`]
      .filter(Boolean)
      .join(' · ') || 'All new jobs';
  }

  query(a: AlertView) {
    return { q: a.keywords || null, category: a.category, mode: a.workMode, level: a.experienceLevel, location: a.location || null, minSalary: a.minSalary };
  }

  edit(a: AlertView | null): void {
    this.editingId.set(a?.id ?? null);
    this.form.set(a ? { ...a } : { name: '', keywords: '', category: null, workMode: null, experienceLevel: null, location: '', minSalary: null, active: true });
  }

  save(f: AlertForm): void {
    const id = this.editingId();
    (id ? this.api.updateAlert(id, f) : this.api.createAlert(f)).subscribe(() => {
      this.form.set(null);
      this.toasts.show('Alert saved');
      this.load();
    });
  }

  toggle(a: AlertView): void {
    this.api.updateAlert(a.id, { ...a, active: !a.active }).subscribe(() => this.load());
  }

  async remove(a: AlertView): Promise<void> {
    if (await this.confirm.ask('Delete alert?', `“${a.name}” will stop notifying you.`, { danger: true, confirmText: 'Delete' })) this.api.deleteAlert(a.id).subscribe(() => this.load());
  }

  private load(): void {
    this.api.alerts().subscribe((a) => (this.alerts.set(a), this.loaded.set(true)));
  }
}
