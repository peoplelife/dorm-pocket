import { test, expect } from '../../../app/node_modules/@playwright/test/index.mjs';
import { join } from 'node:path';
import { tmpdir } from 'node:os';

const id = '9007199254740993';
const at = '2026-12-14T02:00:00Z';
const permissions = [
	'orders:read',
	'orders:close',
	'delivery:read',
	'delivery:start',
	'delivery:complete',
	'dashboard:todos:read'
];
const item = {
	id: '1',
	selectedByCustomerId: '42',
	selectedByNickname: '小林',
	variantId: '9',
	productName: '成交时的饼干',
	variantName: '原味 / 盒',
	coverImageUrl: null,
	quantity: 2,
	unitPriceCents: 1000,
	payableUnitPriceCents: 900,
	originalCents: 2000,
	discountCents: 200,
	subtotalCents: 1800
};
const order = {
	id,
	orderNo: 'DP202612140001',
	payerCustomerId: '42',
	groupId: '7',
	type: 'group',
	lifecycleStatus: 'processing',
	inventoryStatus: 'committed',
	deliveryStatus: 'preparing',
	paymentStatuses: ['succeeded'],
	refundStatuses: [],
	quantity: 2,
	totalCents: 2000,
	buildingName: '桂园 3 栋',
	createdAt: at,
	paymentExpiresAt: at,
	allowedActions: ['start_delivery'],
	items: [item],
	money: { itemsAmountCents: 2000, discountCents: 200, deliveryFeeCents: 200, totalCents: 2000 },
	deliveryAddress: { buildingName: '桂园 3 栋', room: '405', recipientName: '林同学', recipientPhone: '13800008000' },
	contactVisible: true,
	customerNote: '放门口',
	etaStart: at,
	etaEnd: '2026-12-14T02:30:00Z',
	paidAt: at,
	completedAt: null,
	closedAt: null,
	closeReason: null,
	delivery: {
		id: '8',
		status: 'preparing',
		courierName: null,
		courierPhone: null,
		startedAt: null,
		deliveredAt: null,
		stoppedAt: null
	}
};
const pageOf = (list) => ({ list, pagination: { page: 1, pageSize: 20, total: list.length, totalPages: 1 } });
const ok = (data) => ({ success: true, code: 0, message: '成功', data, traceId: 'fulfilment-test' });
const runtimeErrors = new WeakMap();
test.afterEach(async ({ page }) => expect(runtimeErrors.get(page) || []).toEqual([]));
async function prepare(page, grants = permissions, override = async () => false) {
	const errors = [];
	runtimeErrors.set(page, errors);
	page.on('pageerror', (error) => errors.push(error.stack));
	const state = { permissions: grants, order: structuredClone(order) };
	await page.addInitScript(() =>
		localStorage.setItem(
			'admin-template-user',
			JSON.stringify({ token: 'test-admin-token', userInfo: { id: 1, username: 'staff', roleCodes: ['staff'] } })
		)
	);
	await page.route('**/v1/**', async (route) => {
		const request = route.request();
		const url = new URL(request.url());
		const path = url.pathname.replace(/^\/api/, '');
		const json = (data) => route.fulfill({ json: data });
		if (await override({ route, request, url, path, json, state })) return;
		if (path === '/v1/me') return json(ok({ id: 1, username: 'staff', roleCodes: ['staff'] }));
		if (path === '/v1/me/menus')
			return json(
				ok({
					list: [
						...[
							['/home', '/home/index', '工作台'],
							['/orders', '/orders/index', '订单管理'],
							['/delivery/tasks', '/delivery/tasks', '配送工作台']
						].map(([path, component, name], i) => ({
							menuId: String(i + 1),
							parentId: '-1',
							type: 'C',
							path,
							component,
							name,
							icon: 'House',
							hidden: path.endsWith('detail') ? 1 : 0,
							sort: i,
							isFull: 0
						})),
						...state.permissions.map((buttonPermission, i) => ({ menuId: `p-${i}`, parentId: '-1', type: 'B', buttonPermission }))
					]
				})
			);
		if (path === '/v1/admin/orders') return json(ok(pageOf([state.order])));
		if (path === `/v1/admin/orders/${id}`) return json(ok(state.order));
		if (path === '/v1/admin/deliveries')
			return json(
				ok(
					pageOf([
						{
							...state.order.delivery,
							orderId: id,
							orderNo: state.order.orderNo,
							type: state.order.type,
							groupId: state.order.groupId,
							lifecycleStatus: state.order.lifecycleStatus,
							deliveryAddress: state.order.deliveryAddress,
							contactVisible: state.order.contactVisible,
							customerNote: state.order.customerNote,
							items: state.order.items,
							quantity: state.order.quantity,
							createdAt: at,
							allowedActions: state.order.allowedActions
						}
					])
				)
			);
		if (path === '/v1/admin/dashboard/todos')
			return json(
				ok({ items: [{ key: 'preparing', title: '待备货', count: 3, path: '/delivery/tasks', query: { status: 'preparing' } }] })
			);
		return json(ok({}));
	});
	return state;
}

