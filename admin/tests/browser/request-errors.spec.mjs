import { test, expect } from '../../../app/node_modules/@playwright/test/index.mjs';

const at = '2026-12-14T02:00:00Z';
const ok = (data) => ({ success: true, code: 0, message: '成功', data, traceId: 'request-errors-test' });
const pageOf = (list) => ({ list, pagination: { page: 1, pageSize: 20, total: list.length, totalPages: list.length ? 1 : 0 } });
const category = { id: '1', name: '恢复后的分类', iconUrl: null, sortOrder: 0, enabled: true, createdAt: at, updatedAt: at };

async function prepare(page, respond) {
	await page.addInitScript(() =>
		localStorage.setItem(
			'admin-template-user',
			JSON.stringify({
				token: 'request-errors-fixture-token',
				userInfo: { id: 1, username: 'operator', roleCodes: ['operations_manager'] }
			})
		)
	);
	await page.route('**/v1/**', async (route) => {
		const path = new URL(route.request().url()).pathname.replace(/^\/api/, '');
		if (path.startsWith('/v1/admin/')) return respond(route, path);
		if (path === '/v1/me/menus')
			return route.fulfill({
				json: ok({
					list: [
						{
							menuId: '1',
							parentId: '-1',
							type: 'C',
							path: '/catalog/categories',
							component: '/catalog/categories/index',
							name: '分类管理',
							icon: 'House',
							hidden: 0,
							sort: 1,
							isFull: 0
						},
						{
							menuId: '2',
							parentId: '-1',
							type: 'C',
							path: '/groups',
							component: '/groups/index',
							name: '拼单列表',
							icon: 'House',
							hidden: 0,
							sort: 2,
							isFull: 0
						},
						...['catalog:category:read', 'group:read'].map((buttonPermission, index) => ({
							menuId: `button-${index}`,
							parentId: '-1',
							type: 'B',
							buttonPermission
						}))
					]
				})
			});
		if (path === '/v1/me') return route.fulfill({ json: ok({ id: 1, username: 'operator', roleCodes: ['operations_manager'] }) });
		return route.fulfill({ json: ok({}) });
	});
}

for (const scenario of [
	{
		name: 'business',
		status: 200,
		body: { success: false, code: 180003, message: '分类已变更，请重新读取', traceId: 'trace-business' },
		text: '分类已变更，请重新读取'
	},
	{
		name: 'business with trace metadata in its message',
		status: 200,
		body: { success: false, code: 180003, message: '分类已变更，请重新读取（traceId: trace-embedded）', traceId: 'trace-embedded' },
		text: '分类已变更，请重新读取'
	},
	{ name: 'missing endpoint', status: 404, body: '<html>private-upstream-detail</html>', text: '请求的服务暂不可用' },
	{
		name: 'server failure',
		status: 500,
		body: { success: false, code: 500000, message: 'java.sql.SQLException private-upstream-detail', traceId: 'trace-server' },
		text: '服务暂不可用'
	},
	{ name: 'network failure', network: true, text: '请求未完成' }
]) {
	test(`${scenario.name} is shown once by the request layer without inline errors or retry controls`, async ({ page }) => {
		let recovered = false;
		await prepare(page, (route) =>
			recovered
				? route.fulfill({ json: ok(pageOf([category])) })
				: scenario.network
					? route.abort('failed')
					: route.fulfill({
							status: scenario.status,
							...(typeof scenario.body === 'string' ? { body: scenario.body, contentType: 'text/html' } : { json: scenario.body })
						})
		);
		await page.goto('/#/catalog/categories');
		await expect(page.locator('.el-table__header-wrapper').getByText('分类名称', { exact: true })).toBeVisible();
		await expect(page.locator('.el-message--error')).toHaveCount(1);
		await expect(page.locator('.el-message--error')).toContainText(scenario.text);
		await expect(page.locator('.el-notification, .management-load-error, .management-page .el-alert--error')).toHaveCount(0);
		await expect(page.getByRole('button', { name: /重新加载|重新读取记录|重试/ })).toHaveCount(0);
		await expect(page.locator('.management-page')).not.toContainText(scenario.text);
		await expect(page.locator('body')).not.toContainText('traceId:');
		await expect(page.locator('.el-message--error')).not.toContainText('trace-embedded');
		await expect(page.locator('body')).not.toContainText('private-upstream-detail');
		recovered = true;
		await page.getByRole('button', { name: '查询', exact: true }).click();
		await expect(page.getByText('恢复后的分类')).toBeVisible();
	});
}

test('detail read failure uses the request message and keeps the page free of error placeholders', async ({ page }) => {
	await prepare(page, (route, path) =>
		path === '/v1/admin/groups' ? route.fulfill({ json: ok(pageOf([{
			id: '42', ownerCustomerId: '81', status: 'completed', minMembers: 2, maxMembers: 6,
			memberCount: 2, orderId: '41', expiresAt: at, createdAt: at, updatedAt: at
		}])) }) : route.fulfill({
			status: 503,
			json: { success: false, code: 180101, message: 'private-upstream-detail', traceId: 'trace-detail' }
		})
	);
	await page.goto('/#/groups');
	await page.getByRole('button', { name: '查看详情', exact: true }).click();
	await expect(page.locator('.el-message--error')).toContainText('服务暂不可用');
	await expect(page.locator('.el-message--error')).toHaveCount(1);
	await expect(page.getByRole('button', { name: '重新读取记录', exact: true })).toHaveCount(0);
	await expect(page.locator('.el-alert--error, .management-load-error, .el-notification')).toHaveCount(0);
	await expect(page.locator('.management-page')).not.toContainText('服务暂不可用');
	await expect(page.locator('body')).not.toContainText('private-upstream-detail');
});
