import { test, expect } from '../../../app/node_modules/@playwright/test/index.mjs';
import { join } from 'node:path';
import { tmpdir } from 'node:os';

const at = '2026-12-14T02:00:00Z';
const id = '9007199254740993';
const ok = (data) => ({ code: 0, success: true, data, message: '成功', traceId: 'backoffice-test' });
const pageOf = (list) => ({ list, pagination: { page: 1, pageSize: 20, total: list.length, totalPages: list.length ? 1 : 0 } });
const routes = [
	['/refunds', '/refunds/index', '退款申请'],
	['/refunds/detail', '/refunds/detail', '退款详情'],
	['/payments', '/payments/index', '支付记录'],
	['/customers', '/customers/index', '客户列表'],
	['/customers/detail', '/customers/detail', '客户详情'],
	['/groups', '/groups/index', '拼单监控'],
	['/groups/detail', '/groups/detail', '拼单详情'],
	['/operation-logs', '/operationLogs/index', '操作日志']
];
const permissions = [
	'finance:payment:read',
	'finance:payment:reconcile',
	'finance:refund:read',
	'finance:refund:review',
	'finance:refund:execute',
	'customer:read',
	'customer:status',
	'group:read',
	'system:operation-log:read'
];
const payment = {
	id,
	orderId: '41',
	payerCustomerId: '81',
	merchantPaymentNo: 'P-test',
	provider: 'wechat',
	scene: 'wechat_app',
	status: 'processing',
	requestedAmountCents: 1990,
	receivedAmountCents: null,
	accepted: false,
	refundedAmountCents: 0,
	inFlightRefundAmountCents: 0,
	fundingSource: 'unverified',
	providerTransactionNo: null,
	expiresAt: at,
	succeededAt: null,
	closedAt: null,
	createdAt: at,
	updatedAt: at
};
const customer = {
	id,
	username: null,
	nickname: '测试同学',
	phone: '138****8000',
	status: 'active',
	createdAt: at,
	updatedAt: at
};
const group = {
	id,
	ownerCustomerId: '81',
	status: 'completed',
	minMembers: 2,
	maxMembers: 6,
	memberCount: 2,
	orderId: '41',
	expiresAt: at,
	createdAt: at,
	updatedAt: at
};

async function prepare(page, override = async () => false, grants = permissions) {
	await page.addInitScript(() =>
		localStorage.setItem(
			'admin-template-user',
			JSON.stringify({
				token: 'backoffice-test-token',
				userInfo: { id: 1, username: 'owner', roleCodes: ['operations_manager'] }
			})
		)
	);
	await page.route('**/v1/**', async (route) => {
		const request = route.request();
		const url = new URL(request.url());
		const path = url.pathname.replace(/^\/api/, '');
		const json = (data) => route.fulfill({ json: data });
		if (await override({ route, request, url, path, json })) return;
		if (path === '/v1/me') return json(ok({ id: 1, username: 'owner', roleCodes: ['operations_manager'] }));
		if (path === '/v1/me/menus')
			return json(
				ok({
					list: [
						...routes.map(([path, component, name], index) => ({
							menuId: `page-${index}`,
							parentId: '-1',
							path,
							component,
							name,
							type: 'C',
							hidden: path.endsWith('/detail') ? 1 : 0,
							sort: index,
							isFull: 0
						})),
						...grants.map((buttonPermission, index) => ({
							menuId: `button-${index}`,
							parentId: '-1',
							type: 'B',
							buttonPermission
						}))
					]
				})
			);
		if (path === '/v1/admin/payments') return json(ok(pageOf([payment])));
		if (path === `/v1/admin/payments/${id}`)
			return json(ok({ payment, refundRequests: [], safetyNote: null, allowedActions: ['reconcile'] }));
		if (path === `/v1/admin/customers/${id}`) return json(ok({ customer, recentOrders: null, recentGroups: null }));
		if (path === '/v1/admin/customers') return json(ok(pageOf([customer])));
		if (path === '/v1/admin/refund-requests') return json(ok(pageOf([refund])));
		if (path === '/v1/admin/groups') return json(ok(pageOf([group])));
		if (path === '/v1/admin/operation-logs') return json(ok(pageOf([])));
		return json(ok(pageOf([])));
	});
}

