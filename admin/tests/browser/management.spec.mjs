import { test, expect } from '../../../app/node_modules/@playwright/test/index.mjs';
import { Buffer } from 'node:buffer';
import { join } from 'node:path';
import { tmpdir } from 'node:os';

const at = '2026-12-14T02:00:00Z';
const id = '9007199254740993';
const category = { id: '1', name: '零食', iconUrl: null, sortOrder: 0, enabled: true, createdAt: at, updatedAt: at };
const product = {
	id,
	categoryId: '1',
	categoryName: '零食',
	name: '测试商品',
	coverImageUrl: null,
	description: '',
	status: 'draft',
	sortOrder: 0,
	createdAt: at,
	updatedAt: at,
	defaultVariantId: null,
	variants: [],
	allowedActions: ['update', 'activate', 'createVariant']
};
const balance = {
	variantId: id,
	productId: '10',
	productName: '测试商品',
	variantName: '标准规格',
	productStatus: 'active',
	enabled: true,
	onHandQuantity: 10,
	reservedQuantity: 4,
	availableQuantity: 6,
	updatedAt: at
};
const shop = {
	id: '1',
	name: '寝口袋',
	deliveryFeeCents: 200,
	freeDeliveryThresholdCents: null,
	etaMinMinutes: 15,
	etaMaxMinutes: 30,
	paymentTimeoutMinutes: 15,
	groupMinMembers: 2,
	groupMaxMembers: 8,
	groupDurationMinutes: 30,
	supportContact: null,
	userAgreementUrl: null,
	privacyPolicyUrl: null,
	accountClosureUrl: null,
	updatedAt: at
};
const allPermissions = [
	'catalog:category:read',
	'catalog:category:create',
	'catalog:category:update',
	'catalog:product:read',
	'catalog:product:create',
	'catalog:product:update',
	'catalog:product:status',
	'catalog:variant:create',
	'catalog:variant:update',
	'catalog:variant:status',
	'inventory:stock:read',
	'inventory:stock:adjust',
	'inventory:movement:read',
	'shop:settings:read',
	'shop:settings:update',
	'system:file:manage'
];
const routes = [
	['/shop/settings', '/shop/settings/index', '店铺设置'],
	['/catalog/categories', '/catalog/categories/index', '分类管理'],
	['/catalog/products', '/catalog/products/index', '商品管理'],
	['/inventory/variants', '/inventory/variants/index', '库存余额'],
	['/inventory/movements', '/inventory/movements/index', '库存流水']
];
const pageOf = (rows) => ({
	list: rows,
	pagination: { page: 1, pageSize: 20, total: rows.length, totalPages: rows.length ? 1 : 0 }
});
const ok = (data) => ({ success: true, code: 0, message: '成功', data, traceId: 'test-trace' });

async function prepare(page, permissions = allPermissions, override = async () => false) {
	const state = { permissions };
	await page.addInitScript(() =>
		localStorage.setItem(
			'admin-template-user',
			JSON.stringify({
				token: 'test-admin-token',
				userInfo: { id: 1, username: 'operator', nickname: '经营人员', roleCodes: ['operations_manager'] }
			})
		)
	);
	await page.route('**/api/files/**', (route) =>
		route.fulfill({
			contentType: 'image/png',
			body: Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/l9sAAAAASUVORK5CYII=', 'base64')
		})
	);
	await page.route('**/v1/**', async (route) => {
		const request = route.request();
		const url = new URL(request.url());
		const path = url.pathname.replace(/^\/api/, '');
		const json = async (data) => route.fulfill({ json: data });
		if (await override({ route, request, url, path, json, state })) return;
		if (path === '/v1/me/menus')
			return json(
				ok({
					list: [
						...routes.map(([path, component, name], index) => ({
							menuId: String(index + 1),
							parentId: '-1',
							type: 'C',
							path,
							component,
							name,
							icon: 'House',
							hidden: path.endsWith('/edit') ? 1 : 0,
							sort: index,
							isFull: 0
						})),
						...state.permissions.map((buttonPermission, index) => ({
							menuId: `button-${index}`,
							parentId: '-1',
							type: 'B',
							buttonPermission
						}))
					]
				})
			);
		if (path === '/v1/me') return json(ok({ id: 1, username: 'operator', roleCodes: ['operations_manager'] }));
		if (path === '/v1/admin/categories') return json(ok(pageOf([category])));
		if (path === '/v1/admin/products') return json(ok(pageOf([product])));
		if (path === `/v1/admin/products/${id}`) return json(ok(product));
		if (path === '/v1/admin/inventory/variants') return json(ok(pageOf([balance])));
		if (path === '/v1/admin/stock-movements') return json(ok(pageOf([])));
		if (path === '/v1/admin/shop') return json(ok(shop));
		return json(ok({}));
	});
	return state;
}