async function openOrder(page) {
	await page.goto('/#/orders');
	await page.getByRole('button', { name: '查看详情', exact: true }).click();
	await expect(page.getByRole('dialog', { name: '订单详情', exact: true })).toBeVisible();
}

async function openOrderAction(page, action) {
	await page.goto('/#/orders');
	await page.getByRole('button', { name: action, exact: true }).click();
}

test('order details open read-only in a right drawer without changing the list route', async ({ page }) => {
	await prepare(page);
	await page.goto('/#/orders?orderNo=DP202612140001');
	await expect(page.getByRole('button', { name: '查看详情', exact: true })).toBeVisible();
	const listUrl = page.url();
	await page.getByRole('button', { name: '查看详情', exact: true }).click();
	await expect(page).toHaveURL(listUrl);
	await expect(page.getByRole('dialog', { name: '订单详情', exact: true })).toBeVisible();
	await expect(page.getByRole('dialog', { name: '订单详情', exact: true })).toHaveClass(/\brtl\b/);
	const detail = page.getByRole('dialog', { name: '订单详情', exact: true });
	for (const action of ['重新读取订单', '关闭未付款订单', '开始配送', '确认送达']) {
		await expect(detail.getByRole('button', { name: action, exact: true })).toHaveCount(0);
	}
	await page.getByRole('button', { name: '关闭详情', exact: true }).click();
	await expect(page.getByRole('dialog', { name: '订单详情', exact: true })).toHaveCount(0);
	await expect(page.getByLabel('订单号', { exact: true })).toHaveValue('DP202612140001');
});

test('delivery linked order details keep business commands on the list', async ({ page }) => {
	await prepare(page);
	await page.goto('/#/delivery/tasks');
	await page.getByRole('button', { name: '查看订单', exact: true }).click();
	const detail = page.getByRole('dialog', { name: '订单详情', exact: true });
	await expect(detail).toBeVisible();
	for (const action of ['重新读取订单', '关闭未付款订单', '开始配送', '确认送达']) {
		await expect(detail.getByRole('button', { name: action, exact: true })).toHaveCount(0);
	}
	await detail.getByRole('button', { name: '关闭详情', exact: true }).click();
	await expect(page.getByRole('button', { name: '开始配送', exact: true })).toBeVisible();
});

test('staff historical detail keeps masked facts and omits unauthorized financial sections', async ({ page }) => {
	const state = await prepare(page);
	Object.assign(state.order, {
		lifecycleStatus: 'completed',
		deliveryStatus: 'delivered',
		allowedActions: [],
		contactVisible: false,
		customerNote: null,
		deliveryAddress: { buildingName: '桂园 3 栋', room: null, recipientName: '林*', recipientPhone: '138****8000' }
	});
	await openOrder(page);
	await expect(page.getByRole('heading', { name: '订单详情', exact: true })).toBeVisible();
	await expect(page.getByText('138****8000', { exact: true })).toBeVisible();
	await expect(page.getByText('部分联系信息已隐藏', { exact: true })).toBeVisible();
	await expect(page.getByText('成交时的饼干', { exact: true })).toBeVisible();
	await expect(page.getByRole('heading', { name: '付款记录', exact: true })).toHaveCount(0);
	await expect(page.getByRole('heading', { name: '退款记录', exact: true })).toHaveCount(0);
	await expect(page.getByRole('dialog', { name: '订单详情', exact: true }).getByText('无付款记录', { exact: true })).toHaveCount(
		0
	);
});