test('customer details open in a right drawer without leaving the filtered list', async ({ page }) => {
	const relatedGroup = { ...group, ownerCustomerId: customer.id };
	const order = {
		id: group.orderId,
		orderNo: 'DP202612140041',
		payerCustomerId: customer.id,
		groupId: group.id,
		type: 'group',
		lifecycleStatus: 'completed',
		inventoryStatus: 'committed',
		deliveryStatus: 'delivered',
		paymentStatuses: ['succeeded'],
		refundStatuses: [],
		quantity: 1,
		totalCents: 1990,
		buildingName: '桂园 3 栋',
		createdAt: at,
		paymentExpiresAt: at,
		allowedActions: [],
		items: [
			{
				id: '1',
				selectedByCustomerId: customer.id,
				selectedByNickname: customer.nickname,
				variantId: '9',
				productName: '成交时的饼干',
				variantName: '原味 / 盒',
				coverImageUrl: null,
				quantity: 1,
				unitPriceCents: 1990,
				payableUnitPriceCents: 1990,
				originalCents: 1990,
				discountCents: 0,
				subtotalCents: 1990
			}
		],
		money: { itemsAmountCents: 1990, discountCents: 0, deliveryFeeCents: 0, totalCents: 1990 },
		deliveryAddress: { buildingName: '桂园 3 栋', room: null, recipientName: '林*', recipientPhone: '138****8000' },
		contactVisible: false,
		customerNote: null,
		etaStart: at,
		etaEnd: at,
		paidAt: at,
		completedAt: at,
		closedAt: null,
		closeReason: null,
		delivery: {
			id: '8',
			status: 'delivered',
			courierName: '配送员',
			courierPhone: '138****8888',
			startedAt: at,
			deliveredAt: at,
			stoppedAt: null
		},
		payments: [],
		refunds: []
	};
	await prepare(
		page,
		async ({ path, json }) => {
			if (path === `/v1/admin/customers/${id}`) {
				await json(
					ok({
						customer,
						recentOrders: [{ id: order.id, lifecycleStatus: order.lifecycleStatus, totalCents: order.totalCents, createdAt: at }],
						recentGroups: [{ id: relatedGroup.id, status: relatedGroup.status, createdAt: at }]
					})
				);
				return true;
			}
			if (path === `/v1/admin/groups/${relatedGroup.id}`) {
				await json(
					ok({
						group: relatedGroup,
						version: '1',
						shipping: null,
						members: [
							{
								id: '12',
								customerId: customer.id,
								nickname: customer.nickname,
								phone: customer.phone,
								joinedAt: at,
								leftAt: null
							}
						],
						items: [],
						membersTruncated: false,
						itemsTruncated: false
					})
				);
				return true;
			}
			if (path === `/v1/admin/orders/${order.id}`) {
				await json(ok(order));
				return true;
			}
			return false;
		},
		[...permissions.filter((permission) => permission !== 'customer:status'), 'orders:read']
	);
	await page.goto('/#/customers');
	await expect(page.getByRole('button', { name: '禁用', exact: true })).toHaveCount(0);
	await page.getByRole('textbox', { name: '客户关键词', exact: true }).fill('测试同学');
	await page.getByRole('button', { name: '查询', exact: true }).click();
	const listUrl = page.url();
	await page.getByRole('button', { name: '查看详情', exact: true }).click();
	await expect(page).toHaveURL(listUrl);
	const drawer = page.getByRole('dialog', { name: '客户详情', exact: true });
	await expect(drawer).toBeVisible();
	await expect(drawer).toHaveClass(/rtl/);
	await expect(drawer.getByText('138****8000', { exact: true })).toBeVisible();
	await drawer
		.locator('section')
		.filter({ has: page.getByText('最近拼单', { exact: true }) })
		.getByRole('button', { name: '查看', exact: true })
		.click();
	const groupDrawer = page.getByRole('dialog', { name: '拼单详情', exact: true });
	await expect(groupDrawer).toBeVisible();
	await expect(page).toHaveURL(listUrl);
	await groupDrawer.getByRole('button', { name: '关联订单', exact: true }).click();
	const orderDrawer = page.getByRole('dialog', { name: '订单详情', exact: true });
	await expect(orderDrawer).toBeVisible();
	await expect(orderDrawer.getByText(order.orderNo, { exact: true })).toBeVisible();
	await expect(orderDrawer.getByText('成交时的饼干', { exact: true })).toBeVisible();
	await expect(page).toHaveURL(listUrl);
	await orderDrawer.getByRole('button', { name: '关闭详情', exact: true }).click();
	await expect(orderDrawer).toBeHidden();
	await expect(groupDrawer).toBeVisible();
	await groupDrawer.getByRole('button', { name: '关闭', exact: true }).click();
	await expect(groupDrawer).toBeHidden();
	await expect(drawer).toBeVisible();
	await drawer.getByRole('button', { name: '关闭', exact: true }).click();
	await expect(drawer).toBeHidden();
	await expect(page).toHaveURL(listUrl);
	await expect(page.getByRole('textbox', { name: '客户关键词', exact: true })).toHaveValue('测试同学');
});