test('product add, edit and read-only detail use plain drawers in the filtered list', async ({ page }) => {
	await prepare(page);
	await page.goto('/#/catalog/products?name=测试&page=1');
	const currentUrl = page.url();
	await page.getByRole('button', { name: '新增商品', exact: true }).click();
	await expect(page.locator('.el-drawer:visible .el-drawer__title')).toHaveText('新增商品');
	await expect(page.locator('.el-drawer .el-card')).toHaveCount(0);
	await expect(page).toHaveURL(currentUrl);
	await page.getByRole('button', { name: '关闭', exact: true }).last().click();
	await expect(page.locator('.el-drawer:visible')).toHaveCount(0);
	await page.getByRole('button', { name: '详情', exact: true }).click();
	await expect(page.locator('.el-drawer:visible .el-drawer__title')).toHaveText('商品详情');
	await expect(page.locator('.el-drawer:visible .el-drawer__body')).toContainText('测试商品');
	await expect(
		page.locator('.el-drawer:visible .el-drawer__body input, .el-drawer:visible .el-drawer__body textarea')
	).toHaveCount(0);
	await expect(page.locator('.el-drawer .el-card')).toHaveCount(0);
	await expect(page.locator('.el-drawer').getByRole('button', { name: '保存资料', exact: true })).toHaveCount(0);
	await expect(page.locator('.el-drawer').getByRole('button', { name: '新增规格', exact: true })).toHaveCount(0);
	await page.locator('.el-drawer:visible .el-drawer__footer').getByRole('button', { name: '关闭', exact: true }).click();
	await expect(page.locator('.el-drawer:visible')).toHaveCount(0);
	await page.getByRole('button', { name: '编辑', exact: true }).click();
	await expect(page.locator('.el-drawer:visible .el-drawer__title')).toHaveText('编辑商品');
	await expect(page.getByLabel('商品名称', { exact: true }).last()).toHaveValue('测试商品');
	await expect(page.locator('.el-drawer .el-card')).toHaveCount(0);
	await expect(page.locator('.el-drawer__footer').getByRole('button', { name: '保存资料', exact: true })).toBeVisible();
	await expect(page).toHaveURL(currentUrl);
});

test('the shared product editor waits for details before opening and loads the next product after closing', async ({ page }) => {
	const second = { ...product, id: '9007199254740994', name: '第二件商品', updatedAt: '2026-12-14T03:00:00Z' };
	let release;
	let reading = false;
	let saved;
	const previous = new Promise((resolve) => (release = resolve));
	await prepare(page, allPermissions, async ({ path, request, json }) => {
		if (path === '/v1/admin/products') {
			await json(ok(pageOf([product, second])));
			return true;
		}
		if (path === `/v1/admin/products/${id}`) {
			reading = true;
			await previous;
			await json(ok(product));
			return true;
		}
		if (path === `/v1/admin/products/${second.id}`) {
			if (request.method() === 'PATCH') saved = request.postDataJSON();
			await json(ok({ ...second, ...saved }));
			return true;
		}
		return false;
	});
	await page.goto('/#/catalog/products');
	await page.getByRole('row').filter({ hasText: product.name }).getByRole('button', { name: '编辑', exact: true }).click();
	await expect.poll(() => reading).toBe(true);
	await expect(page.locator('.el-drawer:visible')).toHaveCount(0);
	release();
	await expect(page.getByLabel('商品名称', { exact: true }).last()).toHaveValue(product.name);
	await page.getByRole('button', { name: '关闭', exact: true }).last().click();
	await expect(page.locator('.el-drawer:visible')).toHaveCount(0);
	await page.getByRole('row').filter({ hasText: second.name }).getByRole('button', { name: '编辑', exact: true }).click();
	await expect(page.getByLabel('商品名称', { exact: true }).last()).toHaveValue(second.name);
	await page.getByRole('button', { name: '保存资料', exact: true }).click();
	await expect.poll(() => saved).toMatchObject({ name: second.name, expectedUpdatedAt: second.updatedAt });
	await expect(page.locator('.el-drawer:visible')).toHaveCount(0);
});