test('orders preserve independent state filters and return context', async ({ page }) => {
	let query;
	await prepare(page, permissions, async ({ path, url }) => {
		if (path === '/v1/admin/orders') query = url.searchParams;
		return false;
	});
	await page.goto('/#/orders');
	for (const [label, value] of [
		['订单状态', '处理中'],
		['配送状态', '备货中'],
		['付款状态', '支付成功'],
		['退款状态', '无退款记录']
	]) {
		await page
			.locator('.el-select')
			.filter({ has: page.getByRole('combobox', { name: label, exact: true }) })
			.click();
		await page.getByRole('option', { name: value, exact: true }).click();
	}
	await page.getByRole('button', { name: '查询', exact: true }).click();
	await expect.poll(() => query?.get('refundStatus')).toBe('none');
	expect(query.get('lifecycleStatus')).toBe('processing');
	expect(query.get('deliveryStatus')).toBe('preparing');
	expect(query.get('paymentStatus')).toBe('succeeded');
	await page.getByRole('button', { name: '查看详情', exact: true }).click();
	await page.getByRole('button', { name: '关闭详情', exact: true }).click();
	await expect(page).toHaveURL(/lifecycleStatus=processing/);
	await expect(
		page.locator('.el-select').filter({ has: page.getByRole('combobox', { name: '退款状态', exact: true }) })
	).toContainText('无退款记录');
});

