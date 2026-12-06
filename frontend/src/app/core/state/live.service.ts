import { Injectable, effect, inject, signal } from '@angular/core';
import { Subject } from 'rxjs';
import { API } from '../api/http-utils';
import { MessagingApi } from '../api/messaging.api';
import { MessageView, NotificationView } from '../api/models';
import { AuthService } from '../auth/auth.service';
import { ToastService } from './toast.service';

/**
 * One Server-Sent Events connection per signed-in user. Fans out notifications (bell + toast), chat messages and
 * pipeline/application changes so open pages refresh themselves. Reconnects with backoff.
 */
@Injectable({ providedIn: 'root' })
export class LiveService {
  private readonly auth = inject(AuthService);
  private readonly api = inject(MessagingApi);
  private readonly toasts = inject(ToastService);
  private source: EventSource | null = null;
  private retry = 0;

  readonly notifications = signal<NotificationView[]>([]);
  readonly unread = signal(0);
  readonly connected = signal(false);
  readonly messages$ = new Subject<MessageView>();
  readonly pipeline$ = new Subject<{ jobId: number; applicationId: number }>();
  readonly application$ = new Subject<{ applicationId: number; stage: string }>();

  constructor() {
    effect(() => {
      const token = this.auth.token();
      this.disconnect();
      if (token) {
        this.refresh();
        this.connect(token);
      } else {
        this.notifications.set([]);
        this.unread.set(0);
      }
    });
  }

  refresh(): void {
    this.api.notifications().subscribe((feed) => {
      this.notifications.set(feed.items);
      this.unread.set(feed.unread);
    });
  }

  markRead(n: NotificationView): void {
    if (n.read) return;
    this.api.markRead(n.id).subscribe();
    this.notifications.update((list) => list.map((x) => (x.id === n.id ? { ...x, read: true } : x)));
    this.unread.update((u) => Math.max(0, u - 1));
  }

  markAllRead(): void {
    this.api.markAllRead().subscribe();
    this.notifications.update((list) => list.map((x) => ({ ...x, read: true })));
    this.unread.set(0);
  }

  private connect(token: string): void {
    if (typeof EventSource === 'undefined') return;
    const es = new EventSource(`${API}/stream?access_token=${encodeURIComponent(token)}`);
    this.source = es;
    es.addEventListener('ready', () => {
      this.connected.set(true);
      this.retry = 0;
    });
    es.addEventListener('notification', (e) => {
      const n = JSON.parse((e as MessageEvent).data) as NotificationView;
      this.notifications.update((list) => [n, ...list].slice(0, 50));
      this.unread.update((u) => u + 1);
      this.toasts.show(n.title, 'info');
    });
    es.addEventListener('message', (e) => this.messages$.next(JSON.parse((e as MessageEvent).data) as MessageView));
    es.addEventListener('pipeline', (e) => this.pipeline$.next(JSON.parse((e as MessageEvent).data)));
    es.addEventListener('application', (e) => this.application$.next(JSON.parse((e as MessageEvent).data)));
    es.onerror = () => {
      this.connected.set(false);
      es.close();
      if (this.source !== es) return;
      this.source = null;
      const delay = Math.min(30_000, 1000 * 2 ** this.retry++);
      setTimeout(() => {
        const t = this.auth.token();
        if (t && !this.source) this.connect(t);
      }, delay);
    };
  }

  private disconnect(): void {
    this.source?.close();
    this.source = null;
    this.connected.set(false);
  }
}
