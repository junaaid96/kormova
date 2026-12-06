import { AI_TIMEOUT, demoLogin, expect, formLogin, logout, register, settle, test, toast, uid } from './fixtures';

/**
 * The whole hiring story through the browser, with fresh accounts so it can run repeatedly:
 * an unverified employer posts a job with the AI writer → an admin approves it → a candidate uploads and parses a
 * resume, sees the explainable match, saves and applies with an AI cover letter, uses the career coach →
 * the employer moves the card on the kanban, books an interview and messages → the candidate replies.
 */
test.describe.configure({ mode: 'serial' });

const id = uid();
const employer = { name: `Tania ${id}`, email: `tania.${id.toLowerCase()}@example.com`, password: 'Secret123', company: `Bluewave ${id}` };
const candidate = { name: `Sabbir ${id}`, email: `sabbir.${id.toLowerCase()}@example.com`, password: 'Secret123' };
const jobTitle = `Kotlin Platform Engineer ${id}`;

const RESUME = `Sabbir Hossain
Senior Backend Engineer
sabbir@example.com | +880 1711 000000 | Dhaka, Bangladesh
https://github.com/sabbir

SUMMARY
Backend engineer with 6 years of experience building payment APIs in Kotlin, Java, Spring Boot and PostgreSQL.

SKILLS
Kotlin, Java, Spring Boot, PostgreSQL, Kafka, Docker, Kubernetes, AWS

EXPERIENCE
Senior Backend Engineer, Paylane  2021 - Present
Led the payments platform and cut latency by 40%.
`;

test('unverified employer posts a job with the AI writer and bias check', async ({ page, problems }) => {
  test.setTimeout(AI_TIMEOUT + 60_000);
  void problems;
  await register(page, employer);
  await page.goto('/employer/jobs/new');
  await page.getByLabel('Job title').fill(jobTitle);
  await page.locator('#location').fill('Remote');
  await page.locator('#mode').selectOption({ label: 'Remote' });
  await page.locator('#skills').fill('Kotlin');
  await page.locator('#skills').press('Enter');
  await page.locator('#skills').fill('PostgreSQL');
  await page.locator('#skills').press('Enter');
  await page.getByTestId('ai-write').click();
  await expect(page.getByTestId('job-description')).not.toHaveValue('', { timeout: AI_TIMEOUT });
  await expect(page.getByTestId('bias-panel')).toContainText(/\d+/);
  await page.locator('#smin').fill('3500');
  await page.locator('#smax').fill('5000');
  await page.getByTestId('publish-job').click();
  await expect(toast(page, 'Submitted for moderation')).toBeVisible();
  await expect(page.getByTestId('employer-job').filter({ hasText: jobTitle })).toContainText(/review/i);
});

test('admin approves the pending job', async ({ page, problems }) => {
  void problems;
  await demoLogin(page, 'admin');
  await page.goto('/admin/moderation');
  const card = page.getByTestId('pending-job').filter({ hasText: jobTitle });
  await expect(card).toBeVisible();
  await card.getByTestId('approve').click();
  await expect(toast(page, 'is live')).toBeVisible();
  await expect(card).toHaveCount(0);
});

test('candidate parses a resume, checks the match, saves and applies with an AI cover letter', async ({ page, problems }) => {
  test.setTimeout(3 * AI_TIMEOUT);
  void problems;
  await register(page, candidate);
  await page.goto('/candidate/profile');
  await settle(page);
  await page.getByTestId('resume-input').setInputFiles({ name: 'sabbir-resume.txt', mimeType: 'text/plain', buffer: Buffer.from(RESUME) });
  await expect(page.getByTestId('apply-parsed')).toBeVisible({ timeout: AI_TIMEOUT });
  await page.getByTestId('apply-parsed').click();
  await page.getByTestId('save-profile').click();
  await expect(toast(page, /saved/i)).toBeVisible();
  await page.reload();
  await expect(page.getByText('Kotlin').first()).toBeVisible();

  await page.goto('/jobs');
  await page.getByTestId('search-q').fill(jobTitle);
  await page.getByTestId('search-q').press('Enter');
  await settle(page);
  await page.getByTestId('job-card').filter({ hasText: jobTitle }).locator('h3 a').click();
  await expect(page.locator('h1')).toHaveText(jobTitle);
  await expect(page.getByTestId('match-panel')).toContainText(/match/i, { timeout: AI_TIMEOUT });
  await page.getByRole('button', { name: 'Save', exact: true }).click();
  await expect(page.getByRole('button', { name: 'Saved', exact: true })).toBeVisible();

  await page.getByTestId('apply').click();
  await page.getByTestId('draft-cover').click();
  await expect(page.locator('#cover')).not.toHaveValue('', { timeout: AI_TIMEOUT });
  await page.getByTestId('submit-application').click();
  await expect(toast(page, 'Application sent')).toBeVisible();

  await page.goto('/candidate/saved');
  await expect(page.getByTestId('job-card').filter({ hasText: jobTitle })).toBeVisible();
  await page.goto('/candidate/applications');
  await expect(page.getByTestId('application').filter({ hasText: jobTitle })).toContainText('Applied');
});