test('a late order search cannot navigate away from the opened detail', async ({ page }) => {
	let release;
	let started = false;
	const pending = new Promise((resolve) => (release = resolve));
	await prepare(page, permissions, async ({ path, url, json }) => {
		if (path !== '/v1/admin/orders' || url.searchParams.get('orderNo') !== '慢查询') return false;
		started = true;
		await pending;
		await json(ok(pageOf([order])));
		return true;
	});
	await page.goto('/#/orders');
	await expect(page.getByRole('button', { name: '查看详情', exact: true })).toBeVisible();
	await page.getByLabel('订单号', { exact: true }).fill('慢查询');
	await page.getByRole('button', { name: '查询', exact: true }).click();
	await expect.poll(() => started).toBe(true);
	await page.evaluate((value) => {
		location.hash = `/orders?id=${value}`;
	}, id);
	await expect(page.getByRole('heading', { name: '订单详情', exact: true })).toBeVisible();
	const read = page.waitForResponse((response) => new URL(response.url()).searchParams.get('orderNo') === '慢查询');
	release();
	await read;
	await page.evaluate(() => new Promise((resolve) => requestAnimationFrame(() => requestAnimationFrame(resolve))));
	await expect(page).toHaveURL(/#\/orders(?:\?|$)/);
	await expect(page.getByRole('dialog', { name: '订单详情', exact: true })).toBeVisible();
});

test('unresolved payment close retains reason and only offers an object read', async ({ page }) => {
	let writes = 0;
	const state = await prepare(page, permissions, async ({ path, json }) => {
		if (path !== `/v1/admin/orders/${id}/close`) return false;
		writes++;
		await json({
			success: false,
			code: 180004,
			message: '支付结果未决，请核对原订单',
			traceId: 'payment-unresolved',
			data: null
		});
		return true;
	});
	Object.assign(state.order, {
		lifecycleStatus: 'pending_payment',
		inventoryStatus: 'reserved',
		deliveryStatus: null,
		allowedActions: ['close'],
		delivery: null
	});
	await openOrderAction(page, '关闭未付款订单');
	await page.getByLabel('关闭原因', { exact: true }).fill('客户取消购买');
	await page.getByRole('button', { name: '确认关闭订单', exact: true }).click();
	await expect(page.locator('.el-message--error')).toContainText('支付结果未决，请核对原订单');
	await expect(page.locator('.el-drawer .el-alert--error')).toHaveCount(0);
	await expect(page.getByLabel('关闭原因', { exact: true })).toHaveValue('客户取消购买');
	await expect(page.getByRole('button', { name: '确认关闭订单', exact: true })).toHaveCount(0);
	await page.getByRole('button', { name: '关闭操作', exact: true }).click();
	await page.getByRole('button', { name: '关闭未付款订单', exact: true }).click();
	await expect(page.getByRole('button', { name: '确认关闭订单', exact: true })).toHaveCount(0);
	await page.getByRole('button', { name: '读取当前订单', exact: true }).click();
	expect(writes).toBe(1);
	await expect(page.getByText('订单已关闭', { exact: true })).toHaveCount(0);
});

test('delivery writes prevent double clicks and acknowledge success before refresh', async ({ page }) => {
	let writes = 0;
	let failRead = false;
	let release;
	const pending = new Promise((resolve) => (release = resolve));
	await prepare(page, permissions, async ({ path, request, route, json }) => {
		if (path === `/v1/admin/orders/${id}` && failRead) {
			await route.abort('failed');
			return true;
		}
		if (path !== `/v1/admin/orders/${id}/delivery/start`) return false;
		writes++;
		expect(request.postDataJSON()).toEqual({ courierName: '配送员甲', courierPhone: '13800008888' });
		await pending;
		failRead = true;
		await json(ok({ ...order.delivery, orderId: id, status: 'delivering', changed: true }));
		return true;
	});
	await openOrderAction(page, '开始配送');
	await page.getByLabel('配送联系人', { exact: true }).fill('配送员甲');
	await page.getByLabel('配送联系电话', { exact: true }).fill('13800008888');
	await page.getByRole('button', { name: '确认开始配送', exact: true }).click();
	await expect(page.getByRole('button', { name: '确认开始配送', exact: true })).toBeDisabled();
	expect(writes).toBe(1);
	release();
	await expect(page.getByRole('dialog', { name: '开始配送', exact: true })).toHaveCount(0);
	await expect(page.getByText('配送已开始', { exact: true })).toBeVisible();
	await page.getByRole('button', { name: '开始配送', exact: true }).click();
	await expect(page.getByRole('button', { name: '确认开始配送', exact: true })).toHaveCount(0);
	await page.getByRole('button', { name: '读取当前订单', exact: true }).click();
	expect(writes).toBe(1);
	await expect(page.getByRole('button', { name: '确认开始配送', exact: true })).toHaveCount(0);
});

test('runtime delivery permission revocation removes stale controls', async ({ page }) => {
	await prepare(page, permissions, async ({ path, state, json }) => {
		if (path !== `/v1/admin/orders/${id}/delivery/start`) return false;
		state.permissions = ['orders:read', 'delivery:read'];
		await json({ success: false, code: 110004, message: '配送权限已撤销', traceId: 'delivery-revoked', data: null });
		return true;
	});
	await openOrderAction(page, '开始配送');
	await page.getByLabel('配送联系人', { exact: true }).fill('配送员甲');
	await page.getByLabel('配送联系电话', { exact: true }).fill('13800008888');
	await page.getByRole('button', { name: '确认开始配送', exact: true }).click();
	await expect(page.getByRole('button', { name: '开始配送', exact: true })).toHaveCount(0);
	await expect(page.getByRole('button', { name: '确认开始配送', exact: true })).toHaveCount(0);
	await expect(page.locator('.el-message--error')).toContainText('配送权限已撤销');
	await expect(page.locator('.el-drawer .el-alert--error')).toHaveCount(0);
});

test('order list confirms arrival and refreshes its available actions', async ({ page }) => {
	let writes = 0;
	const state = await prepare(page, permissions, async ({ path, request, json, state }) => {
		if (path !== `/v1/admin/orders/${id}/delivery/complete`) return false;
		writes++;
		expect(request.postDataJSON()).toEqual({});
		Object.assign(state.order, { lifecycleStatus: 'completed', deliveryStatus: 'delivered', allowedActions: [] });
		Object.assign(state.order.delivery, { status: 'delivered', deliveredAt: at });
		await json(ok({ ...state.order.delivery, orderId: id, changed: true }));
		return true;
	});
	Object.assign(state.order, { deliveryStatus: 'delivering', allowedActions: ['complete_delivery'] });
	Object.assign(state.order.delivery, { status: 'delivering' });
	await openOrderAction(page, '确认送达');
	await expect(page.getByRole('dialog', { name: '订单详情', exact: true })).toHaveCount(0);
	expect(writes).toBe(0);
	await page.getByRole('button', { name: '确认订单已送达', exact: true }).click();
	await expect(page.getByRole('dialog')).toHaveCount(0);
	await expect(page.locator('.el-table').getByText('已完成', { exact: true })).toBeVisible();
	await expect(page.getByRole('button', { name: '确认送达', exact: true })).toHaveCount(0);
	expect(writes).toBe(1);
});

test('delivery-only staff confirms arrival once and refreshes masked facts without reading orders', async ({ page }) => {
	let writes = 0;
	let orderReads = 0;
	let deliveryReads = 0;
	const state = await prepare(page, ['delivery:read', 'delivery:complete'], async ({ path, request, json, state }) => {
		if (path === `/v1/admin/orders/${id}`) orderReads++;
		if (path === '/v1/admin/deliveries') deliveryReads++;
		if (path !== `/v1/admin/orders/${id}/delivery/complete`) return false;
		writes++;
		expect(request.postDataJSON()).toEqual({});
		Object.assign(state.order, {
			lifecycleStatus: 'completed',
			deliveryStatus: 'delivered',
			allowedActions: [],
			contactVisible: false,
			customerNote: null,
			deliveryAddress: { buildingName: order.buildingName, room: null, recipientName: '林*', recipientPhone: '138****8000' }
		});
		Object.assign(state.order.delivery, { status: 'delivered', deliveredAt: at });
		await json(ok({ ...state.order.delivery, orderId: id, changed: true }));
		return true;
	});
	Object.assign(state.order, { deliveryStatus: 'delivering', allowedActions: ['complete_delivery'] });
	Object.assign(state.order.delivery, {
		status: 'delivering',
		courierName: '配送员',
		courierPhone: '138****8888',
		startedAt: at
	});
	await page.goto('/#/delivery/tasks');
	await expect(page.getByRole('button', { name: '查看订单', exact: true })).toHaveCount(0);
	await page.getByRole('button', { name: '确认送达', exact: true }).click();
	const initialReads = deliveryReads;
	expect(writes).toBe(0);
	await page.getByRole('button', { name: '确认订单已送达', exact: true }).click();
	await expect(page.getByRole('dialog')).toHaveCount(0);
	await expect(page.locator('.el-table').getByText('已送达', { exact: true })).toBeVisible();
	await expect(page.getByText('138****8000', { exact: true })).toBeVisible();
	await expect(page.getByRole('button', { name: '确认送达', exact: true })).toHaveCount(0);
	expect(writes).toBe(1);
	expect(orderReads).toBe(0);
	expect(deliveryReads - initialReads).toBe(1);
});

test('welcome does not request unauthorized todos and real todos carry their filters', async ({ page }) => {
	let reads = 0;
	await prepare(page, ['orders:read'], async ({ path }) => {
		if (path === '/v1/admin/dashboard/todos') reads++;
		return false;
	});
	await page.goto('/#/home');
	await expect(page.locator('.management-page')).toBeVisible();
	await expect(page.getByText('欢迎使用寝口袋经营后台')).toBeVisible();
	expect(reads).toBe(0);
});

test('dashboard and fulfilment layouts retain usable actions at desktop widths', async ({ page }, testInfo) => {
	await prepare(page);
	await page.goto('/#/home');
	await page.getByRole('button', { name: /待备货/ }).click();
	await expect(page).toHaveURL(/status=preparing/);
	await expect(page.getByRole('button', { name: '查询', exact: true })).toBeVisible();
	await expect(page.getByText('成交时的饼干', { exact: true })).toBeVisible();
	for (const width of [1280, 1920]) {
		await page.setViewportSize({ width, height: 960 });
		for (const [path, label] of [
			['/orders', 'orders'],
			['/delivery/tasks', 'delivery'],
			['/orders', 'order-detail'],
			['/home', 'home']
		]) {
			if (label === 'order-detail') await openOrder(page);
			else await page.goto(`/#${path}`);
			if (label === 'order-detail') await expect(page.getByRole('dialog', { name: '订单详情', exact: true })).toBeVisible();
			else await expect(page.locator('.management-page')).toBeVisible();
			await expect(page.locator('.el-skeleton')).toHaveCount(0);
			expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
			if (label === 'orders' || label === 'delivery') await expect(page.locator('.el-pagination')).toBeVisible();
			await page.screenshot({
				path: join(tmpdir(), `dorm-admin-b2-${label}-${width}-${testInfo.project.name}.png`),
				animations: 'disabled'
			});
		}
	}
});
