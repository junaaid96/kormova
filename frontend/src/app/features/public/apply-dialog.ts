import { ChangeDetectionStrategy, Component, inject, input, OnInit, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AiApi } from '../../core/api/ai.api';
import { CandidateApi } from '../../core/api/candidate.api';
import { CandidateApplication, ResumeView } from '../../core/api/models';
import { Icon } from '../../shared/icon';
import { Modal, SourceBadge } from '../../shared/ui';

@Component({
  selector: 'k-apply-dialog',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, RouterLink, Icon, Modal, SourceBadge],
  template: `
    <k-modal [title]="'Apply · ' + jobTitle()" (closed)="closed.emit()" [wide]="true">
      <form (ngSubmit)="submit()" class="space-y-5">
        <div>
          <p class="label">Resume</p>
          @if (resumes().length) {
            <div class="grid sm:grid-cols-2 gap-2">
              @for (r of resumes(); track r.id) {
                <label class="card p-3 flex items-center gap-3 cursor-pointer" [class.!border-accent]="resumeId === r.id">
                  <input type="radio" name="resume" [value]="r.id" [(ngModel)]="resumeId" class="accent-[var(--accent)]" />
                  <k-icon name="file" class="text-muted" /><span class="text-sm truncate">{{ r.fileName }}</span>
                  @if (r.isDefault) { <span class="badge ml-auto" data-tone="green">Default</span> }
                </label>
              }
            </div>
          } @else {
            <p class="text-sm text-muted">No resume yet — you can still apply with your profile, or <a routerLink="/candidate/profile" class="text-accent font-semibold" (click)="closed.emit()">upload one</a>.</p>
          }
        </div>
        <div>
          <div class="flex items-center justify-between mb-1.5">
            <label class="label !mb-0" for="cover">Cover letter <span class="font-normal">(optional)</span></label>
            <div class="flex items-center gap-2">
              @if (source()) { <k-source [source]="source()" /> }
              <button type="button" class="btn btn-ai btn-sm" (click)="draft()" [disabled]="drafting()" data-testid="draft-cover">
                <k-icon name="sparkles" [size]="14" /> {{ drafting() ? 'Writing…' : 'Draft with AI' }}</button>
            </div>
          </div>
          <textarea id="cover" class="input" rows="10" name="cover" [(ngModel)]="cover" maxlength="5000"
            placeholder="Two or three short paragraphs on why you and why this role."></textarea>
          @if (usedSkills().length) { <p class="text-xs text-muted mt-1">Highlights: {{ usedSkills().join(', ') }}</p> }
        </div>
        <div class="flex justify-end gap-2">
          <button type="button" class="btn btn-ghost" (click)="closed.emit()">Cancel</button>
          <button type="submit" class="btn btn-primary" [disabled]="submitting()" data-testid="submit-application">
            {{ submitting() ? 'Sending…' : 'Submit application' }}</button>
        </div>
      </form>
    </k-modal>`,
})
export class ApplyDialog implements OnInit {
  private readonly api = inject(CandidateApi);
  private readonly ai = inject(AiApi);
  readonly jobId = input.required<number>();
  readonly jobTitle = input('');
  readonly closed = output<void>();
  readonly applied = output<CandidateApplication>();
  protected readonly resumes = signal<ResumeView[]>([]);
  protected readonly drafting = signal(false);
  protected readonly submitting = signal(false);
  protected readonly source = signal('');
  protected readonly usedSkills = signal<string[]>([]);
  protected resumeId: number | null = null;
  protected cover = '';

  ngOnInit(): void {
    this.api.profile().subscribe((p) => {
      this.resumes.set(p.resumes);
      this.resumeId = p.resumes.find((r) => r.isDefault)?.id ?? p.resumes[0]?.id ?? null;
    });
  }

  draft(): void {
    this.drafting.set(true);
    this.ai.coverLetter(this.jobId()).subscribe({
      next: (l) => {
        this.cover = l.text;
        this.source.set(l.source);
        this.usedSkills.set(l.usedSkills);
        this.drafting.set(false);
      },
      error: () => this.drafting.set(false),
    });
  }

  submit(): void {
    this.submitting.set(true);
    this.api.apply(this.jobId(), this.resumeId, this.cover).subscribe({
      next: (a) => this.applied.emit(a),
      error: () => this.submitting.set(false),
    });
  }
}
