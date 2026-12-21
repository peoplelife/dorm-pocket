import { defineConfig } from '../app/node_modules/@playwright/test/index.mjs';
import { join } from 'node:path';
import { tmpdir } from 'node:os';

export default defineConfig({
	testDir: './tests/browser',
	outputDir: join(tmpdir(), 'dorm-admin-browser-results'),
	timeout: 30000,
	fullyParallel: false,
	workers: 1,
	reporter: 'list',
	use: { baseURL: 'http://127.0.0.1:5188', headless: true, viewport: { width: 1440, height: 960 } },
	projects: [
		{ name: 'chromium', use: { browserName: 'chromium' } },
		{ name: 'edge', use: { browserName: 'chromium', channel: 'msedge' } }
	],
	webServer: {
		command: 'pnpm exec vite --host 127.0.0.1 --port 5188 --strictPort',
		url: 'http://127.0.0.1:5188',
		reuseExistingServer: !process.env.CI,
		env: { VITE_BASE_API: '/api', VITE_API_URL: '/api', VITE_BASE_URL: 'http://127.0.0.1:8080' }
	}
});