test('payment verification starts from the list and linked details stay read only', async ({ page }) => {
	let writes = 0;
	const refundData = () => ({
		request: refund,
		payment,
		orderLifecycleStatus: 'processing',
		delivery: { status: 'preparing', startedAt: null, deliveredAt: null, stoppedAt: null },
		transactions: [],
		allowedActions: ['approve', 'reject']
	});
	await prepare(page, async ({ route, path, request, json }) => {
		if (path === `/v1/admin/payments/${id}/reconcile` && request.method() === 'POST') {
			writes++;
			await route.abort('timedout');
			return true;
		}
		if (path === `/v1/admin/payments/${id}`) {
			await json(ok({ payment, refundRequests: [refund], safetyNote: null, allowedActions: ['reconcile'] }));
			return true;
		}
		if (path === `/v1/admin/refund-requests/${id}`) {
			await json(ok(refundData()));
			return true;
		}
		return false;
	});
	await page.goto('/#/payments');
	await expect(page.getByRole('button', { name: '查询', exact: true })).toBeVisible();
	const paymentUrl = page.url();
	await expect(page.locator('.el-table__body-wrapper').getByText('来源待核实', { exact: true }).first()).toBeVisible();
	await page.getByRole('button', { name: '核验原支付', exact: true }).click();
	await expect(page.locator('.el-message--error')).toHaveCount(1);
	await expect(page.locator('.record-drawer .el-alert--error')).toHaveCount(0);
	await expect(page.getByRole('button', { name: '核验原支付', exact: true })).toBeEnabled();
	expect(writes).toBe(1);
	await page.getByRole('button', { name: '查看记录', exact: true }).click();
	const paymentDrawer = page.getByRole('dialog', { name: '支付明细', exact: true });
	await expect(paymentDrawer).toBeVisible();
	await expect(paymentDrawer.getByRole('button', { name: '刷新事实', exact: true })).toHaveCount(0);
	await expect(paymentDrawer.getByRole('button', { name: '核验原支付', exact: true })).toHaveCount(0);
	expect(writes).toBe(1);
	await paymentDrawer.getByRole('button', { name: '查看', exact: true }).click();
	const refundDrawer = page.getByRole('dialog', { name: '退款详情', exact: true });
	await expect(refundDrawer).toBeVisible();
	await expect(page).toHaveURL(paymentUrl);
	await expect(refundDrawer.getByRole('button', { name: /同意退款|拒绝退款|处理或查询原退款/ })).toHaveCount(0);
	await expect(paymentDrawer).toBeVisible();
	await expect(page).toHaveURL(paymentUrl);
	expect(writes).toBe(1);
	await refundDrawer.getByRole('button', { name: '关闭', exact: true }).click();
	await expect(refundDrawer).toBeHidden();
	await expect(paymentDrawer).toBeVisible();
	await expect(page).toHaveURL(paymentUrl);
});