test('candidate uses the AI career coach', async ({ page, problems }) => {
  test.setTimeout(3 * AI_TIMEOUT);
  void problems;
  await formLogin(page, candidate.email, candidate.password);
  await page.goto('/candidate/career');
  await settle(page);
  await page.getByTestId('career-job').locator('option', { hasText: jobTitle }).waitFor({ state: 'attached' });
  const value = await page.getByTestId('career-job').locator('option', { hasText: jobTitle }).getAttribute('value');
  for (const [tab, result] of [['Skill-gap', 'gap-result'], ['Mock interview', 'interview-result'], ['Cover letter', 'letter-result']] as const) {
    await page.getByRole('tab', { name: new RegExp(tab) }).click();
    await page.getByTestId('career-job').selectOption(value!);
    await page.getByTestId('career-run').click();
    await expect(page.getByTestId(result)).toBeVisible({ timeout: AI_TIMEOUT });
  }
});

test('employer moves the applicant, books an interview and sends a message', async ({ page, problems }) => {
  void problems;
  await formLogin(page, employer.email, employer.password);
  await page.goto('/employer/jobs');
  await page.getByTestId('employer-job').filter({ hasText: jobTitle }).getByRole('link', { name: 'Pipeline' }).click();
  const card = page.getByTestId('kanban-card').filter({ hasText: 'Sabbir' });
  await expect(card).toBeVisible();
  await card.click();
  await page.getByTestId('move-screening').click();
  await expect(page.getByTestId('move-interview')).toBeVisible();
  await page.getByLabel('Interview title').fill('Technical interview');
  const when = new Date(Date.now() + 3 * 86_400_000);
  when.setMinutes(0, 0, 0);
  const local = new Date(when.getTime() - when.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
  await page.getByLabel('Date and time').fill(local);
  await page.getByLabel('Location').fill('https://meet.example.com/kormova');
  await page.getByTestId('schedule-interview').click();
  await expect(page.getByText(/Technical interview —/)).toBeVisible();
  await page.getByRole('link', { name: 'Message', exact: true }).click();
  await expect(page).toHaveURL(/\/messages\?thread=\d+/);
  await page.getByTestId('message-input').fill('Hi Sabbir, looking forward to our chat!');
  await page.getByRole('button', { name: 'Send' }).click();
  await expect(page.locator('p', { hasText: 'looking forward to our chat' })).toBeVisible();
  await logout(page);
});

test('candidate sees the stage change, the interview and replies', async ({ page, problems }) => {
  void problems;
  await formLogin(page, candidate.email, candidate.password);
  await expect(page.getByTestId('bell')).toHaveAttribute('aria-label', /[1-9]\d* unread/);
  await page.goto('/candidate/applications');
  await expect(page.getByTestId('application').filter({ hasText: jobTitle })).toContainText(/Interview|Screening/);
  await page.goto('/candidate/interviews');
  await expect(page.getByText('Technical interview').first()).toBeVisible();
  await page.goto('/messages');
  await page.getByTestId('thread').filter({ hasText: jobTitle }).click();
  await expect(page.locator('p', { hasText: 'looking forward to our chat' })).toBeVisible();
  await page.getByTestId('message-input').fill('Thanks, see you then!');
  await page.getByRole('button', { name: 'Send' }).click();
  await expect(page.locator('p', { hasText: 'see you then' })).toBeVisible();
});
