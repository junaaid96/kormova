import { Page, expect, test as base } from '@playwright/test';

export type DemoRole = 'candidate' | 'employer' | 'admin';

export interface Problems {
  console: string[];
  http: string[];
  /** HTTP statuses a test deliberately provokes (e.g. a 409 on a duplicate application). */
  allow: (status: number, urlPart: string) => void;
}

/** Every test fails if the browser logs a console error, throws, or an API call returns an unexpected error status. */
export const test = base.extend<{ problems: Problems }>({
  problems: async ({ page }, use) => {
    const allowed: { status: number; urlPart: string }[] = [];
    const problems: Problems = { console: [], http: [], allow: (status, urlPart) => allowed.push({ status, urlPart }) };
    page.on('console', (msg) => {
      if (msg.type() === 'error') problems.console.push(msg.text());
    });
    page.on('pageerror', (err) => problems.console.push(`pageerror: ${err.message}`));
    page.on('response', (res) => {
      const url = res.url();
      if (!url.includes('/api/') || res.status() < 400) return;
      if (allowed.some((a) => a.status === res.status() && url.includes(a.urlPart))) return;
      problems.http.push(`${res.status()} ${res.request().method()} ${url}`);
    });
    await use(problems);
    const consoleErrors = problems.console.filter(
      (t) => !allowed.some((a) => t.includes(String(a.status))) && !/EventSource|ERR_INCOMPLETE_CHUNKED|net::ERR_ABORTED/.test(t),
    );
    expect(consoleErrors, 'console errors').toEqual([]);
    expect(problems.http, 'unexpected API errors').toEqual([]);
  },
});

export { expect };

const HOME: Record<DemoRole, RegExp> = { candidate: /\/candidate$/, employer: /\/employer$/, admin: /\/admin$/ };

/** Signs in with the one-click demo button for a role (the same path a visitor uses). */
export async function demoLogin(page: Page, role: DemoRole): Promise<void> {
  await page.goto('/login');
  await page.getByTestId(`demo-${role}`).click();
  await expect(page).toHaveURL(HOME[role]);
  await expect(page.locator('h1').first()).toBeVisible();
}

export async function logout(page: Page): Promise<void> {
  await page.getByTestId('user-menu').click();
  await page.getByRole('menuitem', { name: 'Sign out' }).click();
  await expect(page).toHaveURL(/\/login/);
}

/** Waits for in-flight requests and skeleton loaders to finish. */
export async function settle(page: Page): Promise<void> {
  await page.waitForLoadState('networkidle').catch(() => undefined);
  await expect(page.locator('.skeleton')).toHaveCount(0, { timeout: 30_000 });
}

export function uid(): string {
  return Date.now().toString(36).slice(-5).toUpperCase();
}
