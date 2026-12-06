import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ConfirmService } from '../state/confirm.service';
import { ToastService } from '../state/toast.service';
import { Icon } from '../../shared/icon';

@Component({
  selector: 'k-toasts',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [Icon],
  template: `
    <div class="fixed bottom-4 right-4 z-[60] flex flex-col gap-2 w-80 max-w-[calc(100vw-2rem)]" aria-live="polite" role="status">
      @for (t of toasts.toasts(); track t.id) {
        <div class="card shadow-xl px-4 py-3 flex items-start gap-3 animate-rise text-sm" [attr.data-tone]="t.tone">
          <span class="mt-0.5" [class]="t.tone === 'error' ? 'text-neg' : t.tone === 'warn' ? 'text-warn' : t.tone === 'info' ? 'text-ai' : 'text-accent'">
            <k-icon [name]="t.tone === 'error' ? 'x' : t.tone === 'info' ? 'bell' : 'check'" [size]="16" />
          </span>
          <p class="flex-1">{{ t.text }}</p>
          <button type="button" class="text-muted hover:text-ink" (click)="toasts.dismiss(t.id)" aria-label="Dismiss"><k-icon name="x" [size]="14" /></button>
        </div>
      }
    </div>`,
})
export class Toasts {
  protected readonly toasts = inject(ToastService);
}

@Component({
  selector: 'k-confirm-host',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule],
  template: `
    @if (confirm.current(); as c) {
      <div class="fixed inset-0 z-[70] bg-black/40 backdrop-blur-sm grid place-items-center p-4" role="presentation" (keydown.escape)="confirm.close(false)">
        <form class="card w-full max-w-md p-6 shadow-2xl animate-rise" role="alertdialog" aria-modal="true" [attr.aria-label]="c.title"
          (ngSubmit)="confirm.close(c.input !== undefined ? value() : true)">
          <h2 class="font-display text-lg font-bold">{{ c.title }}</h2>
          <p class="text-sm text-muted mt-2">{{ c.message }}</p>
          @if (c.input !== undefined) {
            <label class="label mt-4" for="confirm-input">{{ c.input }}</label>
            <textarea id="confirm-input" class="input" rows="3" [ngModel]="value()" (ngModelChange)="value.set($event)" name="value" required></textarea>
          }
          <div class="flex justify-end gap-2 mt-6">
            <button type="button" class="btn btn-ghost" (click)="confirm.close(false)">Cancel</button>
            <button type="submit" class="btn" [class]="c.danger ? 'btn-danger' : 'btn-primary'" [disabled]="c.input !== undefined && !value().trim()">
              {{ c.confirmText ?? 'Confirm' }}</button>
          </div>
        </form>
      </div>
    }`,
})
export class ConfirmHost {
  protected readonly confirm = inject(ConfirmService);
  protected readonly value = signal('');
}
