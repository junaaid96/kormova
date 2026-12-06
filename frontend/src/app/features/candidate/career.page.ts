import { ChangeDetectionStrategy, Component, inject, input, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { AiApi } from '../../core/api/ai.api';
import { CandidateApi } from '../../core/api/candidate.api';
import { AnswerFeedback, CoverLetter, JobCard, QuestionSet, SkillGapReport } from '../../core/api/models';
import { ToastService } from '../../core/state/toast.service';
import { Icon } from '../../shared/icon';
import { SourceBadge } from '../../shared/ui';

type Tool = 'gap' | 'interview' | 'letter';

@Component({
  selector: 'k-career',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, Icon, SourceBadge],
  template: `
    <p class="eyebrow text-ai">Spring AI</p>
    <h1 class="text-2xl font-bold mt-1">AI career coach</h1>
    <p class="text-muted">Works with a local Ollama model, a free Groq/Gemini key — or a deterministic fallback when no model is available.</p>

    <div class="mt-6 grid sm:grid-cols-3 gap-3" role="tablist">
      @for (t of tools; track t.key) {
        <button type="button" role="tab" [attr.aria-selected]="tool() === t.key" class="card p-4 text-left flex gap-3 items-start" [class.!border-ai]="tool() === t.key" [class.ai-card]="tool() === t.key" (click)="tool.set(t.key)">
          <span class="size-10 rounded-xl grid place-items-center" [class]="tool() === t.key ? 'bg-ai text-white' : 'bg-surface-2 text-muted'"><k-icon [name]="t.icon" /></span>
          <span><span class="block font-semibold">{{ t.label }}</span><span class="block text-xs text-muted">{{ t.text }}</span></span>
        </button>
      }
    </div>

    <div class="card p-5 mt-6 flex flex-wrap items-end gap-3">
      <div class="flex-1 min-w-64"><label class="label" for="job">Target job</label>
        <select id="job" class="input" [(ngModel)]="jobId" name="job" data-testid="career-job">
          <option [ngValue]="null">{{ tool() === 'gap' ? '— or type a target role →' : 'Choose a job' }}</option>
          @for (j of jobs(); track j.id) { <option [ngValue]="j.id">{{ j.title }} · {{ j.company.name }}</option> }
        </select></div>
      @if (tool() === 'gap') {
        <div class="flex-1 min-w-48"><label class="label" for="role">Target role</label><input id="role" class="input" [(ngModel)]="targetRole" name="role" placeholder="e.g. Data engineer" [disabled]="!!jobId" /></div>
      }
      <button type="button" class="btn btn-ai" (click)="run()" [disabled]="busy() || (!jobId && !(tool() === 'gap' && targetRole))" data-testid="career-run">
        <k-icon name="sparkles" [size]="16" /> {{ busy() ? 'Working…' : runLabel() }}</button>
    </div>

    @if (tool() === 'gap' && gap(); as g) {
      <section class="mt-6 grid lg:grid-cols-[1fr_1.2fr] gap-6" data-testid="gap-result">
        <div class="ai-card p-6">
          <div class="flex items-center justify-between"><p class="eyebrow text-ai">Readiness for {{ g.target }}</p><k-source [source]="g.source" /></div>
          <p class="font-display text-5xl font-bold mt-2">{{ g.readiness }}%</p>
          <p class="text-xs text-muted">Based on {{ g.marketSample }} live job posts</p>
          @if (g.coachNote) { <p class="mt-4 text-sm">{{ g.coachNote }}</p> }
          @if (g.strengths.length) { <p class="label mt-4">Strengths</p><div class="flex flex-wrap gap-1.5">@for (s of g.strengths; track s) { <span class="badge" data-tone="green">{{ s }}</span> }</div> }
          <p class="label mt-5">Market demand</p>
          <ul class="space-y-2">@for (s of g.skills; track s.skill) {
            <li class="flex items-center gap-3 text-sm"><k-icon [name]="s.have ? 'check' : 'x'" [size]="15" [class]="s.have ? 'text-accent' : 'text-warn'" />
              <span class="w-32 truncate font-semibold">{{ s.skill }}</span>
              <span class="flex-1 h-2 rounded-full bg-surface"><span class="block h-2 rounded-full" [class]="s.have ? 'bg-accent' : 'bg-warn'" [style.width.%]="s.demandPercent"></span></span>
              <span class="w-10 text-right text-xs text-muted">{{ s.demandPercent }}%</span></li> }</ul>
        </div>
        <div class="card p-6">
          <h2 class="font-bold">Your {{ g.totalWeeks }}-week learning plan</h2>
          <ol class="mt-4 border-l-2 border-ai/30 pl-5 space-y-5">
            @for (p of g.plan; track $index) {
              <li class="relative"><span class="absolute -left-[1.85rem] top-0 size-5 rounded-full bg-ai text-white text-[10px] font-bold grid place-items-center">{{ $index + 1 }}</span>
                <p class="text-xs font-semibold text-ai">Week {{ p.fromWeek }}{{ p.toWeek !== p.fromWeek ? '–' + p.toWeek : '' }}</p>
                <p class="font-semibold">{{ p.skill }}</p><p class="text-sm text-muted">{{ p.goal }}</p>
                @if (p.resourceUrl) { <a [href]="p.resourceUrl" target="_blank" rel="noopener" class="text-sm text-accent font-semibold inline-flex items-center gap-1">{{ p.resourceTitle }} <k-icon name="external" [size]="12" /></a> }
              </li>
            } @empty { <li class="text-sm text-muted">No gaps — you already cover the core skills. 🎉</li> }
          </ol>
        </div>
      </section>
    }

    @if (tool() === 'interview' && questions(); as q) {
      <section class="mt-6" data-testid="interview-result">
        <div class="flex items-center justify-between"><h2 class="text-lg font-bold">{{ q.jobTitle }} · {{ q.company }}</h2><k-source [source]="q.source" /></div>
        <div class="mt-4 space-y-4">
          @for (item of q.questions; track $index; let i = $index) {
            <article class="card p-5">
              <div class="flex items-center gap-2"><span class="badge" data-tone="violet">{{ item.type }}</span><span class="text-xs text-muted">{{ item.focus }}</span></div>
              <p class="font-semibold mt-2">{{ i + 1 }}. {{ item.question }}</p>
              <p class="text-xs text-muted mt-1">💡 {{ item.tip }}</p>
              <textarea class="input mt-3" rows="4" [(ngModel)]="answers[i]" [name]="'a' + i" placeholder="Type your answer (STAR: situation, task, action, result)…" [attr.aria-label]="'Answer to question ' + (i + 1)"></textarea>
              <button type="button" class="btn btn-ghost btn-sm mt-2" (click)="score(i, item.question)" [disabled]="!answers[i] || scoring() === i">{{ scoring() === i ? 'Scoring…' : 'Get feedback' }}</button>
              @if (feedback()[i]; as f) {
                <div class="mt-3 ai-card p-4 text-sm">
                  <div class="flex items-center justify-between"><p class="font-display text-2xl font-bold">{{ f.score }}/100</p><k-source [source]="f.source" /></div>
                  <div class="flex flex-wrap gap-1.5 mt-2">
                    @for (k of starKeys; track k.key) { <span class="badge" [attr.data-tone]="f[k.key] ? 'green' : 'slate'">{{ f[k.key] ? '✓' : '·' }} {{ k.label }}</span> }
                  </div>
                  @if (f.strengths.length) { <p class="mt-3 font-semibold">Strengths</p><ul class="list-disc pl-5 text-muted">@for (s of f.strengths; track s) { <li>{{ s }}</li> }</ul> }
                  @if (f.improvements.length) { <p class="mt-2 font-semibold">Improve</p><ul class="list-disc pl-5 text-muted">@for (s of f.improvements; track s) { <li>{{ s }}</li> }</ul> }
                  @if (f.coachNote) { <p class="mt-2 italic">{{ f.coachNote }}</p> }
                </div>
              }
            </article>
          }
        </div>
      </section>
    }

    @if (tool() === 'letter' && letter(); as l) {
      <section class="mt-6 card p-6" data-testid="letter-result">
        <div class="flex items-center justify-between"><h2 class="font-bold">Cover letter · {{ l.tone }}</h2>
          <div class="flex items-center gap-2"><k-source [source]="l.source" /><button type="button" class="btn btn-ghost btn-sm" (click)="copy(l.text)"><k-icon name="copy" [size]="14" /> Copy</button></div></div>
        <p class="mt-4 whitespace-pre-line leading-relaxed text-sm">{{ l.text }}</p>
        @if (l.usedSkills.length) { <p class="text-xs text-muted mt-4">Highlights: {{ l.usedSkills.join(', ') }}</p> }
      </section>
    }`,
})
export class CareerPage implements OnInit {
  private readonly ai = inject(AiApi);
  private readonly candidate = inject(CandidateApi);
  private readonly toasts = inject(ToastService);
  readonly job = input<string>();
  // eslint-disable-next-line @angular-eslint/no-input-rename -- bound from the ?tool= query parameter
  readonly toolParam = input<string>(undefined, { alias: 'tool' });
  protected readonly tool = signal<Tool>('gap');
  protected readonly jobs = signal<JobCard[]>([]);
  protected readonly busy = signal(false);
  protected readonly gap = signal<SkillGapReport | null>(null);
  protected readonly questions = signal<QuestionSet | null>(null);
  protected readonly letter = signal<CoverLetter | null>(null);
  protected readonly feedback = signal<Record<number, AnswerFeedback>>({});
  protected readonly scoring = signal<number | null>(null);
  protected answers: string[] = [];
  protected jobId: number | null = null;
  protected targetRole = '';
  protected readonly tools: { key: Tool; label: string; text: string; icon: string }[] = [
    { key: 'gap', label: 'Skill-gap analysis', text: 'Readiness score + learning plan', icon: 'layers' },
    { key: 'interview', label: 'Mock interview', text: 'Role questions + STAR feedback', icon: 'mic' },
    { key: 'letter', label: 'Cover letter', text: 'Tailored to the job and you', icon: 'file' },
  ];
  protected readonly starKeys = [
    { key: 'situation' as const, label: 'Situation' },
    { key: 'task' as const, label: 'Task' },
    { key: 'action' as const, label: 'Action' },
    { key: 'result' as const, label: 'Result' },
    { key: 'metrics' as const, label: 'Metrics' },
  ];

