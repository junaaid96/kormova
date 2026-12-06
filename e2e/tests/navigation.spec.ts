import { expect, demoLogin, logout, settle, test } from './fixtures';

const PUBLIC = ['/', '/jobs', '/companies', '/salaries', '/login', '/register'];
const AREAS = {
  candidate: ['/candidate', '/candidate/profile', '/candidate/applications', '/candidate/saved', '/candidate/alerts', '/candidate/interviews', '/candidate/career', '/messages'],
  employer: ['/employer', '/employer/jobs', '/employer/jobs/new', '/employer/interviews', '/employer/company', '/messages'],
  admin: ['/admin', '/admin/moderation', '/admin/reports', '/admin/users', '/admin/companies'],
} as const;

test('public pages render without errors', async ({ page, problems }) => {
  void problems;
  for (const path of PUBLIC) {
    await page.goto(path);
    await expect(page.locator('h1').first()).toBeVisible();
    await settle(page);
  }
});

test('a job page has SEO metadata and JSON-LD', async ({ page, problems }) => {
  void problems;
  await page.goto('/jobs');
  await settle(page);
  await page.getByTestId('job-card').first().locator('h3 a').click();
  await expect(page).toHaveURL(/\/jobs\/.+/);
  await expect(page.locator('h1')).toBeVisible();
  await expect(page).toHaveTitle(/ at .+ · Kormova/);
  const ld = await page.locator('#kormova-jsonld').textContent();
  expect(JSON.parse(ld ?? '{}')['@type']).toBe('JobPosting');
});

for (const role of ['candidate', 'employer', 'admin'] as const) {
  test(`${role} area pages render`, async ({ page, problems }) => {
    void problems;
    await demoLogin(page, role);
    for (const path of AREAS[role]) {
      await page.goto(path);
      await expect(page.locator('h1').first()).toBeVisible();
      await settle(page);
    }
    await logout(page);
  });
}

test('role guards redirect to the right home', async ({ page, problems }) => {
  void problems;
  await page.goto('/employer');
  await expect(page).toHaveURL(/\/login\?next=%2Femployer/);
  await demoLogin(page, 'candidate');
  await page.goto('/admin');
  await expect(page).toHaveURL(/\/candidate$/);
});

test('unknown routes show the 404 page', async ({ page, problems }) => {
  void problems;
  await page.goto('/definitely-not-here');
  await expect(page.getByText('404')).toBeVisible();
});
