import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AiApi } from '../../core/api/ai.api';
import { CandidateApi } from '../../core/api/candidate.api';
import { ParsedResume, ProfileForm, ProfileView, ResumeView } from '../../core/api/models';
import { AuthService } from '../../core/auth/auth.service';
import { ConfirmService } from '../../core/state/confirm.service';
import { ToastService } from '../../core/state/toast.service';
import { Icon } from '../../shared/icon';
import { AgoPipe } from '../../shared/pipes';
import { TagInput } from '../../shared/tag-input';
import { Modal, SourceBadge } from '../../shared/ui';

@Component({
  selector: 'k-profile',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, Icon, TagInput, AgoPipe, Modal, SourceBadge],
  template: `
    <div class="flex flex-wrap items-end justify-between gap-4">
      <div><h1 class="text-2xl font-bold">Profile & resume</h1><p class="text-muted">A complete profile sharpens your match scores.</p></div>
      @if (profile(); as p) { <span class="badge" data-tone="green">{{ p.completeness.percent }}% complete</span> }
    </div>

    <section class="ai-card p-6 mt-6">
      <div class="flex flex-wrap items-center justify-between gap-4">
        <div><h2 class="font-bold flex items-center gap-2"><k-icon name="sparkles" class="text-ai" /> Resumes · AI parsing</h2>
          <p class="text-sm text-muted">Upload a PDF, DOCX or TXT (max 5 MB). Parse it to auto-fill your profile — you review before anything is saved.</p></div>
        <label class="btn btn-ai cursor-pointer"><k-icon name="upload" [size]="16" /> {{ uploading() ? 'Uploading…' : 'Upload resume' }}
          <input type="file" class="sr-only" accept=".pdf,.docx,.txt,application/pdf,text/plain" (change)="upload($event)" data-testid="resume-input" /></label>
      </div>
      <ul class="mt-4 grid md:grid-cols-2 gap-3">
        @for (r of profile()?.resumes ?? []; track r.id) {
          <li class="card p-4 flex items-center gap-3">
            <k-icon name="file" class="text-muted" />
            <div class="flex-1 min-w-0"><p class="text-sm font-semibold truncate">{{ r.fileName }}</p><p class="text-xs text-muted">{{ (r.sizeBytes / 1024).toFixed(0) }} KB · {{ r.uploadedAt | ago }} · {{ r.textLength }} chars read</p></div>
            @if (r.isDefault) { <span class="badge" data-tone="green">Default</span> } @else { <button type="button" class="btn-icon size-8" title="Make default" (click)="makeDefault(r)" aria-label="Make default"><k-icon name="star" [size]="15" /></button> }
            <button type="button" class="btn btn-ai btn-sm" (click)="parse(r)" [disabled]="parsing()" data-testid="parse-resume">{{ parsing() ? 'Parsing…' : 'Parse' }}</button>
            <button type="button" class="btn-icon size-8" (click)="download(r)" aria-label="Download"><k-icon name="eye" [size]="15" /></button>
            <button type="button" class="btn-icon size-8 hover:!text-neg" (click)="remove(r)" aria-label="Delete resume"><k-icon name="trash" [size]="15" /></button>
          </li>
        } @empty { <li class="text-sm text-muted">No resume uploaded yet.</li> }
      </ul>
    </section>

    @if (form) {
      <form class="mt-6 space-y-6" (ngSubmit)="save()">
        <section class="card p-6 grid md:grid-cols-2 gap-4">
          <h2 class="md:col-span-2 font-bold">Basics</h2>
          <div><label class="label" for="fullName">Full name</label><input id="fullName" class="input" [(ngModel)]="form.fullName" name="fullName" required /></div>
          <div><label class="label" for="headline">Headline</label><input id="headline" class="input" [(ngModel)]="form.headline" name="headline" placeholder="e.g. Backend engineer · Java & Kafka" /></div>
          <div><label class="label" for="location">Location</label><input id="location" class="input" [(ngModel)]="form.location" name="location" /></div>
          <div><label class="label" for="phone">Phone</label><input id="phone" class="input" [(ngModel)]="form.phone" name="phone" /></div>
          <div class="md:col-span-2"><label class="label" for="summary">Summary</label><textarea id="summary" class="input" rows="4" [(ngModel)]="form.summary" name="summary"></textarea></div>
          <div class="md:col-span-2"><label class="label" for="skills">Skills</label><k-tag-input [(tags)]="form.skills" inputId="skills" /></div>
        </section>
        <section class="card p-6 grid md:grid-cols-3 gap-4">
          <h2 class="md:col-span-3 font-bold">What you're looking for</h2>
          <div><label class="label" for="desiredTitle">Desired title</label><input id="desiredTitle" class="input" [(ngModel)]="form.desiredTitle" name="desiredTitle" /></div>
          <div><label class="label" for="years">Years of experience</label><input id="years" type="number" min="0" max="60" class="input" [(ngModel)]="form.yearsExperience" name="years" /></div>
          <div><label class="label" for="salary">Desired salary (USD / month)</label><input id="salary" type="number" min="0" class="input" [(ngModel)]="form.desiredSalary" name="salary" /></div>
          <div><label class="label" for="mode">Preferred work mode</label>
            <select id="mode" class="input" [(ngModel)]="form.preferredWorkMode" name="mode"><option [ngValue]="null">No preference</option><option value="REMOTE">Remote</option><option value="HYBRID">Hybrid</option><option value="ONSITE">On-site</option></select></div>
          <label class="flex items-center gap-2 text-sm font-semibold md:col-span-2 mt-6"><input type="checkbox" class="size-4 accent-[var(--accent)]" [(ngModel)]="form.openToWork" name="open" /> Open to work — let employers find me in talent recommendations</label>
          <div><label class="label" for="linkedin">LinkedIn</label><input id="linkedin" class="input" [(ngModel)]="form.linkedinUrl" name="linkedin" /></div>
          <div><label class="label" for="github">GitHub</label><input id="github" class="input" [(ngModel)]="form.githubUrl" name="github" /></div>
          <div><label class="label" for="portfolio">Portfolio</label><input id="portfolio" class="input" [(ngModel)]="form.portfolioUrl" name="portfolio" /></div>
        </section>
        <section class="card p-6">
          <div class="flex items-center justify-between"><h2 class="font-bold">Experience</h2><button type="button" class="btn btn-ghost btn-sm" (click)="addExperience()"><k-icon name="plus" [size]="14" /> Add</button></div>
          @for (e of form.experiences; track $index; let i = $index) {
            <div class="mt-4 grid md:grid-cols-4 gap-3 border-t border-line pt-4">
              <input class="input" [(ngModel)]="e.title" [name]="'et' + i" placeholder="Title" aria-label="Job title" required />
              <input class="input" [(ngModel)]="e.company" [name]="'ec' + i" placeholder="Company" aria-label="Company" required />
              <input class="input" type="date" [(ngModel)]="e.startDate" [name]="'es' + i" aria-label="Start date" />
              <div class="flex gap-2"><input class="input" type="date" [(ngModel)]="e.endDate" [name]="'ee' + i" [disabled]="e.current" aria-label="End date" />
                <button type="button" class="btn-icon" (click)="form.experiences.splice(i, 1)" aria-label="Remove experience"><k-icon name="trash" [size]="15" /></button></div>
              <label class="text-xs flex items-center gap-2"><input type="checkbox" [(ngModel)]="e.current" [name]="'ecur' + i" /> Current role</label>
              <textarea class="input md:col-span-3" rows="2" [(ngModel)]="e.description" [name]="'ed' + i" placeholder="Impact, in a sentence or two" aria-label="Description"></textarea>
            </div>
          }
        </section>
        <section class="card p-6">
          <div class="flex items-center justify-between"><h2 class="font-bold">Education</h2><button type="button" class="btn btn-ghost btn-sm" (click)="addEducation()"><k-icon name="plus" [size]="14" /> Add</button></div>
          @for (e of form.educations; track $index; let i = $index) {
            <div class="mt-4 grid md:grid-cols-5 gap-3 border-t border-line pt-4">
              <input class="input md:col-span-2" [(ngModel)]="e.school" [name]="'ss' + i" placeholder="School" aria-label="School" required />
              <input class="input" [(ngModel)]="e.degree" [name]="'sd' + i" placeholder="Degree" aria-label="Degree" />
              <input class="input" [(ngModel)]="e.field" [name]="'sf' + i" placeholder="Field" aria-label="Field" />
              <div class="flex gap-2"><input class="input" type="number" [(ngModel)]="e.endYear" [name]="'sy' + i" placeholder="Year" aria-label="Graduation year" />
                <button type="button" class="btn-icon" (click)="form.educations.splice(i, 1)" aria-label="Remove education"><k-icon name="trash" [size]="15" /></button></div>
            </div>
          }
        </section>
        <div class="sticky bottom-4 flex justify-end"><button class="btn btn-primary shadow-xl" type="submit" [disabled]="saving()" data-testid="save-profile">{{ saving() ? 'Saving…' : 'Save profile' }}</button></div>
      </form>
    }

    @if (parsed(); as r) {
      <k-modal title="Review what we extracted" [wide]="true" (closed)="parsed.set(null)">
        <div class="flex items-center gap-2 mb-4"><k-source [source]="r.source" />
          @for (n of r.notes; track n) { <span class="text-xs text-muted">{{ n }}</span> }</div>
        <dl class="grid md:grid-cols-2 gap-4 text-sm">
          <div><dt class="label">Name</dt><dd>{{ r.fullName || '—' }}</dd></div>
          <div><dt class="label">Headline</dt><dd>{{ r.headline || '—' }}</dd></div>
          <div><dt class="label">Location</dt><dd>{{ r.location || '—' }}</dd></div>
          <div><dt class="label">Experience</dt><dd>{{ r.yearsExperience ?? '—' }} years</dd></div>
          <div class="md:col-span-2"><dt class="label">Summary</dt><dd class="text-muted">{{ r.summary || '—' }}</dd></div>
          <div class="md:col-span-2"><dt class="label">Skills ({{ r.skills.length }})</dt><dd class="flex flex-wrap gap-1.5">@for (s of r.skills; track s) { <span class="skill">{{ s }}</span> }</dd></div>
          <div><dt class="label">Roles</dt><dd><ul class="space-y-1">@for (e of r.experiences; track $index) { <li><b>{{ e.title }}</b> · {{ e.company }}</li> }</ul></dd></div>
          <div><dt class="label">Education</dt><dd><ul class="space-y-1">@for (e of r.educations; track $index) { <li>{{ e.degree }} {{ e.field }} · {{ e.school }}</li> }</ul></dd></div>
        </dl>
        <div class="mt-6 flex justify-end gap-2">
          <button type="button" class="btn btn-ghost" (click)="parsed.set(null)">Discard</button>
          <button type="button" class="btn btn-primary" (click)="applyParsed(r)" data-testid="apply-parsed">Apply to profile</button>
        </div>
      </k-modal>
    }`,
})
export class ProfilePage implements OnInit {
  private readonly api = inject(CandidateApi);
  private readonly ai = inject(AiApi);
  private readonly auth = inject(AuthService);
  private readonly toasts = inject(ToastService);
  private readonly confirm = inject(ConfirmService);
  protected readonly profile = signal<ProfileView | null>(null);
  protected readonly parsed = signal<ParsedResume | null>(null);
  protected readonly uploading = signal(false);
  protected readonly parsing = signal(false);
  protected readonly saving = signal(false);
  protected form: ProfileForm | null = null;

