import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'k-not-found',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink],
  template: `<div class="mx-auto max-w-xl px-4 py-24 text-center">
    <p class="font-display text-7xl font-bold text-accent">404</p>
    <h1 class="text-2xl font-bold mt-4">This page took a different career path</h1>
    <p class="text-muted mt-2">The link may be old or mistyped.</p>
    <a routerLink="/" class="btn btn-primary mt-6">Back home</a>
  </div>`,
})
export class NotFoundPage {}
