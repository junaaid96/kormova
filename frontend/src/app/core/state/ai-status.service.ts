import { Injectable, inject, signal } from '@angular/core';
import { AiApi } from '../api/ai.api';
import { AiStatus } from '../api/models';

/** Cached AI availability so pages can label results as "AI" or "smart fallback". */
@Injectable({ providedIn: 'root' })
export class AiStatusService {
  private readonly api = inject(AiApi);
  readonly status = signal<AiStatus | null>(null);
  private loaded = false;

  load(): void {
    if (this.loaded) return;
    this.loaded = true;
    this.api.status().subscribe({ next: (s) => this.status.set(s), error: () => (this.loaded = false) });
  }
}
