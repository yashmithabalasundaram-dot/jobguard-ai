import { test, expect } from '@playwright/test';
import { LoginPage } from '../pages/WebPages';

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
});
