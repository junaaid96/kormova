import { ChangeDetectionStrategy, Component, DestroyRef, ElementRef, inject, input, OnInit, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { MessagingApi } from '../../core/api/messaging.api';
import { MessageView, ThreadSummary } from '../../core/api/models';
import { LiveService } from '../../core/state/live.service';
import { Icon } from '../../shared/icon';
import { AgoPipe, LabelPipe } from '../../shared/pipes';
import { Avatar, EmptyState } from '../../shared/ui';

/** Per-application conversations between a candidate and the hiring team, updated live over SSE. */
@Component({
  selector: 'k-messages',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, Icon, Avatar, AgoPipe, LabelPipe, EmptyState],
  template: `
    <div class="mx-auto max-w-7xl px-4 py-6">
      <h1 class="text-2xl font-bold">Messages</h1>
      <div class="mt-4 card overflow-hidden grid md:grid-cols-[320px_1fr] h-[calc(100vh-12rem)] min-h-[480px]">
        <aside class="border-r border-line overflow-y-auto md:block" [class.hidden]="active() !== null" aria-label="Conversations">
          @for (t of threads(); track t.applicationId) {
            <button type="button" class="w-full text-left p-4 flex gap-3 border-b border-line hover:bg-surface-2" [class.bg-accent-soft]="active()?.applicationId === t.applicationId" (click)="open(t)" data-testid="thread">
              <k-avatar [name]="t.counterpartName" [color]="t.counterpartColor" />
              <span class="flex-1 min-w-0">
                <span class="flex justify-between gap-2"><span class="font-semibold text-sm truncate">{{ t.counterpartName }}</span><span class="text-[11px] text-muted shrink-0">{{ t.lastAt | ago }}</span></span>
                <span class="block text-xs text-muted truncate">{{ t.jobTitle }} · {{ t.companyName }}</span>
                <span class="flex justify-between gap-2 mt-0.5"><span class="text-xs truncate" [class.font-semibold]="t.unread">{{ t.lastMessage || 'No messages yet' }}</span>
                  @if (t.unread) { <span class="badge" data-tone="red">{{ t.unread }}</span> }</span>
              </span>
            </button>
          } @empty { <div class="p-6"><k-empty icon="chat" title="No conversations" text="Threads open automatically for each application." /></div> }
        </aside>
        <section class="flex-col min-h-0 md:flex" [class.hidden]="active() === null" [class.flex]="active() !== null">
          @if (active(); as t) {
            <header class="px-5 py-3 border-b border-line flex items-center gap-3">
              <button type="button" class="btn-icon md:hidden" (click)="active.set(null)" aria-label="Back to conversations"><k-icon name="back" /></button>
              <k-avatar [name]="t.counterpartName" [color]="t.counterpartColor" />
              <div class="flex-1"><p class="font-semibold">{{ t.counterpartName }}</p><p class="text-xs text-muted">{{ t.jobTitle }} · {{ t.companyName }}</p></div>
              <span class="badge" data-tone="blue">{{ t.stage | label }}</span>
            </header>
            <div #scroller class="flex-1 overflow-y-auto p-5 space-y-3 bg-bg/50" aria-live="polite">
              @for (m of messages(); track m.id) {
                <div class="flex" [class.justify-end]="m.mine">
                  <div class="max-w-[75%] rounded-2xl px-4 py-2 text-sm" [class]="m.mine ? 'bg-accent text-accent-ink rounded-br-sm' : 'bg-surface border border-line rounded-bl-sm'">
                    @if (!m.mine) { <p class="text-[11px] font-semibold opacity-70">{{ m.senderName }}</p> }
                    <p class="whitespace-pre-line">{{ m.body }}</p>
                    <p class="text-[10px] opacity-60 text-right mt-0.5">{{ m.createdAt | ago }}</p>
                  </div>
                </div>
              } @empty { <p class="text-center text-sm text-muted py-10">Say hello 👋</p> }
            </div>
            <form class="p-3 border-t border-line flex gap-2" (ngSubmit)="send(t)">
              <label class="sr-only" for="msg">Message</label>
              <input id="msg" class="input" [(ngModel)]="draft" name="draft" placeholder="Write a message…" autocomplete="off" maxlength="2000" data-testid="message-input" />
              <button class="btn btn-primary" type="submit" [disabled]="!draft.trim()" aria-label="Send"><k-icon name="send" [size]="16" /></button>
            </form>
          } @else {
            <div class="flex-1 grid place-items-center text-muted text-sm">Choose a conversation</div>
          }
        </section>
      </div>
    </div>`,
})
export class MessagesPage implements OnInit {
  private readonly api = inject(MessagingApi);
  private readonly live = inject(LiveService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly scroller = viewChild<ElementRef<HTMLElement>>('scroller');
  readonly thread = input<string>();
  protected readonly threads = signal<ThreadSummary[]>([]);
  protected readonly active = signal<ThreadSummary | null>(null);
  protected readonly messages = signal<MessageView[]>([]);
  protected draft = '';

  ngOnInit(): void {
    const wanted = Number(this.thread()) || undefined;
    this.api.threads(wanted).subscribe((list) => {
      this.threads.set(list);
      const t = list.find((x) => x.applicationId === wanted) ?? (window.innerWidth >= 768 ? list[0] : undefined);
      if (t) this.open(t);
    });
    this.live.messages$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((m) => {
      if (this.active()?.applicationId === m.applicationId) {
        if (!this.messages().some((x) => x.id === m.id)) this.append(m);
      }
      this.threads.update((l) =>
        l.map((t) => (t.applicationId === m.applicationId ? { ...t, lastMessage: m.body, lastAt: m.createdAt, unread: this.active()?.applicationId === m.applicationId || m.mine ? 0 : t.unread + 1 } : t)),
      );
    });
  }

  open(t: ThreadSummary): void {
    this.active.set(t);
    this.threads.update((l) => l.map((x) => (x.applicationId === t.applicationId ? { ...x, unread: 0 } : x)));
    void this.router.navigate([], { queryParams: { thread: t.applicationId }, replaceUrl: true });
    this.api.thread(t.applicationId).subscribe((m) => {
      this.messages.set(m);
      this.scrollDown();
    });
  }

  send(t: ThreadSummary): void {
    const body = this.draft.trim();
    if (!body) return;
    this.draft = '';
    this.api.send(t.applicationId, body).subscribe((m) => {
      if (!this.messages().some((x) => x.id === m.id)) this.append(m);
    });
  }

  private append(m: MessageView): void {
    this.messages.update((l) => [...l, m]);
    this.scrollDown();
  }

  private scrollDown(): void {
    setTimeout(() => {
      const el = this.scroller()?.nativeElement;
      if (el) el.scrollTop = el.scrollHeight;
    });
  }
}
