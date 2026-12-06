import { Injectable, signal } from '@angular/core';

const KEY = 'kormova.theme';

@Injectable({ providedIn: 'root' })
export class ThemeService {
  readonly dark = signal(typeof document !== 'undefined' && document.documentElement.classList.contains('dark'));

  toggle(): void {
    const next = !this.dark();
    this.dark.set(next);
    document.documentElement.classList.toggle('dark', next);
    localStorage.setItem(KEY, next ? 'dark' : 'light');
  }
}
