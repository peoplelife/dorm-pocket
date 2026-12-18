import { test, expect } from '../../../app/node_modules/@playwright/test/index.mjs';

const at = '2026-12-15T02:00:00Z';
const pages = [
	{
		key: 'user',
		path: '/system/user',
		component: '/system/user/index',
		title: '用户管理',
		endpoint: '/v1/users',
		field: '用户名',
		value: 'operator',
		row: { id: '41', username: 'operator', nickname: '员工', roleCodes: ['clerk'], status: 1, lastLogin: at }
	},
	{
		key: 'role',
		path: '/system/role',
		component: '/system/role/index',
		title: '角色管理',
		endpoint: '/v1/roles',
		field: '角色名称',
		value: '店员',
		row: {
			id: '42',
			code: 'clerk',
			name: '店员',
			description: '只读和配送',
			status: 1,
			menuIds: ['system-user'],
			createdAt: at,
			updatedAt: at
		}
	},
	{
		key: 'menu',
		path: '/system/menu',
		component: '/system/menu/index',
		title: '菜单管理',
		endpoint: '/v1/menus',
		field: '菜单名称',
		value: '测试菜单',
		row: {
			id: '43',
			menuId: 'test-menu',
			parentId: '-1',
			name: '测试菜单',
			path: '/example',
			component: '/example/index',
			icon: 'House',
			sort: 1,
			hidden: 0,
			isFull: 0,
			type: 'C',
			status: 1
		}
	}
];
const ok = (data) => ({ success: true, code: 0, message: '成功', data, traceId: 'system-test' });
const readonly = pages.map((item) => `system:${item.key}:list`);
const runtimeErrors = new WeakMap();
test.afterEach(async ({ page }) => expect(runtimeErrors.get(page) || []).toEqual([]));

async function prepare(page, permissions, override = async () => false) {
	const state = { permissions, roleReads: 0, writes: [] };
	const errors = [];
	runtimeErrors.set(page, errors);
	page.on('pageerror', (error) => errors.push(error.message));
	await page.addInitScript(() =>
		localStorage.setItem(
			'admin-template-user',
			JSON.stringify({ token: 'test-admin-token', userInfo: { id: 1, username: 'system-reader', roleCodes: ['system_reader'] } })
		)
	);
	await page.route('**/v1/**', async (route) => {
		const request = route.request();
		const path = new URL(request.url()).pathname.replace(/^\/api/, '');
		const json = (data) => route.fulfill({ json: data });
		if (path === '/v1/roles') state.roleReads++;
		if (await override({ route, request, path, json, state })) return;
		if (path === '/v1/me') return json(ok({ id: 1, username: 'system-reader', roleCodes: ['system_reader'] }));
		if (path === '/v1/me/menus')
			return json(
				ok({
					list: [
						...pages.map((item, index) => ({
							menuId: `system-${item.key}`,
							parentId: '-1',
							type: 'C',
							path: item.path,
							component: item.component,
							name: item.title,
							icon: 'House',
							hidden: 0,
							sort: index,
							isFull: 0
						})),
						...state.permissions.map((buttonPermission, index) => ({
							menuId: `permission-${index}`,
							parentId: '-1',
							type: 'B',
							buttonPermission
						}))
					]
				})
			);
		const descriptor = pages.find((item) => item.endpoint === path);
		if (descriptor && request.method() === 'GET')
			return json(ok({ list: [descriptor.row], pagination: { page: 1, pageSize: 20, total: 1, totalPages: 1 } }));
		return json(ok({}));
	});
	return state;
}

for (const descriptor of pages.filter((item) => item.key !== 'menu')) {
	test(`${descriptor.key} pagination renders and requests the selected page and page size`, async ({ page }) => {
		const reads = [];
		await prepare(page, [`system:${descriptor.key}:list`], async ({ path, request, json }) => {
			if (path !== descriptor.endpoint || request.method() !== 'GET') return false;
			const query = new URL(request.url()).searchParams;
			const current = Number(query.get('page'));
			const size = Number(query.get('pageSize'));
			reads.push({ page: current, pageSize: size });
			const field = descriptor.key === 'user' ? 'username' : 'name';
			await json(
				ok({
					list: [{ ...descriptor.row, [field]: `${descriptor.key}-${current}-${size}` }],
					pagination: { page: current, pageSize: size, total: 45, totalPages: Math.ceil(45 / size) }
				})
			);
			return true;
		});
		await page.goto(`/#${descriptor.path}`);
		await expect(page.getByRole('cell', { name: `${descriptor.key}-1-20`, exact: true })).toBeVisible();
		await expect(page.locator('.el-pagination')).toBeVisible();
		await page.locator('.el-pager').getByText('2', { exact: true }).click();
		await expect(page.getByRole('cell', { name: `${descriptor.key}-2-20`, exact: true })).toBeVisible();
		await page.locator('.el-pagination .el-select').click();
		await page.getByRole('option').filter({ hasText: /^10\D/ }).click();
		await expect(page.getByRole('cell', { name: `${descriptor.key}-1-10`, exact: true })).toBeVisible();
		expect(reads.at(-1)).toEqual({ page: 1, pageSize: 10 });
	});
}

