import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../auth/auth.service';
import { ThemeService } from '../state/theme.service';
import { Icon } from '../../shared/icon';
import { Avatar } from '../../shared/ui';
import { NotificationBell } from './notification-bell';

@Component({
  selector: 'k-header',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, RouterLinkActive, Icon, Avatar, NotificationBell],
  template: `
    <header class="sticky top-0 z-40 border-b border-line bg-bg/85 backdrop-blur">
      <div class="mx-auto max-w-7xl px-4 h-16 flex items-center gap-6">
        <a routerLink="/" class="flex items-center gap-2 font-display font-bold text-xl" aria-label="Kormova home">
          <img src="favicon.svg" alt="" class="size-8" /> Kormova
        </a>
        <nav class="hidden md:flex items-center gap-1 text-sm font-semibold" aria-label="Main">
          @for (l of links; track l.path) {
            <a [routerLink]="l.path" routerLinkActive="!text-ink bg-surface-2" class="px-3 py-2 rounded-full text-muted hover:text-ink">{{ l.label }}</a>
          }
        </nav>
        <div class="ml-auto flex items-center gap-1">
          <button class="btn-icon" type="button" (click)="theme.toggle()" [attr.aria-label]="theme.dark() ? 'Switch to light mode' : 'Switch to dark mode'">
            <k-icon [name]="theme.dark() ? 'sun' : 'moon'" />
          </button>
          @if (auth.user(); as u) {
            <a class="btn-icon" routerLink="/messages" aria-label="Messages"><k-icon name="chat" /></a>
            <k-notification-bell />
            <div class="relative">
              <button type="button" class="flex items-center gap-2 rounded-full pl-1 pr-3 h-10 hover:bg-surface-2" (click)="menu.set(!menu())"
                [attr.aria-expanded]="menu()" aria-haspopup="menu" data-testid="user-menu">
                <k-avatar [name]="u.fullName" [color]="u.avatarColor" [size]="32" />
                <span class="hidden sm:block text-sm font-semibold">{{ u.fullName.split(' ')[0] }}</span>
              </button>
              @if (menu()) {
                <div class="absolute right-0 mt-2 w-60 card shadow-xl p-2 animate-rise" role="menu" tabindex="-1" (click)="menu.set(false)" (keydown.escape)="menu.set(false)">
                  <div class="px-3 py-2 border-b border-line mb-1">
                    <p class="font-semibold text-sm">{{ u.fullName }}</p>
                    <p class="text-xs text-muted">{{ u.email }} · {{ roleLabel() }}</p>
                  </div>
                  <a role="menuitem" class="flex items-center gap-2 px-3 py-2 rounded-lg text-sm hover:bg-surface-2" [routerLink]="auth.home()"><k-icon name="home" [size]="16" /> Dashboard</a>
                  <button role="menuitem" type="button" class="w-full flex items-center gap-2 px-3 py-2 rounded-lg text-sm hover:bg-surface-2 text-neg" (click)="auth.logout()">
                    <k-icon name="logout" [size]="16" /> Sign out</button>
                </div>
              }
            </div>
          } @else {
            <a routerLink="/login" class="btn btn-ghost btn-sm">Sign in</a>
            <a routerLink="/register" class="btn btn-primary btn-sm hidden sm:inline-flex">Get started</a>
          }
          <button class="btn-icon md:hidden" type="button" (click)="mobile.set(!mobile())" aria-label="Open menu" [attr.aria-expanded]="mobile()"><k-icon name="menu" /></button>
        </div>
      </div>
      @if (mobile()) {
        <nav class="md:hidden border-t border-line px-4 py-2 flex flex-col" aria-label="Mobile" tabindex="-1" (click)="mobile.set(false)" (keydown.escape)="mobile.set(false)">
          @for (l of links; track l.path) { <a [routerLink]="l.path" class="py-2 font-semibold">{{ l.label }}</a> }
          @if (auth.user()) { <a [routerLink]="auth.home()" class="py-2 font-semibold text-accent">Dashboard</a> }
        </nav>
      }
    </header>`,
})
export class Header {
  protected readonly auth = inject(AuthService);
  protected readonly theme = inject(ThemeService);
  protected readonly router = inject(Router);
  protected readonly menu = signal(false);
  protected readonly mobile = signal(false);
  protected readonly links = [
    { path: '/jobs', label: 'Find jobs' },
    { path: '/companies', label: 'Companies' },
    { path: '/salaries', label: 'Salary insights' },
  ];
  protected readonly roleLabel = computed(() => {
    const r = this.auth.role();
    return r ? r.charAt(0) + r.slice(1).toLowerCase() : '';
  });
}