test('customer disable requires a reason and preserves the string identity and saved version', async ({ page }) => {
	const writes = [];
	let current = customer;
	await prepare(page, async ({ path, request, json }) => {
		if (path === `/v1/admin/customers/${id}/status`) {
			const body = request.postDataJSON();
			writes.push(body);
			current = { ...current, status: body.status, updatedAt: '2026-12-17T02:00:00Z' };
			await json(ok({ customer: current, recentOrders: null, recentGroups: null }));
			return true;
		}
		if (path === '/v1/admin/customers') {
			await json(ok(pageOf([current])));
			return true;
		}
		if (path === `/v1/admin/customers/${id}`) {
			await json(ok({ customer: current, recentOrders: null, recentGroups: null }));
			return true;
		}
		return false;
	});
	await page.goto('/#/customers');
	const listUrl = page.url();
	const status = page.locator('.el-table__body-wrapper');
	await expect(status.getByText('已启用', { exact: true })).toBeVisible();
	await page.getByRole('button', { name: '禁用', exact: true }).click();
	const disable = page.getByRole('dialog', { name: '禁用客户', exact: true });
	await expect(disable).toBeVisible();
	await expect(disable.locator('.el-message-box')).toBeVisible();
	await expect(page.getByRole('dialog', { name: '客户详情', exact: true })).toHaveCount(0);
	await expect(status.getByText('已启用', { exact: true })).toBeVisible();
	await disable.getByRole('button', { name: '取消', exact: true }).click();
	await expect(disable).toBeHidden();
	await expect(status.getByText('已启用', { exact: true })).toBeVisible();
	expect(writes).toHaveLength(0);
	await page.getByRole('button', { name: '禁用', exact: true }).click();
	await disable.getByRole('button', { name: '确认禁用', exact: true }).click();
	await expect(disable.getByText('请填写处理原因', { exact: true })).toBeVisible();
	expect(writes).toHaveLength(0);
	await disable.getByPlaceholder('填写处理原因（必填）').fill('核实异常账户');
	await disable.getByRole('button', { name: '确认禁用', exact: true }).click();
	await expect(disable).toBeHidden();
	await expect(status.getByText('已禁用', { exact: true })).toBeVisible();
	expect(writes).toEqual([{ status: 'disabled', reason: '核实异常账户', expectedUpdatedAt: at }]);
	await page.getByRole('button', { name: '启用', exact: true }).click();
	const enable = page.getByRole('dialog', { name: '启用客户', exact: true });
	await enable.getByPlaceholder('填写处理原因（必填）').fill('账户已核实');
	await enable.getByRole('button', { name: '确认启用', exact: true }).click();
	await expect(enable).toBeHidden();
	await expect(status.getByText('已启用', { exact: true })).toBeVisible();
	expect(writes[1]).toEqual({ status: 'active', reason: '账户已核实', expectedUpdatedAt: '2026-12-17T02:00:00Z' });
	await expect(page).toHaveURL(listUrl);
	await page.getByRole('button', { name: '查看详情', exact: true }).click();
	await expect(
		page.getByRole('dialog', { name: '客户详情', exact: true }).getByText('138****8000', { exact: true })
	).toBeVisible();
	await expect(
		page.getByRole('dialog', { name: '客户详情', exact: true }).getByRole('button', { name: /^(禁用|启用|刷新事实)$/ })
	).toHaveCount(0);
	await expect(page.getByText('无订单查看权限', { exact: true })).toBeVisible();
});

test('audit filters send the same action, object and trace references without write controls', async ({ page }) => {
	let query;
	const log = {
		id: '51',
		actorRef: 'admin:1',
		actorName: 'owner',
		action: 'inventory.adjust',
		objectType: 'variant',
		objectId: id,
		summary: '补货增加10件',
		result: 'success',
		failureCategory: null,
		traceId: 'stock-investigation',
		createdAt: at
	};
	await prepare(page, async ({ path, url, json }) => {
		if (path === '/v1/admin/operation-logs') {
			query = url.searchParams;
			await json(ok(pageOf([log])));
			return true;
		}
		if (path === `/v1/admin/operation-logs/${log.id}`) {
			await json(ok(log));
			return true;
		}
		return false;
	});
	await page.goto('/#/operation-logs');
	await page
		.locator('.el-select')
		.filter({ has: page.getByRole('combobox', { name: '操作类型', exact: true }) })
		.click();
	await page.getByRole('option', { name: '调整库存', exact: true }).click();
	await page.getByRole('textbox', { name: '对象编号', exact: true }).fill(id);
	await page.getByRole('textbox', { name: '请求追踪编号', exact: true }).fill('stock-investigation');
	await page.getByRole('button', { name: '查询', exact: true }).click();
	await expect.poll(() => query?.get('action')).toBe('inventory.adjust');
	expect(query.get('objectId')).toBe(id);
	expect(query.get('traceId')).toBe('stock-investigation');
	await expect(page.getByRole('button', { name: /删除|新增|编辑/ })).toHaveCount(0);
	const listUrl = page.url();
	await page.getByRole('button', { name: '查看记录', exact: true }).click();
	const drawer = page.getByRole('dialog', { name: '操作详情', exact: true });
	await expect(drawer).toBeVisible();
	await expect(drawer.getByText(log.traceId, { exact: true })).toBeVisible();
	await expect(page).toHaveURL(listUrl);
	await drawer.getByRole('button', { name: '关闭', exact: true }).click();
	await expect(drawer).toBeHidden();
});

const refund = {
	id,
	orderId: '41',
	paymentId: id,
	customerId: '81',
	requestedByCustomerId: '81',
	source: 'customer',
	reason: '商品有误',
	amountCents: 1990,
	refundedAmountCents: 0,
	status: 'pending_review',
	reviewNote: null,
	handledBy: null,
	reviewedAt: null,
	createdAt: at,
	updatedAt: at
};

