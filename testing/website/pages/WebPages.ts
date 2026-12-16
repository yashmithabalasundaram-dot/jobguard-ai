import { Page } from '@playwright/test';

export class LoginPage {
  constructor(private page: Page) {}
  async goto() { await this.page.goto('/login'); }
  async login(email: string, password: string) {
    await this.page.fill('input[type="email"], input[name="email"]', email);
    await this.page.fill('input[type="password"]', password);
    await this.page.click('button[type="submit"]');
  }
}

export class VaultPage {
  constructor(private page: Page) {}
  async goto() { await this.page.goto('/vault'); }
}

export class JobsPage {
  constructor(private page: Page) {}
  async goto() { await this.page.goto('/jobs'); }
}
