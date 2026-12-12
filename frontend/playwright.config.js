import { defineConfig } from '@playwright/test';

const url = process.env.RESERVA_E2E_DB_URL || '';
if (!/^jdbc:postgresql:\/\/(127\.0\.0\.1|localhost):\d+\/reserva_e2e$/.test(url)) {
  throw new Error('RESERVA_E2E_DB_URL doit cibler exclusivement la base locale reserva_e2e.');
}
export default defineConfig({
  testDir: './tests', timeout: 90_000, expect: { timeout: 10_000 }, workers: 1,
  reporter: 'list', use: { baseURL: 'http://127.0.0.1:5179', trace: 'off',
    launchOptions: process.env.E2E_CHROMIUM ? { executablePath: process.env.E2E_CHROMIUM, args: ['--no-sandbox', '--disable-dev-shm-usage'] } : {}  },
  webServer: [
    { command: 'java -Xmx160m -jar target/reserva-api-0.1.0-SNAPSHOT.jar', cwd: '../backend', url: 'http://127.0.0.1:8092/api/health', timeout: 180_000,
      reuseExistingServer: false, env: { ...process.env, PORT: '8092', SPRING_PROFILES_ACTIVE: 'demo', RESERVA_DB_URL: url, RESERVA_DB_USER: process.env.RESERVA_E2E_DB_USER || 'reserva', RESERVA_DB_PASSWORD: process.env.RESERVA_E2E_DB_PASSWORD || '' } },
    { command: 'npm run dev -- --port 5179 --strictPort', url: 'http://127.0.0.1:5179', timeout: 60_000,
      reuseExistingServer: false, env: { ...process.env, API_PROXY_TARGET: 'http://127.0.0.1:8092' } }
  ]
});
