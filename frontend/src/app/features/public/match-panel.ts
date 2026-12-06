import { ChangeDetectionStrategy, Component, inject, input, OnInit, signal } from '@angular/core';
import { AiApi } from '../../core/api/ai.api';
import { MatchExplanation } from '../../core/api/models';
import { Icon } from '../../shared/icon';
import { MatchRing, SourceBadge } from '../../shared/ui';

/** Explainable match: weighted factor bars, matched/missing skills, reasons and an optional LLM narrative. */
@Component({
  selector: 'k-match-panel',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [Icon, MatchRing, SourceBadge],
  template: `
    <div class="ai-card p-5" data-testid="match-panel">
      @if (data(); as d) {
        <div class="flex items-center gap-4">
          <k-match-ring [score]="d.match.score" [size]="64" />
          <div>
            <p class="eyebrow text-ai">Your match</p>
            <p class="font-display text-lg font-bold">{{ d.match.label }}</p>
            @if (d.match.semantic) { <p class="text-xs text-muted">Includes pgvector semantic similarity</p> }
          </div>
        </div>
        <ul class="mt-4 space-y-2">
          @for (f of d.match.factors; track f.key) {
            <li>
              <div class="flex justify-between text-xs"><span class="font-semibold">{{ f.label }}</span><span class="text-muted">{{ f.score }} · weight {{ f.weight }}%</span></div>
              <div class="h-1.5 rounded-full bg-line mt-1 overflow-hidden"><div class="h-full rounded-full bg-ai" [style.width.%]="f.score"></div></div>
            </li>
          }
        </ul>
        @if (d.match.matchedSkills.length || d.match.missingSkills.length) {
          <div class="mt-4 flex flex-wrap gap-1.5">
            @for (s of d.match.matchedSkills; track s) { <span class="badge" data-tone="green"><k-icon name="check" [size]="11" />{{ s }}</span> }
            @for (s of d.match.missingSkills; track s) { <span class="badge" data-tone="amber">{{ s }}</span> }
          </div>
        }
        <ul class="mt-4 space-y-1.5 text-sm">
          @for (r of d.match.reasons; track r.text) {
            <li class="flex gap-2"><k-icon [name]="r.positive ? 'check' : 'x'" [size]="15" [class]="r.positive ? 'text-accent mt-0.5' : 'text-warn mt-0.5'" />{{ r.text }}</li>
          }
        </ul>
        @if (d.summary) {
          <div class="mt-4 rounded-xl bg-surface p-3 text-sm border border-line">
            <div class="flex items-center justify-between mb-1"><span class="text-xs font-semibold text-muted">Why this fits</span><k-source [source]="d.source" /></div>
            {{ d.summary }}
          </div>
        } @else {
          <button type="button" class="btn btn-ai btn-sm mt-4 w-full" (click)="explain()" [disabled]="explaining()">
            <k-icon name="sparkles" [size]="14" /> {{ explaining() ? 'Thinking…' : 'Explain this match' }}</button>
        }
      } @else {
        <div class="skeleton h-40"></div>
      }
    </div>`,
})
export class MatchPanel implements OnInit {
  private readonly ai = inject(AiApi);
  readonly jobId = input.required<number>();
  protected readonly data = signal<MatchExplanation | null>(null);
  protected readonly explaining = signal(false);

  ngOnInit(): void {
    this.ai.match(this.jobId()).subscribe((d) => this.data.set(d));
  }

  explain(): void {
    this.explaining.set(true);
    this.ai.match(this.jobId(), true).subscribe({
      next: (d) => (this.data.set(d), this.explaining.set(false)),
      error: () => this.explaining.set(false),
    });
  }
}