  ngOnInit(): void {
    this.api.profile().subscribe((p) => this.setProfile(p));
  }

  upload(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    this.uploading.set(true);
    this.api.uploadResume(file).subscribe({
      next: (r) => {
        input.value = '';
        this.uploading.set(false);
        this.toasts.show('Resume uploaded — parsing it now…');
        this.reload();
        this.parse(r);
      },
      error: () => this.uploading.set(false),
    });
  }

  parse(r: ResumeView): void {
    this.parsing.set(true);
    this.ai.parseResume(r.id).subscribe({ next: (p) => (this.parsed.set(p), this.parsing.set(false)), error: () => this.parsing.set(false) });
  }

  applyParsed(r: ParsedResume): void {
    if (!this.form) return;
    const f = this.form;
    f.fullName = r.fullName || f.fullName;
    f.headline = r.headline || f.headline;
    f.location = r.location || f.location;
    f.phone = r.phone || f.phone;
    f.summary = r.summary || f.summary;
    f.yearsExperience = r.yearsExperience ?? f.yearsExperience;
    f.skills = Array.from(new Set([...f.skills, ...r.skills]));
    if (r.experiences.length) {
      f.experiences = r.experiences.map((e) => ({ title: e.title, company: e.company, startDate: isoDate(e.start), endDate: isoDate(e.end), current: e.current, description: e.description }));
    }
    if (r.educations.length) f.educations = r.educations.map((e) => ({ ...e }));
    for (const link of r.links) {
      if (link.includes('linkedin')) f.linkedinUrl = link;
      else if (link.includes('github')) f.githubUrl = link;
      else f.portfolioUrl ||= link;
    }
    this.parsed.set(null);
    this.save('Profile updated from your resume');
  }

