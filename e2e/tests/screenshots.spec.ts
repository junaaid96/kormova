import { Page } from '@playwright/test';
import { AI_TIMEOUT, demoLogin, expect, settle, test } from './fixtures';

/**
 * README screenshots: `SCREENSHOTS=1 npx playwright test screenshots` on a freshly seeded database
 * (ideally with Ollama running so AI panels show real model output). Writes docs/screenshots/*.png.
 */
test.describe.configure({ mode: 'serial' });
test.setTimeout(4 * AI_TIMEOUT);

const DIR = '../docs/screenshots';
const shot = async (page: Page, name: string, fullPage = false) => {
  await settle(page);
  await page.waitForTimeout(400);
  await page.screenshot({ path: `${DIR}/${name}.png`, fullPage });
};

const RESUME = `Ayesha Rahman
Full-stack Developer
ayesha.rahman@example.com | +880 1711 222333 | Dhaka, Bangladesh
https://github.com/ayesharahman · https://linkedin.com/in/ayesharahman

SUMMARY
Full-stack developer with 5 years of experience shipping Angular and Spring Boot products for fintech teams.

SKILLS
Java, Spring Boot, Angular, TypeScript, PostgreSQL, Docker, AWS, REST APIs

EXPERIENCE
Senior Software Engineer, Paylane  2022 - Present
Built a merchant dashboard used by 20k merchants and cut page load time by 45%.
Software Engineer, Nimbus Labs  2019 - 2022
Developed REST APIs in Spring Boot and Angular admin tools.

EDUCATION
BSc in Computer Science and Engineering, BUET  2015 - 2019
`;

test('public pages', async ({ page }) => {
  await page.goto('/');
  await shot(page, '01-home');
  await page.goto('/login');
  await shot(page, '02-login-demo-accounts');
  await page.goto('/salaries');
  await shot(page, '15-salary-insights');
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto('/jobs');
  await shot(page, '18-mobile-search');
});

test('candidate experience', async ({ page }) => {
  await demoLogin(page, 'candidate');
  await shot(page, '03-candidate-dashboard');
  await page.goto('/jobs?q=engineer');
  await shot(page, '04-search-facets-match-scores');

  await page.goto('/jobs/senior-backend-engineer-java-nimbus-labs');
  await expect(page.getByTestId('match-panel').getByText('Your match')).toBeVisible({ timeout: AI_TIMEOUT });
  await page.waitForTimeout(1500);
  await shot(page, '05-job-semantic-match-explained');

  await page.goto('/jobs/staff-software-engineer-payments-paylane');
  await settle(page);
  if (await page.getByTestId('apply').isVisible()) {
    await page.getByTestId('apply').click();
    await page.getByTestId('draft-cover').click();
    await expect(page.locator('#cover')).not.toHaveValue('', { timeout: AI_TIMEOUT });
    await shot(page, '06-ai-cover-letter');
    await page.keyboard.press('Escape');
  }

  await page.goto('/candidate/profile');
  await settle(page);
  await page.getByTestId('resume-input').setInputFiles({ name: 'ayesha-rahman-resume.txt', mimeType: 'text/plain', buffer: Buffer.from(RESUME) });
  await expect(page.getByTestId('apply-parsed')).toBeVisible({ timeout: AI_TIMEOUT });
  await shot(page, '07-ai-resume-parsing');
  await page.keyboard.press('Escape');

  await page.goto('/candidate/career');
  await settle(page);
  const value = await page.getByTestId('career-job').locator('option', { hasText: 'Senior Backend Engineer' }).first().getAttribute('value');
  await page.getByTestId('career-job').selectOption(value!);
  await page.getByTestId('career-run').click();
  await expect(page.getByTestId('gap-result')).toBeVisible({ timeout: AI_TIMEOUT });
  await shot(page, '08-ai-skill-gap-plan');
  await page.getByRole('tab', { name: /Mock interview/ }).click();
  await page.getByTestId('career-job').selectOption(value!);
  await page.getByTestId('career-run').click();
  await expect(page.getByTestId('interview-result')).toBeVisible({ timeout: AI_TIMEOUT });
  await shot(page, '09-ai-mock-interview');

  await page.goto('/candidate/applications');
  await shot(page, '10-candidate-applications');
  await page.goto('/messages');
  await shot(page, '16-messaging');
});

test('employer experience', async ({ page }) => {
  await demoLogin(page, 'employer');
  await shot(page, '11-employer-analytics');

  await page.goto('/employer/jobs');
  await settle(page);
  const counts = await page.getByTestId('employer-job').evaluateAll((cards) =>
    cards.map((c) => Number(c.querySelector('.font-display.text-xl')?.textContent ?? 0)));
  const best = counts.indexOf(Math.max(...counts));
  await page.getByTestId('employer-job').nth(best).getByRole('link', { name: 'Pipeline' }).click();
  await expect(page.getByTestId('kanban-card').first()).toBeVisible();
  await shot(page, '12-kanban-ats');
  await page.getByTestId('talent-tab').click();
  await expect(page.getByTestId('talent-card').first()).toBeVisible({ timeout: AI_TIMEOUT });
  await shot(page, '13-ai-talent-matching');

  await page.goto('/employer/jobs/new');
  await page.getByLabel('Job title').fill('Senior Data Engineer');
  await page.locator('#location').fill('Dhaka, Bangladesh');
  for (const s of ['Python', 'SQL', 'Airflow']) {
    await page.locator('#skills').fill(s);
    await page.locator('#skills').press('Enter');
  }
  await page.getByTestId('ai-write').click();
  await expect(page.getByTestId('job-description')).not.toHaveValue('', { timeout: AI_TIMEOUT });
  await page.getByTestId('job-description').fill(
    (await page.getByTestId('job-description').inputValue()) + '\nWe want a young, aggressive rockstar who can dominate. He will own the stack.');
  await expect(page.getByTestId('bias-panel')).toContainText(/rockstar|aggressive/i, { timeout: 10_000 });
  await page.getByTestId('job-description').scrollIntoViewIfNeeded();
  await page.mouse.wheel(0, -250);
  await page.waitForTimeout(800);
  await shot(page, '14-ai-job-writer-bias-check');
});

test('admin and dark mode', async ({ page }) => {
  await demoLogin(page, 'admin');
  await shot(page, '17-admin-analytics');
  await page.goto('/admin/moderation');
  await shot(page, '19-admin-moderation');
  await page.getByRole('button', { name: 'Switch to dark mode' }).click();
  await page.goto('/jobs');
  await shot(page, '20-dark-mode');
  await page.getByRole('button', { name: 'Switch to light mode' }).click();
});
