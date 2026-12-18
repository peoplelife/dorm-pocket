import assert from 'node:assert/strict';
import { createServer as createHttpServer } from 'node:http';
import { once } from 'node:events';
import { fileURLToPath } from 'node:url';
import test from 'node:test';
import { createServer } from 'vite';

test('a clean checkout forwards login and management requests to the configured backend', async () => {
	const received = [];
	const backend = createHttpServer(async (request, response) => {
		let body = '';
		for await (const chunk of request) body += chunk;
		received.push({ method: request.method, path: request.url, body });
		response.writeHead(200, { 'Content-Type': 'application/json' });
		response.end(JSON.stringify({ success: true, data: { proxied: true } }));
	});
	backend.listen(0, '127.0.0.1');
	await once(backend, 'listening');
	const previous = { api: process.env.VITE_BASE_API, target: process.env.VITE_BASE_URL };
	delete process.env.VITE_BASE_API;
	process.env.VITE_BASE_URL = `http://127.0.0.1:${backend.address().port}`;
	let frontend;
	try {
		frontend = await createServer({
			root: fileURLToPath(new URL('../', import.meta.url)),
			mode: 'development',
			logLevel: 'silent',
			server: { host: '127.0.0.1', port: 0, open: false },
			optimizeDeps: { noDiscovery: true, include: [] }
		});
		await frontend.listen();
		const origin = `http://127.0.0.1:${frontend.httpServer.address().port}`;
		const login = await fetch(`${origin}/api/v1/auth/login`, {
			method: 'POST',
			headers: { 'Content-Type': 'application/json' },
			body: '{}'
		});
		assert.equal(login.status, 200, 'login must reach the API instead of returning a Vite 404');
		assert.match(login.headers.get('content-type'), /application\/json/);
		assert.deepEqual(await login.json(), { success: true, data: { proxied: true } });
		const list = await fetch(`${origin}/api/v1/admin/products?page=1&pageSize=20`);
		assert.match(list.headers.get('content-type'), /application\/json/, 'API GET must not return the SPA HTML');
		assert.deepEqual(await list.json(), { success: true, data: { proxied: true } });
		assert.deepEqual(received, [
			{ method: 'POST', path: '/v1/auth/login', body: '{}' },
			{ method: 'GET', path: '/v1/admin/products?page=1&pageSize=20', body: '' }
		]);
	} finally {
		await frontend?.close();
		await new Promise((resolve) => backend.close(resolve));
		for (const [key, value] of [
			['VITE_BASE_API', previous.api],
			['VITE_BASE_URL', previous.target]
		]) {
			if (value === undefined) delete process.env[key];
			else process.env[key] = value;
		}
	}
});
