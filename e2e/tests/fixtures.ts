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
    // Ignored: SSE reconnect noise, aborted requests on navigation, and Chrome logging a skipped view transition on rapid route changes.
    const consoleErrors = problems.console.filter(
      (t) => !allowed.some((a) => t.includes(String(a.status))) && !/EventSource|ERR_INCOMPLETE_CHUNKED|net::ERR_ABORTED|Transition was skipped/.test(t),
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

/** Signs in through the regular form (for freshly registered accounts). */
export async function formLogin(page: Page, email: string, password: string): Promise<void> {
  await page.goto('/login');
  await page.getByLabel('Email').fill(email);
  await page.getByLabel('Password').fill(password);
  await page.getByRole('button', { name: 'Sign in', exact: true }).click();
  await expect(page).not.toHaveURL(/\/login/);
}

export async function register(page: Page, opts: { name: string; email: string; password: string; company?: string }): Promise<void> {
  await page.goto('/register');
  if (opts.company) await page.getByRole('radio', { name: "I'm hiring" }).click();
  await page.getByLabel('Full name').fill(opts.name);
  await page.getByLabel('Email').fill(opts.email);
  await page.getByLabel('Password').fill(opts.password);
  if (opts.company) await page.getByLabel('Company name').fill(opts.company);
  await page.getByRole('button', { name: 'Create account' }).click();
  await expect(page).toHaveURL(opts.company ? /\/employer/ : /\/candidate/);
}

export const toast = (page: Page, text: string | RegExp) => page.getByRole('status').getByText(text);

/** AI steps can take a while on a small local model; with no model the fallback answers instantly. */
export const AI_TIMEOUT = 150_000;