test('staff can refresh an authorized inventory page without stock adjustment controls', async ({ page }) => {
	await prepare(page, ['inventory:stock:read']);
	await page.goto('/#/inventory/variants');
	await expect(page.getByRole('button', { name: '查询', exact: true })).toBeVisible();
	await expect(page.getByText('标准规格', { exact: false })).toBeVisible();
	await expect(page.getByRole('button', { name: '补货 / 盘点' })).toHaveCount(0);
	await page.reload();
	await expect(page.getByText('标准规格', { exact: false })).toBeVisible();
});

test('failed list reads notify once and recover through the normal query action', async ({ page }) => {
	let fail = true;
	await prepare(page, allPermissions, async ({ path, json }) => {
		if (path !== '/v1/admin/categories') return false;
		await json(
			fail ? { success: false, code: 190001, message: '读取失败', traceId: 'trace-list-42', data: null } : ok(pageOf([]))
		);
		return true;
	});
	await page.goto('/#/catalog/categories');
	await expect(page.locator('.el-message--error')).toContainText('读取失败');
	await expect(page.locator('.management-page')).not.toContainText('读取失败');
	await expect(page.getByText('暂无符合条件的记录')).toBeVisible();
	fail = false;
	await page.getByRole('button', { name: '查询', exact: true }).click();
	await expect(page.getByText('暂无符合条件的记录')).toBeVisible();
});