for (const descriptor of pages) {
	test(`read-only ${descriptor.key} page retains details without mutation controls or unrelated role reads`, async ({ page }) => {
		const state = await prepare(page, [`system:${descriptor.key}:list`]);
		await page.goto(`/#${descriptor.path}`);
		await expect(page.getByRole('cell', { name: descriptor.value, exact: true })).toBeVisible();
		await expect(page.getByRole('button', { name: '新增', exact: true })).toHaveCount(0);
		await expect(page.getByRole('button', { name: '编辑', exact: true })).toHaveCount(0);
		await expect(page.getByRole('button', { name: '导出', exact: true })).toHaveCount(0);
		if (descriptor.key === 'user') expect(state.roleReads).toBe(0);
		await page.getByRole('button', { name: '详情', exact: true }).click();
		await expect(page.getByRole('dialog')).toContainText(descriptor.value);
		await expect(page.getByRole('button', { name: '提交', exact: true })).toHaveCount(0);
	});

	test(`authorized ${descriptor.key} create works and an open edit becomes read-only after revocation`, async ({ page }) => {
		const state = await prepare(
			page,
			[...readonly, `system:${descriptor.key}:create`, `system:${descriptor.key}:update`],
			async ({ path, request, json, state }) => {
				if (!path.startsWith(descriptor.endpoint) || !['POST', 'PATCH'].includes(request.method())) return false;
				state.writes.push({ method: request.method(), body: request.postDataJSON() });
				if (request.method() === 'PATCH') {
					state.permissions = readonly;
					await json({
						success: false,
						code: 110004,
						message: '维护权限已撤销',
						traceId: 'system-permission-revoked',
						data: null
					});
				} else await json(ok({ ...descriptor.row, ...request.postDataJSON() }));
				return true;
			}
		);
		await page.goto(`/#${descriptor.path}`);
		await expect(page.getByRole('button', { name: '编辑', exact: true })).toBeVisible();
		await page.getByRole('button', { name: '新增', exact: true }).click();
		await page.getByRole('dialog').getByLabel(descriptor.field, { exact: true }).fill('测试新增');
		await page.getByRole('button', { name: '提交', exact: true }).click();
		await expect(page.getByRole('dialog')).toHaveCount(0);
		expect(state.writes).toHaveLength(1);
		expect(state.writes[0].method).toBe('POST');
		await page.getByRole('button', { name: '编辑', exact: true }).click();
		await page.getByRole('dialog').getByLabel(descriptor.field, { exact: true }).fill('未保存的编辑');
		const refresh = page.waitForResponse((response) => new URL(response.url()).pathname.endsWith('/v1/me/menus'));
		await page.getByRole('button', { name: '提交', exact: true }).click();
		await (await refresh).finished();
		await expect(page.getByRole('button', { name: '提交', exact: true })).toHaveCount(0);
		await expect(page.getByRole('dialog')).toContainText('未保存的编辑');
		await expect(page.getByRole('button', { name: '编辑', exact: true })).toHaveCount(0);
		await expect(page.getByRole('button', { name: '新增', exact: true })).toHaveCount(0);
		expect(state.writes).toHaveLength(2);
	});
}

test('user editor without role-list authorization preserves existing role assignments', async ({ page }) => {
	let body;
	const state = await prepare(page, ['system:user:list', 'system:user:update'], async ({ path, request, json }) => {
		if (path !== '/v1/users/41' || request.method() !== 'PATCH') return false;
		body = request.postDataJSON();
		await json(ok({}));
		return true;
	});
	await page.goto('/#/system/user');
	await page.getByRole('button', { name: '编辑', exact: true }).click();
	await page.getByRole('dialog').getByLabel('昵称', { exact: true }).fill('新昵称');
	await page.getByRole('button', { name: '提交', exact: true }).click();
	await expect(page.getByRole('dialog')).toHaveCount(0);
	expect(body.roleCodes).toEqual(['clerk']);
	expect(state.roleReads).toBe(0);
});

test('user export requires its own grant and a revoked export refreshes permissions without downloading JSON', async ({
	page
}) => {
	let allowed = true;
	let downloads = 0;
	page.on('download', () => downloads++);
	await prepare(page, ['system:user:list', 'system:user:export'], async ({ path, route, state, json }) => {
		if (path !== '/v1/users/export') return false;
		if (allowed)
			await route.fulfill({
				contentType: 'text/csv',
				headers: { 'content-disposition': 'attachment; filename="users.csv"' },
				body: 'username\noperator\n'
			});
		else {
			state.permissions = ['system:user:list'];
			await json({
				success: false,
				code: 110004,
				message: '导出权限已撤销（traceId: export-revoked）',
				traceId: 'export-revoked',
				data: null
			});
		}
		return true;
	});
	await page.goto('/#/system/user');
	await expect(page.getByRole('button', { name: '新增', exact: true })).toHaveCount(0);
	await expect(page.getByRole('button', { name: '编辑', exact: true })).toHaveCount(0);
	const download = page.waitForEvent('download');
	await page.getByRole('button', { name: '导出', exact: true }).click();
	await download;
	allowed = false;
	const refresh = page.waitForResponse((response) => new URL(response.url()).pathname.endsWith('/v1/me/menus'));
	await page.getByRole('button', { name: '导出', exact: true }).click();
	await expect(page.locator('.el-message--error')).toHaveCount(1);
	await expect(page.locator('.el-message--error')).toHaveText('导出权限已撤销');
	await expect(page.locator('body')).not.toContainText('export-revoked');
	await (await refresh).finished();
	await expect(page.getByRole('button', { name: '导出', exact: true })).toHaveCount(0);
	expect(downloads).toBe(1);
});
