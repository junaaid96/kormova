import { ChangeDetectionStrategy, Component, input, model, signal } from '@angular/core';
import { Icon } from './icon';

/** Chips editor for skill lists: Enter or comma adds, Backspace on empty removes the last one. */
@Component({
  selector: 'k-tag-input',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [Icon],
  template: `
    <div class="input !h-auto min-h-10 flex flex-wrap items-center gap-1.5 py-1.5" tabindex="-1" (click)="box.focus()" (keydown.enter)="box.focus()">
      @for (t of tags(); track t) {
        <span class="inline-flex items-center gap-1 rounded-md bg-accent-soft text-accent px-2 py-0.5 text-xs font-semibold">{{ t }}
          <button type="button" (click)="remove(t); $event.stopPropagation()" [attr.aria-label]="'Remove ' + t"><k-icon name="x" [size]="12" /></button></span>
      }
      <input #box class="flex-1 min-w-24 outline-none bg-transparent text-sm" [placeholder]="placeholder()" [value]="text()" [attr.id]="inputId()"
        (input)="text.set(box.value)" (keydown)="key($event, box)" (blur)="commit(box)" />
    </div>`,
})
export class TagInput {
  readonly tags = model<string[]>([]);
  readonly placeholder = input('Add a skill and press Enter');
  readonly inputId = input<string | null>(null);
  protected readonly text = signal('');

  protected key(e: KeyboardEvent, box: HTMLInputElement): void {
    if (e.key === 'Enter' || e.key === ',') {
      e.preventDefault();
      this.commit(box);
    } else if (e.key === 'Backspace' && !box.value && this.tags().length) {
      this.tags.update((t) => t.slice(0, -1));
    }
  }

  protected commit(box: HTMLInputElement): void {
    const value = box.value.trim().replace(/,$/, '');
    if (value && !this.tags().some((t) => t.toLowerCase() === value.toLowerCase())) this.tags.update((t) => [...t, value]);
    box.value = '';
    this.text.set('');
  }

  protected remove(tag: string): void {
    this.tags.update((t) => t.filter((x) => x !== tag));
  }
}
