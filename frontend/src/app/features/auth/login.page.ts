import { ChangeDetectionStrategy, Component, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { Icon } from '../../shared/icon';

export const DEMO_ACCOUNTS = [
  { role: 'CANDIDATE', label: 'Candidate', who: 'Ayesha Rahman · full-stack developer', email: 'candidate@kormova.dev', password: 'Candidate@123', icon: 'user' },
  { role: 'EMPLOYER', label: 'Employer', who: 'Junaid Islam · Head of Talent, Nimbus Labs', email: 'employer@kormova.dev', password: 'Employer@123', icon: 'building' },
  { role: 'ADMIN', label: 'Admin', who: 'Platform moderator', email: 'admin@kormova.dev', password: 'Admin@123', icon: 'shield' },
] as const;

@Component({
  selector: 'k-login',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, RouterLink, Icon],
  template: `
    <div class="mx-auto max-w-6xl px-4 py-12 grid lg:grid-cols-2 gap-10 items-start">
      <section class="card p-8 shadow-xl">
        <h1 class="text-3xl font-bold">Welcome back</h1>
        <p class="text-muted mt-1">Sign in to see your matches, pipeline or moderation queue.</p>
        <form class="mt-6 space-y-4" (ngSubmit)="submit()">
          <div><label class="label" for="email">Email</label>
            <input id="email" class="input" type="email" autocomplete="username" [(ngModel)]="email" name="email" required /></div>
          <div><label class="label" for="password">Password</label>
            <input id="password" class="input" type="password" autocomplete="current-password" [(ngModel)]="password" name="password" required /></div>
          @if (error()) { <p class="text-sm text-neg" role="alert">{{ error() }}</p> }
          <button class="btn btn-primary w-full" type="submit" [disabled]="busy()">{{ busy() ? 'Signing in…' : 'Sign in' }}</button>
        </form>
        <p class="text-sm text-muted mt-6">New here? <a routerLink="/register" class="text-accent font-semibold">Create an account</a></p>
      </section>
      <section>
        <p class="eyebrow">One-click demo</p>
        <h2 class="text-2xl font-bold mt-1">Explore Kormova as any role</h2>
        <p class="text-muted mt-1">Rich seed data: 8 companies, 40+ jobs, 12 candidates, live pipelines, interviews and messages.</p>
        <div class="mt-6 space-y-3">
          @for (d of demos; track d.role) {
            <button type="button" class="card card-hover w-full p-5 flex items-center gap-4 text-left" (click)="demo(d.email, d.password)" [disabled]="busy()"
              [attr.data-testid]="'demo-' + d.role.toLowerCase()">
              <span class="size-12 rounded-2xl bg-accent-soft text-accent grid place-items-center"><k-icon [name]="d.icon" [size]="22" /></span>
              <span class="flex-1"><span class="block font-display font-semibold text-lg">Continue as {{ d.label }}</span>
                <span class="block text-sm text-muted">{{ d.who }}</span>
                <span class="block text-xs text-muted mt-0.5 font-mono">{{ d.email }} / {{ d.password }}</span></span>
              <k-icon name="arrow" class="text-muted" />
            </button>
          }
        </div>
      </section>
    </div>`,
})
export class LoginPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  readonly next = input<string>();
  protected readonly demos = DEMO_ACCOUNTS;
  protected readonly busy = signal(false);
  protected readonly error = signal('');
  protected email = '';
  protected password = '';

  demo(email: string, password: string): void {
    this.email = email;
    this.password = password;
    this.submit();
  }

  submit(): void {
    this.busy.set(true);
    this.error.set('');
    this.auth.login(this.email, this.password).subscribe({
      next: (res) => void this.router.navigateByUrl(this.next() || this.auth.home(res.user.role)),
      error: () => {
        this.busy.set(false);
        this.error.set('Email or password is incorrect.');
      },
    });
  }
}
