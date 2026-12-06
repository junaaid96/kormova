import { defineConfig, devices } from '@playwright/test';

/**
 * Browser-driven end-to-end tests. Expects the API on :8082 (demo data seeded) and `ng serve --port 4202`
 * (or `docker compose up`, which serves the app on :4202). Run: `cd e2e && npm test`.
 */
export default defineConfig({
  testDir: './tests',
  testIgnore: process.env['SCREENSHOTS'] ? [] : ['**/screenshots.spec.ts'],
  fullyParallel: false,
  workers: 1,
  retries: 0,
  timeout: 90_000,
  expect: { timeout: 15_000 },
  reporter: [['list']],
  use: {
    baseURL: process.env['E2E_BASE_URL'] ?? 'http://localhost:4202',
    viewport: { width: 1440, height: 900 },
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'], viewport: { width: 1440, height: 900 } } }],
});