  ngOnInit(): void {
    const t = this.toolParam();
    if (t === 'gap' || t === 'interview' || t === 'letter') this.tool.set(t);
    if (this.job()) this.jobId = Number(this.job());
    forkJoin([this.candidate.applications(), this.candidate.saved(), this.candidate.dashboard()]).subscribe(([apps, saved, dash]) => {
      const all = [...apps.map((a) => a.job), ...saved, ...dash.recommended];
      this.jobs.set(all.filter((j, i) => all.findIndex((x) => x.id === j.id) === i));
      if (this.jobId && !this.jobs().some((j) => j.id === this.jobId)) this.jobId = null;
      if (this.jobId) this.run();
    });
  }

  protected runLabel(): string {
    return this.tool() === 'gap' ? 'Analyse my gaps' : this.tool() === 'interview' ? 'Generate questions' : 'Write my letter';
  }

  run(): void {
    this.busy.set(true);
    const done = () => this.busy.set(false);
    switch (this.tool()) {
      case 'gap':
        this.ai.skillGap(this.jobId, this.jobId ? null : this.targetRole).subscribe({ next: (g) => (this.gap.set(g), done()), error: done });
        break;
      case 'interview':
        this.ai.mockInterview(this.jobId!).subscribe({
          next: (q) => {
            this.questions.set(q);
            this.answers = q.questions.map(() => '');
            this.feedback.set({});
            done();
          },
          error: done,
        });
        break;
      case 'letter':
        this.ai.coverLetter(this.jobId!).subscribe({ next: (l) => (this.letter.set(l), done()), error: done });
    }
  }

  score(i: number, question: string): void {
    this.scoring.set(i);
    this.ai.feedback(question, this.answers[i]).subscribe({
      next: (f) => (this.feedback.update((m) => ({ ...m, [i]: f })), this.scoring.set(null)),
      error: () => this.scoring.set(null),
    });
  }

  copy(text: string): void {
    void navigator.clipboard.writeText(text).then(() => this.toasts.show('Copied to clipboard'));
  }
}
