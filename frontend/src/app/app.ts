import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { Header } from './core/layout/header';
import { ConfirmHost, Toasts } from './core/layout/overlays';
import { LiveService } from './core/state/live.service';

@Component({
  selector: 'app-root',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterOutlet, RouterLink, Header, Toasts, ConfirmHost],
  template: `
    <k-header />
    <main id="main" class="min-h-[calc(100vh-4rem)]"><router-outlet /></main>
    <footer class="border-t border-line mt-16">
      <div class="mx-auto max-w-7xl px-4 py-8 flex flex-col sm:flex-row gap-4 justify-between text-sm text-muted">
        <p><span class="font-display font-bold text-ink">Kormova</span> · kormo (কর্ম) means work. Built with Spring Boot, Spring AI and Angular.</p>
        <nav class="flex gap-4" aria-label="Footer">
          <a routerLink="/jobs" class="hover:text-ink">Jobs</a>
          <a routerLink="/companies" class="hover:text-ink">Companies</a>
          <a routerLink="/salaries" class="hover:text-ink">Salaries</a>
          <a href="https://github.com/junaaid96/kormova" class="hover:text-ink" rel="noopener" target="_blank">GitHub</a>
        </nav>
      </div>
    </footer>
    <k-toasts />
    <k-confirm-host />
  `,
})
export class App {
  // Eagerly start the live (SSE) connection whenever someone is signed in.
  protected readonly live = inject(LiveService);
}
