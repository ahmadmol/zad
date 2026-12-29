import { defineConfig, devices } from '@playwright/test';

const developmentUrl = 'http://127.0.0.1:4173';
const previewUrl = process.env.IHSAN_QA_URL;
const executablePath = process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE;

export default defineConfig({
  testDir: './tests',
  use: {
    baseURL: previewUrl || developmentUrl,
    timezoneId: 'UTC',
    trace: 'retain-on-failure',
    launchOptions: executablePath ? { executablePath } : {},
  },
  webServer: previewUrl ? undefined : {
    command: 'node prepare-build.mjs && node dev.mjs',
    url: developmentUrl,
  },
  projects: [
    { name: 'desktop', use: { ...devices['Desktop Chrome'] } },
    { name: 'mobile', use: { ...devices['Pixel 7'] } },
  ],
});
