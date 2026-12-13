import { defineConfig, devices } from '@playwright/test';

const DEVFLOW_URL = 'http://127.0.0.1:5175';
const THESISFLOW_URL = 'http://127.0.0.1:5176';

export default defineConfig({
  testDir: './tests/e2e',
  fullyParallel: false,
  workers: 1,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 2 : 0,
  reporter: 'list',
  use: {
    browserName: 'chromium',
    baseURL: 'http://127.0.0.1:5173',
    trace: 'on-first-retry',
    screenshot: 'only-on-failure',
    reducedMotion: 'reduce',
    launchOptions: {
      args: ['--no-sandbox'],
    },
  },
  projects: [
    { name: 'iphone-15-pro', testIgnore: /(devflow|thesisflow)\.spec\.ts/, use: { ...devices['iPhone 15 Pro'] } },
    { name: 'ipad-pro-11', testIgnore: /(devflow|thesisflow)\.spec\.ts/, use: { ...devices['iPad Pro 11'] } },
    {
      name: 'devflow-iphone-15-pro',
      testMatch: /devflow\.spec\.ts/,
      use: { ...devices['iPhone 15 Pro'], baseURL: DEVFLOW_URL },
    },
    {
      name: 'devflow-ipad-pro-11',
      testMatch: /devflow\.spec\.ts/,
      use: { ...devices['iPad Pro 11'], baseURL: DEVFLOW_URL },
    },
    {
      name: 'thesisflow-iphone-15-pro',
      testMatch: /thesisflow\.spec\.ts/,
      use: { ...devices['iPhone 15 Pro'], baseURL: THESISFLOW_URL },
    },
    {
      name: 'thesisflow-ipad-pro-11',
      testMatch: /thesisflow\.spec\.ts/,
      use: { ...devices['iPad Pro 11'], baseURL: THESISFLOW_URL },
    },
  ],
  webServer: [
    {
      command: 'npm run dev -- --host 127.0.0.1',
      url: 'http://127.0.0.1:5173',
      env: { VITE_CHRONOS_APLICACAO: 'concordia' },
      reuseExistingServer: !process.env.CI,
    },
    {
      command: 'npm run dev -- --host 127.0.0.1',
      url: DEVFLOW_URL,
      env: { VITE_CHRONOS_APLICACAO: 'devflow' },
      reuseExistingServer: !process.env.CI,
    },
    {
      command: 'npm run dev -- --host 127.0.0.1',
      url: THESISFLOW_URL,
      env: { VITE_CHRONOS_APLICACAO: 'thesisflow' },
      reuseExistingServer: !process.env.CI,
    },
  ],
});
