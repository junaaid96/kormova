import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Icon } from '../../shared/icon';

export interface NavItem {
  path: string;
  label: string;
  icon: string;
  exact?: boolean;
}

/** Sidebar layout for the candidate, employer and admin areas (collapses into a scrollable tab bar on mobile). */
@Component({
  selector: 'k-dash-layout',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, RouterLinkActive, RouterOutlet, Icon],
  template: `
    <div class="mx-auto max-w-7xl px-4 py-6 lg:grid lg:grid-cols-[220px_1fr] gap-8">
      <aside class="mb-6 lg:mb-0">
        <p class="eyebrow px-3 mb-2 hidden lg:block">{{ title() }}</p>
        <nav class="flex lg:flex-col gap-1 overflow-x-auto lg:sticky lg:top-24" [attr.aria-label]="title()">
          @for (item of nav(); track item.path) {
            <a [routerLink]="item.path" routerLinkActive="!bg-accent-soft !text-accent" [routerLinkActiveOptions]="{ exact: !!item.exact }"
              class="flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-semibold text-muted hover:text-ink hover:bg-surface-2 whitespace-nowrap">
              <k-icon [name]="item.icon" [size]="17" /> {{ item.label }}
            </a>
          }
        </nav>
      </aside>
      <section class="min-w-0"><router-outlet /></section>
    </div>`,
})
export class DashLayout {
  readonly title = input('');
  readonly nav = input<NavItem[]>([]);
}
