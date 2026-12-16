import { defineConfig } from '@playwright/test';

export default defineConfig({
  testDir: '../tests',
  timeout: 30000,
  retries: 1,
  reporter: [
    ['list'],
    ['html', { outputFolder: '../reports/html', open: 'never' }],
    ['json', { outputFile: '../reports/web_report.json' }],
    ['junit', { outputFile: '../reports/web_junit.xml' }],
  ],
  use: {
    baseURL: process.env.WEB_BASE_URL || 'http://localhost:5173',
    screenshot: 'only-on-failure',
    trace: 'on-first-retry',
    headless: true,
  },
});
