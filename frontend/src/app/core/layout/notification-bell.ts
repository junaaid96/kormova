import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { NotificationView } from '../api/models';
import { LiveService } from '../state/live.service';
import { Icon } from '../../shared/icon';
import { AgoPipe } from '../../shared/pipes';

@Component({
  selector: 'k-notification-bell',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [Icon, AgoPipe],
  template: `
    <div class="relative">
      <button type="button" class="btn-icon relative" (click)="open.set(!open())" [attr.aria-expanded]="open()"
        [attr.aria-label]="'Notifications, ' + live.unread() + ' unread'" data-testid="bell">
        <k-icon name="bell" />
        @if (live.unread() > 0) {
          <span class="absolute top-1 right-1 min-w-4 h-4 px-1 rounded-full bg-neg text-white text-[10px] font-bold grid place-items-center">{{ live.unread() > 9 ? '9+' : live.unread() }}</span>
        }
        @if (live.connected()) { <span class="absolute bottom-1.5 right-1.5 size-1.5 rounded-full bg-accent" title="Live"></span> }
      </button>
      @if (open()) {
        <div class="absolute right-0 mt-2 w-[22rem] max-w-[90vw] card shadow-xl animate-rise overflow-hidden" role="dialog" aria-label="Notifications">
          <div class="flex items-center justify-between px-4 py-3 border-b border-line">
            <p class="font-display font-semibold">Notifications</p>
            <button type="button" class="text-xs font-semibold text-accent" (click)="live.markAllRead()">Mark all read</button>
          </div>
          <ul class="max-h-96 overflow-y-auto divide-y divide-line">
            @for (n of live.notifications(); track n.id) {
              <li>
                <button type="button" class="w-full text-left px-4 py-3 hover:bg-surface-2 flex gap-3" (click)="go(n)">
                  <span class="mt-1.5 size-2 rounded-full shrink-0" [class]="n.read ? 'bg-transparent' : 'bg-accent'"></span>
                  <span class="min-w-0">
                    <span class="block text-sm font-semibold">{{ n.title }}</span>
                    @if (n.body) { <span class="block text-xs text-muted line-clamp-2">{{ n.body }}</span> }
                    <span class="block text-[11px] text-muted mt-0.5">{{ n.createdAt | ago }}</span>
                  </span>
                </button>
              </li>
            } @empty {
              <li class="px-4 py-8 text-center text-sm text-muted">You're all caught up.</li>
            }
          </ul>
        </div>
      }
    </div>`,
})
export class NotificationBell {
  protected readonly live = inject(LiveService);
  private readonly router = inject(Router);
  protected readonly open = signal(false);

  go(n: NotificationView): void {
    this.live.markRead(n);
    this.open.set(false);
    if (n.link) void this.router.navigateByUrl(n.link);
  }
}
