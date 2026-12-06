import { ChangeDetectionStrategy, Component, inject, input, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Role } from '../../core/api/models';
import { AuthService } from '../../core/auth/auth.service';
import { Icon } from '../../shared/icon';

@Component({
  selector: 'k-register',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, RouterLink, Icon],
  template: `
    <div class="mx-auto max-w-lg px-4 py-12">
      <section class="card p-8 shadow-xl">
        <h1 class="text-3xl font-bold">Create your account</h1>
        <div class="mt-6 grid grid-cols-2 gap-2 p-1 rounded-full bg-surface-2" role="radiogroup" aria-label="Account type">
          @for (r of roles; track r.value) {
            <button type="button" role="radio" [attr.aria-checked]="role() === r.value" class="h-10 rounded-full text-sm font-semibold flex items-center justify-center gap-2"
              [class]="role() === r.value ? 'bg-surface shadow text-ink' : 'text-muted'" (click)="role.set(r.value)"><k-icon [name]="r.icon" [size]="16" />{{ r.label }}</button>
          }
        </div>
        <form class="mt-6 space-y-4" (ngSubmit)="submit()" #f="ngForm">
          <div><label class="label" for="name">Full name</label><input id="name" class="input" [(ngModel)]="fullName" name="fullName" required minlength="2" autocomplete="name" /></div>
          <div><label class="label" for="email">Email</label><input id="email" class="input" type="email" [(ngModel)]="email" name="email" required email autocomplete="email" /></div>
          <div><label class="label" for="password">Password</label>
            <input id="password" class="input" type="password" [(ngModel)]="password" name="password" required minlength="8" autocomplete="new-password" />
            <p class="text-xs text-muted mt-1">At least 8 characters.</p></div>
          @if (role() === 'EMPLOYER') {
            <div><label class="label" for="company">Company name</label><input id="company" class="input" [(ngModel)]="companyName" name="companyName" required /></div>
            <p class="text-xs text-muted">New companies start unverified: their jobs go through moderation until an admin verifies them.</p>
          }
          <button class="btn btn-primary w-full" type="submit" [disabled]="busy() || f.invalid">{{ busy() ? 'Creating…' : 'Create account' }}</button>
        </form>
        <p class="text-sm text-muted mt-6">Already have an account? <a routerLink="/login" class="text-accent font-semibold">Sign in</a></p>
      </section>
    </div>`,
})
export class RegisterPage implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  // eslint-disable-next-line @angular-eslint/no-input-rename -- bound from the ?role= query parameter
  readonly roleParam = input<string>(undefined, { alias: 'role' });
  protected readonly role = signal<Role>('CANDIDATE');
  protected readonly busy = signal(false);
  protected readonly roles: { value: Role; label: string; icon: string }[] = [
    { value: 'CANDIDATE', label: "I'm job hunting", icon: 'user' },
    { value: 'EMPLOYER', label: "I'm hiring", icon: 'building' },
  ];
  protected fullName = '';
  protected email = '';
  protected password = '';
  protected companyName = '';

  ngOnInit(): void {
    if (this.roleParam() === 'EMPLOYER') this.role.set('EMPLOYER');
  }

  submit(): void {
    this.busy.set(true);
    this.auth
      .register({ fullName: this.fullName, email: this.email, password: this.password, role: this.role(), companyName: this.role() === 'EMPLOYER' ? this.companyName : undefined })
      .subscribe({
        next: (res) => void this.router.navigateByUrl(res.user.role === 'CANDIDATE' ? '/candidate/profile' : this.auth.home(res.user.role)),
        error: () => this.busy.set(false),
      });
  }
}