  save(message = 'Profile saved'): void {
    if (!this.form) return;
    this.saving.set(true);
    this.api.saveProfile(this.form).subscribe({
      next: (p) => {
        this.setProfile(p);
        this.saving.set(false);
        this.toasts.show(message);
        const u = this.auth.user();
        if (u) this.auth.updateUser({ ...u, fullName: p.fullName, headline: p.headline, location: p.location });
      },
      error: () => this.saving.set(false),
    });
  }

  makeDefault(r: ResumeView): void {
    this.api.setDefaultResume(r.id).subscribe(() => this.reload());
  }

  async remove(r: ResumeView): Promise<void> {
    if (await this.confirm.ask('Delete resume?', `${r.fileName} will be removed. Past applications keep their copy.`, { danger: true, confirmText: 'Delete' })) {
      this.api.deleteResume(r.id).subscribe(() => this.reload());
    }
  }

  download(r: ResumeView): void {
    this.api.resumeFile(r.id).subscribe((blob) => window.open(URL.createObjectURL(blob), '_blank'));
  }

  addExperience(): void {
    this.form?.experiences.push({ title: '', company: '', current: false });
  }

  addEducation(): void {
    this.form?.educations.push({ school: '' });
  }

  private reload(): void {
    this.api.profile().subscribe((p) => this.profile.set(p));
  }

  private setProfile(p: ProfileView): void {
    this.profile.set(p);
    this.form = {
      fullName: p.fullName, headline: p.headline, location: p.location, phone: p.phone, summary: p.summary, yearsExperience: p.yearsExperience,
      skills: [...p.skills], desiredTitle: p.desiredTitle, desiredSalary: p.desiredSalary, preferredWorkMode: p.preferredWorkMode,
      openToWork: p.openToWork, linkedinUrl: p.linkedinUrl, githubUrl: p.githubUrl, portfolioUrl: p.portfolioUrl,
      experiences: p.experiences.map((e) => ({ ...e })), educations: p.educations.map((e) => ({ ...e })),
    };
  }
}

/** Accepts "2021", "2021-03", "Mar 2021" or ISO dates from the parser and returns yyyy-MM-dd (or undefined). */
export function isoDate(value?: string): string | undefined {
  if (!value) return undefined;
  if (/^\d{4}-\d{2}-\d{2}$/.test(value)) return value;
  if (/^\d{4}-\d{2}$/.test(value)) return `${value}-01`;
  if (/^\d{4}$/.test(value)) return `${value}-01-01`;
  const d = new Date(`1 ${value}`);
  return isNaN(d.getTime()) ? undefined : `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-01`;
}