test('refund review requires a rejection reason and submits explicit fulfilment intent', async ({ page }, testInfo) => {
	let body;
	let current = refund;
	await prepare(page, async ({ path, request, json }) => {
		const data = () => ({
			request: current,
			payment,
			orderLifecycleStatus: 'processing',
			delivery: { status: 'preparing', startedAt: null, deliveredAt: null, stoppedAt: null },
			transactions: [],
			allowedActions: current.status === 'pending_review' ? ['approve', 'reject'] : []
		});
		if (path === `/v1/admin/refund-requests/${id}/review`) {
			body = request.postDataJSON();
			current = { ...refund, status: 'rejected', reviewNote: body.note };
			await json(ok(data()));
			return true;
		}
		if (path === `/v1/admin/refund-requests/${id}`) {
			await json(ok(data()));
			return true;
		}
		return false;
	});
	await page.goto('/#/refunds');
	await page.getByRole('button', { name: '查看详情', exact: true }).click();
	const details = page.getByRole('dialog', { name: '退款详情', exact: true });
	await expect(details.getByText('商品有误', { exact: true })).toBeVisible();
	await expect(details.getByRole('button', { name: /同意退款|拒绝退款|处理或查询原退款/ })).toHaveCount(0);
	await page.setViewportSize({ width: 1280, height: 900 });
	await page.screenshot({ path: join(tmpdir(), `dorm-admin-refund-1280-${testInfo.project.name}.png`), fullPage: true });
	await details.getByRole('button', { name: '关闭', exact: true }).click();
	await expect(details).toBeHidden();
	await page.getByRole('button', { name: '拒绝退款', exact: true }).click();
	await expect(page.getByRole('button', { name: '确认拒绝', exact: true })).toBeDisabled();
	await page.getByRole('textbox', { name: '审核意见' }).fill('已与客户核实无需退款');
	await page.getByRole('button', { name: '确认拒绝', exact: true }).click();
	expect(body).toEqual({ decision: 'reject', note: '已与客户核实无需退款', stopFulfilment: false });
	await expect(page.getByRole('dialog', { name: '拒绝退款', exact: true })).toBeHidden();
	await page.getByRole('button', { name: '查看详情', exact: true }).click();
	await expect(details).toBeVisible();
	await expect(details.getByText('已拒绝', { exact: true })).toBeVisible();
});

test('a confirmed refund review cannot become a second command when refresh fails', async ({ page }) => {
	let writes = 0;
	await prepare(page, async ({ path, request, json, route }) => {
		const data = {
			request: refund,
			payment,
			orderLifecycleStatus: 'processing',
			delivery: null,
			transactions: [],
			allowedActions: ['approve', 'reject']
		};
		if (path === `/v1/admin/refund-requests/${id}/review` && request.method() === 'POST') {
			writes++;
			await json(ok({ ...data, request: { ...refund, status: 'approved' }, allowedActions: [] }));
			return true;
		}
		if (path === `/v1/admin/refund-requests/${id}`) {
			if (writes) await route.fulfill({ status: 503, json: { code: 180101, success: false, message: '读取暂不可用' } });
			else await json(ok(data));
			return true;
		}
		return false;
	});
	await page.goto('/#/refunds');
	await page.getByRole('button', { name: '同意退款', exact: true }).click();
	await page.getByRole('button', { name: '确认同意', exact: true }).click();
	await expect(page.getByRole('dialog', { name: '同意退款', exact: true })).toBeHidden();
	await expect(page.locator('.el-message--error')).toHaveCount(1);
	await expect(page.locator('.management-page .el-alert--error')).toHaveCount(0);
	expect(writes).toBe(1);
});

test('group monitoring stays read only and cannot expose invitation or full shipping without permission', async ({ page }) => {
	await prepare(page, async ({ path, json }) => {
		if (path === `/v1/admin/groups/${id}`) {
			await json(
				ok({
					group: {
						id,
						ownerCustomerId: '81',
						status: 'completed',
						minMembers: 2,
						maxMembers: 6,
						memberCount: 2,
						orderId: '41',
						expiresAt: at,
						createdAt: at,
						updatedAt: at
					},
					version: '1',
					shipping: null,
					members: [{ id: '12', customerId: '81', nickname: '测试同学', phone: '138****8000', joinedAt: at, leftAt: null }],
					items: [],
					membersTruncated: false,
					itemsTruncated: false
				})
			);
			return true;
		}
		return false;
	});
	await page.goto('/#/groups');
	await page.getByRole('button', { name: '查看详情', exact: true }).click();
	await expect(page.getByRole('dialog', { name: '拼单详情', exact: true }).getByText('已付款', { exact: true })).toBeVisible();
	await expect(page.getByText('无完整收货信息查看权限', { exact: true })).toBeVisible();
	await expect(page.getByText('邀请码', { exact: true })).toHaveCount(0);
	await expect(page.getByRole('button', { name: /代选|强制|取消拼单|删除/ })).toHaveCount(0);
});