test('product draft and variant saves retain string IDs and exact cents without inventory fields', async ({ page }) => {
	let createBody;
	let variantBody;
	await prepare(page, allPermissions, async ({ path, request, json }) => {
		if (path === '/v1/admin/products' && request.method() === 'POST') {
			createBody = request.postDataJSON();
			await json(ok({ ...product, ...createBody }));
			return true;
		}
		if (path === `/v1/admin/products/${id}/variants`) {
			variantBody = request.postDataJSON();
			await json(ok({ id: '2', ...variantBody }));
			return true;
		}
		return false;
	});
	await page.goto('/#/catalog/products');
	await page.getByRole('button', { name: '新增商品', exact: true }).click();
	await page.locator('.el-drawer').getByLabel('商品名称', { exact: true }).fill('新商品');
	await page.getByRole('combobox', { name: '所属分类', exact: true }).fill('零食');
	await page.getByRole('option', { name: '零食', exact: true }).click();
	await page.getByRole('button', { name: '保存资料', exact: true }).click();
	await expect(page).toHaveURL(/#\/catalog\/products\?page=1$/);
	expect(createBody).toEqual({ name: '新商品', categoryId: '1', coverImageUrl: null, description: null, sortOrder: 0 });
	await page.getByRole('button', { name: '新增规格', exact: true }).click();
	await page.getByLabel('规格名称', { exact: true }).fill('新规格');
	await page.getByLabel('单买价（元）', { exact: true }).fill('19.90');
	await page.getByLabel('拼单价（元）', { exact: true }).fill('18.01');
	await page.getByRole('button', { name: '保存规格', exact: true }).click();
	await expect(page.locator('.el-drawer:visible')).toHaveCount(1);
	expect(variantBody).toEqual({ name: '新规格', priceCents: 1990, groupPriceCents: 1801, enabled: true });
});

test('product publication uses form radios saved with the latest product version', async ({ page }) => {
	const writes = [];
	let listReads = 0;
	let current = { ...product };
	await prepare(page, allPermissions, async ({ path, request, json }) => {
		if (path === '/v1/admin/products' && request.method() === 'GET') {
			listReads++;
			await json(ok(pageOf([current])));
			return true;
		}
		if (path === `/v1/admin/products/${id}` && request.method() === 'GET') {
			await json(ok(current));
			return true;
		}
		if (path === `/v1/admin/products/${id}` && request.method() === 'PATCH') {
			const body = request.postDataJSON();
			writes.push({ method: 'PATCH', body });
			current = { ...current, ...body, updatedAt: `2026-12-14T02:00:0${writes.length}Z` };
			await json(ok(current));
			return true;
		}
		if (path === `/v1/admin/products/${id}/status`) {
			const body = request.postDataJSON();
			writes.push({ method: 'PUT', body });
			current = { ...current, status: body.status, updatedAt: `2026-12-14T02:00:0${writes.length}Z` };
			await json(ok(current));
			return true;
		}
		return false;
	});
	await page.goto('/#/catalog/products');
	await page.getByRole('button', { name: '编辑', exact: true }).click();
	const initialReads = listReads;
	const drawer = page.locator('.el-drawer:visible');
	const active = drawer.getByRole('radio', { name: '上架', exact: true });
	const inactive = drawer.getByRole('radio', { name: '下架', exact: true });
	await expect(active).not.toBeChecked();
	await expect(inactive).toBeChecked();
	await expect(drawer.getByRole('button', { name: /^(重新读取|上架|下架)$/ })).toHaveCount(0);
	await drawer
		.locator('.el-radio__label')
		.filter({ hasText: /^上架$/ })
		.click();
	await expect(active).toBeChecked();
	await expect(inactive).not.toBeChecked();
	expect(writes).toEqual([]);
	await drawer.getByRole('button', { name: '保存资料', exact: true }).click();
	await expect(page.locator('.el-message--success')).toContainText('商品资料已保存');
	await expect(page.locator('.el-drawer:visible')).toHaveCount(0);
	await expect(page.getByRole('row').filter({ hasText: product.name }).getByText('上架', { exact: true })).toBeVisible();
	expect(listReads - initialReads).toBe(1);
	expect(writes.map(({ method }) => method)).toEqual(['PATCH', 'PUT']);
	expect(writes[0].body).not.toHaveProperty('status');
	expect(writes[1].body).toEqual({ status: 'active', expectedUpdatedAt: '2026-12-14T02:00:01Z' });
	await page.getByRole('button', { name: '编辑', exact: true }).click();
	await expect(active).toBeChecked();
	await drawer
		.locator('.el-radio__label')
		.filter({ hasText: /^下架$/ })
		.click();
	await expect(active).not.toBeChecked();
	await expect(inactive).toBeChecked();
	expect(writes).toHaveLength(2);
	await drawer.getByRole('button', { name: '保存资料', exact: true }).click();
	await expect(page.locator('.el-drawer:visible')).toHaveCount(0);
	await expect(page.getByRole('row').filter({ hasText: product.name }).getByText('下架', { exact: true })).toBeVisible();
	expect(listReads - initialReads).toBe(2);
	await expect.poll(() => writes.length).toBe(4);
	expect(writes.map(({ method }) => method)).toEqual(['PATCH', 'PUT', 'PATCH', 'PUT']);
	expect(writes[2].body).not.toHaveProperty('status');
	expect(writes[3].body).toEqual({ status: 'inactive', expectedUpdatedAt: '2026-12-14T02:00:03Z' });
});

test('stock movements show account names and automatic sources and accept account searches', async ({ page }) => {
	let actorQuery;
	await prepare(page, allPermissions, async ({ path, url, json }) => {
		if (path !== '/v1/admin/stock-movements') return false;
		actorQuery = url.searchParams.get('actorRef');
		await json(
			ok(
				pageOf(
					[
						['admin:1', 'stock_manager'],
						['customer:42', 'student_account'],
						['system:order', '订单自动处理']
					].map(([actorRef, actorName], index) => ({
						id: String(index + 1),
						variantId: id,
						productId: '10',
						productName: '测试商品',
						variantName: '标准规格',
						orderId: '41',
						kind: 'reserve',
						onHandDelta: 0,
						reservedDelta: 1,
						onHandAfter: 10,
						reservedAfter: 1,
						reason: '订单占用',
						actorRef,
						actorName,
						createdAt: at
					}))
				)
			)
		);
		return true;
	});
	await page.goto('/#/inventory/movements');
	const body = page.locator('.el-table__body');
	for (const name of ['stock_manager', 'student_account', '订单自动处理'])
		await expect(body.getByText(name, { exact: true })).toBeVisible();
	await expect(body).not.toContainText('system:order');
	await page.getByLabel('操作人', { exact: true }).fill('stock_manager');
	await page.getByRole('button', { name: '查询', exact: true }).click();
	await expect.poll(() => actorQuery).toBe('stock_manager');
});

test('uncertain stock submission queries the real balance and ledger without replaying the write', async ({ page }) => {
	const writes = [];
	let balanceChecks = 0;
	let ledgerChecks = 0;
	let failLedger = true;
	await prepare(page, allPermissions, async ({ path, request, route, url, json }) => {
		if (path === '/v1/admin/inventory/adjustments') {
			writes.push(request.postDataJSON());
			await route.abort('failed');
			return true;
		}
		if (path === '/v1/admin/inventory/variants' && url.searchParams.has('variantId')) {
			balanceChecks++;
			await json(ok(pageOf([{ ...balance, onHandQuantity: 15, availableQuantity: 11 }])));
			return true;
		}
		if (path === '/v1/admin/stock-movements') {
			ledgerChecks++;
			if (failLedger) {
				await route.abort('failed');
				return true;
			}
			await json(
				ok(
					pageOf([
						{
							id: '99',
							variantId: id,
							productId: '10',
							productName: '测试商品',
							variantName: '标准规格',
							orderId: null,
							kind: 'restock',
							onHandDelta: 5,
							reservedDelta: 0,
							onHandAfter: 15,
							reservedAfter: 4,
							reason: '实际到货',
							actorRef: 'admin:1',
							actorName: 'operator',
							createdAt: at
						}
					])
				)
			);
			return true;
		}
		return false;
	});
	await page.goto('/#/inventory/variants');
	await page.getByRole('button', { name: '补货 / 盘点', exact: true }).click();
	await page.getByLabel('增加数量', { exact: true }).fill('5');
	await page.getByLabel('调整原因', { exact: true }).fill('实际到货');
	await page.getByRole('button', { name: '确认调整', exact: true }).click();
	await page.getByRole('button', { name: '确认调整', exact: true }).last().click();
	await expect(page.getByText(/当前实存 15，占用 4，可售 11/)).toBeVisible();
	await expect(page.getByRole('button', { name: '已核对，开始新的调整' })).toBeDisabled();
	expect(balanceChecks).toBe(1);
	expect(ledgerChecks).toBe(1);
	expect(writes).toEqual([
		{ variantId: id, expectedOnHandQuantity: 10, targetOnHandQuantity: 15, kind: 'restock', reason: '实际到货' }
	]);
	failLedger = false;
	await page.getByRole('button', { name: '重新查询余额与流水' }).click();
	await expect.poll(() => balanceChecks).toBe(2);
	await expect(page.getByRole('button', { name: '已核对，开始新的调整' })).toBeEnabled();
	expect(writes).toHaveLength(1);
});

test('shop form rejects fractional cents and distinguishes an empty threshold from zero', async ({ page }) => {
	const writes = [];
	await prepare(page, allPermissions, async ({ path, request, json }) => {
		if (path !== '/v1/admin/shop' || request.method() !== 'PATCH') return false;
		const body = request.postDataJSON();
		writes.push(body);
		await json(ok({ ...shop, ...body, updatedAt: '2026-12-14T03:00:00Z' }));
		return true;
	});
	await page.goto('/#/shop/settings');
	await page.getByRole('button', { name: '编辑配置', exact: true }).click();
	await page.getByLabel('基础配送费（元）', { exact: true }).fill('1.001');
	await page.getByRole('button', { name: '保存配置', exact: true }).click();
	await expect(page.getByText('金额须为非负数，最多两位小数')).toBeVisible();
	expect(writes).toHaveLength(0);
	await page.getByLabel('基础配送费（元）', { exact: true }).fill('1.20');
	await page.getByLabel('免配送门槛（元）', { exact: true }).fill('0');
	await page.getByRole('button', { name: '保存配置', exact: true }).click();
	await expect(page.getByText('店铺配置已保存')).toBeVisible();
	expect(writes[0].deliveryFeeCents).toBe(120);
	expect(writes[0].freeDeliveryThresholdCents).toBe(0);
	expect(writes[0].expectedUpdatedAt).toBe(at);
});

test('revoked write permission refreshes grants and removes the stale save control', async ({ page }) => {
	await prepare(page, allPermissions, async ({ path, request, json, state }) => {
		if (path !== '/v1/admin/shop' || request.method() !== 'PATCH') return false;
		state.permissions = ['shop:settings:read'];
		await json({ success: false, code: 110004, message: '无权执行此操作', traceId: 'permission-revoked', data: null });
		return true;
	});
	await page.goto('/#/shop/settings');
	await page.getByRole('button', { name: '编辑配置', exact: true }).click();
	await page.getByLabel('店铺名称', { exact: true }).fill('修改中的店名');
	await page.getByRole('button', { name: '保存配置', exact: true }).click();
	await expect(page.getByRole('button', { name: '保存配置', exact: true })).toHaveCount(0);
	await expect(page.locator('.el-message--error')).toContainText('无权执行此操作');
	await expect(page.getByLabel('店铺名称', { exact: true })).toHaveValue('修改中的店名');
	await expect(page.locator('.management-page .el-alert--error')).toHaveCount(0);
});

test('disabled identity leaves an unsaved edit and returns to login', async ({ page }) => {
	await prepare(page, allPermissions, async ({ path, request, json }) => {
		if (path !== '/v1/admin/shop' || request.method() !== 'PATCH') return false;
		await json({ success: false, code: 110003, message: '账号已被禁用', traceId: 'disabled-account', data: null });
		return true;
	});
	await page.goto('/#/shop/settings');
	await page.getByRole('button', { name: '编辑配置', exact: true }).click();
	await page.getByLabel('店铺名称', { exact: true }).fill('尚未保存的修改');
	await page.getByRole('button', { name: '保存配置', exact: true }).click();
	await expect(page).toHaveURL(/#\/login$/);
});

test('image upload must finish before a category can save its new reference', async ({ page }) => {
	let uploadStarted = false;
	let release;
	let saved;
	const upload = new Promise((resolve) => (release = resolve));
	await prepare(page, allPermissions, async ({ path, request, json }) => {
		if (path === '/v1/files') {
			uploadStarted = true;
			await upload;
			await json(
				ok({ url: '/files/cover.png', filename: 'cover.png', originalName: 'cover.png', size: 68, mimetype: 'image/png' })
			);
			return true;
		}
		if (path === '/v1/admin/categories' && request.method() === 'POST') {
			saved = request.postDataJSON();
			await json(ok({ ...category, ...saved }));
			return true;
		}
		return false;
	});
	await page.goto('/#/catalog/categories');
	await page.getByRole('button', { name: '新增分类', exact: true }).click();
	await page.getByLabel('分类名称', { exact: true }).last().fill('新分类');
	await page.locator('input[type=file]').setInputFiles({
		name: 'cover.png',
		mimeType: 'image/png',
		buffer: Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/l9sAAAAASUVORK5CYII=', 'base64')
	});
	await expect.poll(() => uploadStarted).toBe(true);
	await expect(page.getByRole('button', { name: '保存', exact: true })).toBeDisabled();
	release();
	await expect(page.getByRole('button', { name: '保存', exact: true })).toBeEnabled();
	await page.getByRole('button', { name: '保存', exact: true }).click();
	await expect(page.getByText('分类已保存')).toBeVisible();
	expect(saved.iconUrl).toBe('/files/cover.png');
});

test('leaving a dirty product form asks before discarding changes', async ({ page }) => {
	await prepare(page);
	await page.goto('/#/catalog/products');
	await page.getByRole('button', { name: '编辑', exact: true }).click();
	await page.locator('.el-drawer').getByLabel('商品名称', { exact: true }).fill('尚未保存的商品');
	await page.getByRole('button', { name: '关闭', exact: true }).last().click();
	await expect(page.getByText('有尚未保存的修改，确认离开？')).toBeVisible();
	await page.getByRole('button', { name: '继续编辑', exact: true }).click();
	await expect(page.locator('.el-drawer').getByLabel('商品名称', { exact: true })).toHaveValue('尚未保存的商品');
});

test('successful variant creation remains final when the subsequent detail refresh fails', async ({ page }) => {
	let posts = 0;
	let failDetail = false;
	await prepare(page, allPermissions, async ({ path, request, route, json }) => {
		if (path === `/v1/admin/products/${id}/variants`) {
			posts++;
			failDetail = true;
			await json(
				ok({
					id: '2',
					productId: id,
					name: '已保存规格',
					priceCents: 1990,
					groupPriceCents: null,
					enabled: true,
					onHandQuantity: 0,
					reservedQuantity: 0,
					availableQuantity: 0,
					createdAt: at,
					updatedAt: at
				})
			);
			return true;
		}
		if (path === `/v1/admin/products/${id}` && failDetail) {
			await route.fulfill({ status: 500, json: { message: '读取暂不可用', traceId: 'refresh-failed' } });
			return true;
		}
		return false;
	});
	await page.goto('/#/catalog/products');
	await page.getByRole('button', { name: '编辑', exact: true }).click();
	await page.getByRole('button', { name: '新增规格', exact: true }).click();
	await page.getByLabel('规格名称', { exact: true }).fill('已保存规格');
	await page.getByLabel('单买价（元）', { exact: true }).fill('19.90');
	await page.getByRole('button', { name: '保存规格', exact: true }).click();
	await expect(page.locator('.el-message--error')).toContainText('服务暂不可用');
	await expect(page.locator('.management-page .el-alert--error')).toHaveCount(0);
	await expect(page.locator('.el-drawer:visible')).toHaveCount(1);
	await expect(page.getByRole('button', { name: '保存规格', exact: true })).toHaveCount(0);
	failDetail = false;
	await page.locator('.el-drawer:visible .el-drawer__footer').getByRole('button', { name: '关闭', exact: true }).click();
	await expect(page.locator('.el-drawer:visible')).toHaveCount(0);
	await page.getByRole('button', { name: '编辑', exact: true }).click();
	await expect(page.getByRole('button', { name: '新增规格', exact: true })).toBeVisible();
	expect(posts).toBe(1);
});

test('late search responses cannot replace the latest category result', async ({ page }) => {
	let release;
	let oldStarted = false;
	const previous = new Promise((resolve) => (release = resolve));
	await prepare(page, allPermissions, async ({ path, url, json }) => {
		if (path !== '/v1/admin/categories') return false;
		const name = url.searchParams.get('name');
		if (name === '旧筛选') {
			oldStarted = true;
			await previous;
			await json(ok(pageOf([{ ...category, name: '旧结果' }])));
			return true;
		}
		if (name === '新筛选') {
			await json(ok(pageOf([{ ...category, name: '新结果' }])));
			return true;
		}
		return false;
	});
	await page.goto('/#/catalog/categories');
	await expect(page.getByRole('cell', { name: '零食', exact: true })).toBeVisible();
	await page.getByLabel('分类名称', { exact: true }).fill('旧筛选');
	await page.getByRole('button', { name: '查询', exact: true }).click();
	await expect.poll(() => oldStarted).toBe(true);
	await page.getByLabel('分类名称', { exact: true }).fill('新筛选');
	await page.getByRole('button', { name: '查询', exact: true }).click();
	await expect(page.getByRole('cell', { name: '新结果', exact: true })).toBeVisible();
	const oldResponse = page.waitForResponse((response) => new URL(response.url()).searchParams.get('name') === '旧筛选');
	release();
	await oldResponse;
	await page.evaluate(() => new Promise((resolve) => requestAnimationFrame(() => requestAnimationFrame(resolve))));
	await expect(page.getByRole('cell', { name: '新结果', exact: true })).toBeVisible();
	await expect(page.getByRole('cell', { name: '旧结果', exact: true })).toHaveCount(0);
});

test('business pages keep table and form actions available at desktop widths', async ({ page, browser }, testInfo) => {
	test.setTimeout(60000);
	await prepare(page);
	console.log(`${testInfo.project.name} browser version: ${browser.version()}`);
	for (const width of [1280, 1440, 1920]) {
		await page.setViewportSize({ width, height: 960 });
		await page.goto('/#/inventory/variants');
		await expect(page.getByRole('button', { name: '补货 / 盘点', exact: true })).toBeVisible();
		await expect(page.getByText('上架', { exact: true })).toBeVisible();
		await expect(page.locator('.el-pagination')).toBeVisible();
		expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true);
		await page.screenshot({
			path: join(tmpdir(), `dorm-admin-b1-inventory-${width}-${testInfo.project.name}.png`),
			animations: 'disabled'
		});
	}
	await page.setViewportSize({ width: 1440, height: 960 });
	for (const [path, label, column] of [
		['/catalog/categories', 'categories', '分类名称'],
		['/catalog/products', 'products', '主图'],
		['/inventory/movements', 'movements', '流水编号'],
		['/shop/settings', 'shop', '']
	]) {
		await page.goto(`/#${path}`);
		if (column)
			await expect(page.locator('.management-page .el-table__header-wrapper').getByText(column, { exact: true })).toBeVisible();
		else await expect(page.getByRole('button', { name: '编辑配置', exact: true })).toBeEnabled();
		await expect(page.locator('.management-page h1')).toHaveCount(0);
		await expect(page.locator('.el-skeleton')).toHaveCount(0);
		await page.screenshot({
			path: join(tmpdir(), `dorm-admin-b1-${label}-1440-${testInfo.project.name}.png`),
			animations: 'disabled'
		});
	}
});

for (const [code, title] of [
	[110004, 'revoked upload permission refreshes file controls'],
	[110003, 'disabled identity during upload returns to login']
]) {
	test(title, async ({ page }) => {
		await prepare(page, allPermissions, async ({ path, json, state }) => {
			if (path !== '/v1/files') return false;
			state.permissions = allPermissions.filter((permission) => permission !== 'system:file:manage');
			await json({
				success: false,
				code,
				message: code === 110004 ? '无权执行此操作' : '账号已被禁用',
				traceId: 'upload-auth',
				data: null
			});
			return true;
		});
		await page.goto('/#/catalog/categories');
		await page.getByRole('button', { name: '新增分类', exact: true }).click();
		await page.getByLabel('分类名称', { exact: true }).last().fill('新分类');
		const refresh =
			code === 110004 ? page.waitForResponse((response) => new URL(response.url()).pathname.endsWith('/v1/me/menus')) : undefined;
		await page.locator('input[type=file]').setInputFiles({
			name: 'cover.png',
			mimeType: 'image/png',
			buffer: Buffer.from(
				'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/l9sAAAAASUVORK5CYII=',
				'base64'
			)
		});
		if (refresh) await (await refresh).finished();
		if (code === 110003) await expect(page).toHaveURL(/#\/login$/);
		else await expect(page.locator('input[type=file]')).toBeDisabled();
	});
}
