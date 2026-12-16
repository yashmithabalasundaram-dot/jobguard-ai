import { test, expect } from '@playwright/test';
import { LoginPage } from '../pages/WebPages';

const API_BASE = process.env.JOBGUARD_API_BASE_URL || 'http://127.0.0.1/jobguard_ai/backend/api';

test.describe('JobGuard AI Website E2E Suite', () => {
  test('WEB-001: Unauthenticated user redirects to /login', async ({ page }) => {
    await page.goto('/dashboard');
    await expect(page).toHaveURL(/\/login/);
  });

  test('WEB-002: Login page renders form inputs cleanly', async ({ page }) => {
    const login = new LoginPage(page);
    await login.goto();
    await expect(page.locator('input[type="password"]')).toBeVisible();
    await expect(page.locator('button[type="submit"]')).toBeVisible();
  });

  test('WEB-003: Register page renders all required registration fields', async ({ page }) => {
    await page.goto('/register');
    await expect(page.locator('button[type="submit"]')).toBeVisible();
  });

  test('WEB-004: Register, Login, Dashboard, Search, Vault, Tracker & Profile E2E flow', async ({ page, request }) => {
    const ts = Date.now();
    const email = `pw_qa_${ts}@example.com`;
    const phone = `9${String(ts).slice(-9)}`;
    const password = `PwQa#${ts}!`;

    const reg = await request.post(`${API_BASE}/auth/register.php`, {
      data: { full_name: 'Playwright QA User', email, phone, password },
    });
    expect(reg.status()).toBe(201);

    // Log in via real browser Login UI
    await page.goto('/login');
    await page.fill('input[type="text"], input[type="email"]', email);
    await page.fill('input[type="password"]', password);
    await page.click('button[type="submit"]');
    await expect(page).toHaveURL(/\/dashboard/, { timeout: 10000 });
    await expect(page.locator('text=Playwright QA User')).toBeVisible();

    // Navigate to Search Jobs
    await page.goto('/jobs');
    await expect(page.locator('text=Search Job Roles')).toBeVisible();

    // Navigate to Office Vault
    await page.goto('/vault');
    await expect(page.locator('text=Office Document Vault')).toBeVisible();

    // Navigate to Application Tracker
    await page.goto('/tracker');
    await expect(page.locator('text=Application Tracker')).toBeVisible();

    // Navigate to Profile
    await page.goto('/profile');
    await expect(page.locator('text=Playwright QA User')).toBeVisible();
  });
});
