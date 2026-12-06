import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { EmployerApi } from '../../core/api/employer.api';
import { CompanyDetail, CompanyForm } from '../../core/api/models';
import { ToastService } from '../../core/state/toast.service';
import { Icon } from '../../shared/icon';
import { TagInput } from '../../shared/tag-input';
import { Avatar } from '../../shared/ui';

@Component({
  selector: 'k-company-profile',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, RouterLink, Icon, TagInput, Avatar],
  template: `
    @if (company(); as c) {
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div class="flex items-center gap-4"><k-avatar [name]="form.name" [color]="form.brandColor" [size]="56" [square]="true" />
          <div><h1 class="text-2xl font-bold">Company profile</h1>
            <p class="text-sm">@if (c.verified) { <span class="badge" data-tone="green"><k-icon name="shield" [size]="12" /> Verified — jobs publish instantly</span> } @else { <span class="badge" data-tone="amber">Unverified — jobs are moderated</span> }</p></div></div>
        <a [routerLink]="['/companies', c.slug]" class="btn btn-ghost"><k-icon name="eye" [size]="16" /> View public page</a>
      </div>
      <form class="mt-6 card p-6 grid md:grid-cols-2 gap-4" (ngSubmit)="save()">
        <div><label class="label" for="cname">Name</label><input id="cname" class="input" [(ngModel)]="form.name" name="name" required /></div>
        <div><label class="label" for="tagline">Tagline</label><input id="tagline" class="input" [(ngModel)]="form.tagline" name="tagline" /></div>
        <div class="md:col-span-2"><label class="label" for="desc">About</label><textarea id="desc" class="input" rows="6" [(ngModel)]="form.description" name="description"></textarea></div>
        <div><label class="label" for="industry">Industry</label><input id="industry" class="input" [(ngModel)]="form.industry" name="industry" /></div>
        <div><label class="label" for="size">Size</label><select id="size" class="input" [(ngModel)]="form.sizeRange" name="size">@for (s of sizes; track s) { <option [value]="s">{{ s }}</option> }</select></div>
        <div><label class="label" for="hq">Headquarters</label><input id="hq" class="input" [(ngModel)]="form.headquarters" name="hq" /></div>
        <div><label class="label" for="web">Website</label><input id="web" class="input" type="url" [(ngModel)]="form.website" name="website" /></div>
        <div><label class="label" for="founded">Founded</label><input id="founded" class="input" type="number" [(ngModel)]="form.foundedYear" name="founded" /></div>
        <div><label class="label" for="brand">Brand colour</label><div class="flex gap-2"><input id="brand" type="color" class="h-10 w-14 rounded-lg border border-line" [(ngModel)]="form.brandColor" name="brand" /><input class="input" [(ngModel)]="form.brandColor" name="brandText" aria-label="Brand colour hex" /></div></div>
        <div class="md:col-span-2"><label class="label" for="perks">Perks</label><k-tag-input [(tags)]="form.perks" inputId="perks" placeholder="e.g. Remote-first, Learning budget" /></div>
        <div class="md:col-span-2 flex justify-end"><button class="btn btn-primary" type="submit" [disabled]="saving()">{{ saving() ? 'Saving…' : 'Save company' }}</button></div>
      </form>
    } @else { <div class="skeleton h-96"></div> }`,
})
export class CompanyProfilePage implements OnInit {
  private readonly api = inject(EmployerApi);
  private readonly toasts = inject(ToastService);
  protected readonly company = signal<CompanyDetail | null>(null);
  protected readonly saving = signal(false);
  protected readonly sizes = ['1-10', '11-50', '51-200', '201-500', '501-1000', '1000+'];
  protected form: CompanyForm = { name: '', tagline: '', description: '', industry: '', sizeRange: '11-50', website: '', headquarters: '', brandColor: '#059669', perks: [] };

  ngOnInit(): void {
    this.api.company().subscribe((c) => this.set(c));
  }

  save(): void {
    this.saving.set(true);
    this.api.saveCompany(this.form).subscribe({ next: (c) => (this.set(c), this.saving.set(false), this.toasts.show('Company saved')), error: () => this.saving.set(false) });
  }

  private set(c: CompanyDetail): void {
    const { id: _i, slug: _s, verified: _v, openJobs: _o, responsiveness: _r, hires: _h, ...form } = c;
    this.form = { ...form, perks: [...form.perks] };
    this.company.set(c);
  }
}
