import { Injectable, signal } from '@angular/core';

export interface ConfirmRequest {
  title: string;
  message: string;
  confirmText?: string;
  danger?: boolean;
  input?: string; // when set, asks for a text value (label)
  resolve: (value: string | boolean) => void;
}

/** Promise-based confirm/prompt dialogs rendered once by the shell. */
@Injectable({ providedIn: 'root' })
export class ConfirmService {
  readonly current = signal<ConfirmRequest | null>(null);

  ask(title: string, message: string, opts: { confirmText?: string; danger?: boolean } = {}): Promise<boolean> {
    return new Promise((resolve) => this.current.set({ title, message, ...opts, resolve: (v) => resolve(v === true) }));
  }

  prompt(title: string, message: string, input: string, confirmText = 'Submit'): Promise<string | null> {
    return new Promise((resolve) =>
      this.current.set({ title, message, input, confirmText, resolve: (v) => resolve(typeof v === 'string' ? v : null) }),
    );
  }

  close(value: string | boolean): void {
    this.current()?.resolve(value);
    this.current.set(null);
  }
}
