import type { VNodeChild } from 'vue';
import { ElAlert, ElDescriptions, ElDescriptionsItem, ElDivider, ElEmpty, ElSkeleton, ElTag } from 'element-plus';
import { BaseTable, type TBaseTableConfig, type TSearchSchema } from '@/components/base/BaseTable';

import { formatDateTime } from '@/utils/time';
import { publicImageUrl } from '@/utils/image';

import { orderPhases } from './search-schema';
import { deliveryPhases } from '../delivery/search-schema';
import './index.scss';
import type { IGetV1AdminOrdersByIdRes, IGetV1AdminOrdersByIdRes as OrderDetail } from '@/api';

type DeliveryFact = IGetV1AdminOrdersByIdRes['delivery'];

type OrderItem = IGetV1AdminOrdersByIdRes['items'][number];

type OrderPayment = IGetV1AdminOrdersByIdRes['payments'][number];

type OrderRefund = IGetV1AdminOrdersByIdRes['refunds'][number];

function centsToYuan(value: number | null | undefined): string {
	if (value == null) return '';
	if (!Number.isSafeInteger(value)) return '—';
	const cents = BigInt(value);
	const absolute = cents < 0n ? -cents : cents;
	return `${cents < 0n ? '-' : ''}${absolute / 100n}.${String(absolute % 100n).padStart(2, '0')}`;
}

type Facts = [string, VNodeChild][];
const money = (value: number) => `¥${centsToYuan(value)}`;
const inventoryStatusLabels: Record<string, string> = { reserved: '已占用', committed: '已扣减', released: '已释放' };
const paymentStatusLabels: Record<string, string> = {
	created: '待付款',
	processing: '处理中',
	succeeded: '支付成功',
	closed: '已关闭'
};
const refundStatusLabels: Record<string, string> = {
	pending_review: '待审核',
	approved: '已批准，待处理',
	processing: '处理中',
	succeeded: '退款已到账',
	rejected: '已拒绝',
	failed: '处理失败'
};
const paymentProviders: Record<string, string> = { wechat: '微信支付', alipay: '支付宝' };
const paymentScenes: Record<string, string> = {
	wechat_h5: '微信网页支付',
	wechat_app: '微信 App 支付',
	alipay_wap: '支付宝网页支付',
	alipay_app: '支付宝 App 支付'
};

function groupItems(items: OrderItem[]) {
	const groups = new Map<string, { id: string; nickname: string; items: OrderItem[] }>();
	for (const item of items) {
		if (!groups.has(item.selectedByCustomerId))
			groups.set(item.selectedByCustomerId, { id: item.selectedByCustomerId, nickname: item.selectedByNickname, items: [] });
		groups.get(item.selectedByCustomerId)!.items.push(item);
	}
	return [...groups.values()];
}

export const orderFacts = (order: OrderDetail): Facts => [
	['订单号', <strong>{order.orderNo}</strong>],
	['订单记录编号', order.id],
	['付款客户编号', order.payerCustomerId],
	['订单类型', order.type === 'group' ? '拼单订单' : '普通订单'],
	['关联拼单编号', order.groupId || '无'],
	[
		'订单状态',
		<ElTag type={order.lifecycleStatus === 'closed' ? 'info' : order.lifecycleStatus === 'completed' ? 'success' : 'warning'}>
			{order.lifecycleStatus
				? orderPhases.find(([value]) => value === order.lifecycleStatus)?.[1] || order.lifecycleStatus
				: '无配送任务'}
		</ElTag>
	],
	[
		'库存状态',
		<ElTag type="warning">
			{order.inventoryStatus ? inventoryStatusLabels[order.inventoryStatus] || order.inventoryStatus : '无配送任务'}
		</ElTag>
	],
	[
		'配送状态',
		<ElTag type={order.deliveryStatus === 'stopped' ? 'info' : order.deliveryStatus === 'delivered' ? 'success' : 'warning'}>
			{order.deliveryStatus
				? deliveryPhases.find(([value]) => value === order.deliveryStatus)?.[1] || order.deliveryStatus
				: '无配送任务'}
		</ElTag>
	],
	['商品数量', `${order.quantity} 件`],
	[
		'付款状态',
		order.paymentStatuses.length
			? order.paymentStatuses.map((status) => (
					<ElTag key={status} type={status === 'succeeded' ? 'success' : status === 'closed' ? 'info' : 'warning'}>
						{paymentStatusLabels[status] || status || '—'}
					</ElTag>
				))
			: '无记录'
	],
	[
		'退款状态',
		order.refundStatuses.length
			? order.refundStatuses.map((status) => (
					<ElTag
						key={status}
						type={
							status === 'succeeded' ? 'success' : status === 'failed' ? 'danger' : status === 'rejected' ? 'info' : 'warning'
						}
					>
						{refundStatusLabels[status] || status || '—'}
					</ElTag>
				))
			: '无记录'
	],
	...(order.closeReason ? ([['关闭原因', order.closeReason]] as Facts) : [])
];
export const deliveryFacts = (delivery: DeliveryFact): Facts => [
	['配送任务编号', delivery.id],
	[
		'配送状态',
		<ElTag type={delivery.status === 'stopped' ? 'info' : delivery.status === 'delivered' ? 'success' : 'warning'}>
			{delivery.status ? deliveryPhases.find(([value]) => value === delivery.status)?.[1] || delivery.status : '无配送任务'}
		</ElTag>
	],
	['配送联系人', delivery.courierName || '尚未开始'],
	['配送电话', delivery.courierPhone || '—'],
	['开始配送时间', formatDateTime(delivery.startedAt)],
	['实际送达时间', formatDateTime(delivery.deliveredAt)],
	['停止配送时间', formatDateTime(delivery.stoppedAt)]
];
export const timeFacts = (order: OrderDetail): Facts =>
	(
		[
			['下单时间', order.createdAt],
			['付款截止时间', order.paymentExpiresAt],
			['付款时间', order.paidAt],
			['订单完成时间', order.completedAt],
			['订单关闭时间', order.closedAt]
		] as [string, string | null][]
	).map(([label, time]) => [label, formatDateTime(time)]);
export const paymentFacts = (payment: OrderPayment): Facts => [
	['支付记录编号', payment.id],
	[
		'支付状态',
		<ElTag type={payment.status === 'succeeded' ? 'success' : payment.status === 'closed' ? 'info' : 'warning'}>
			{paymentStatusLabels[payment.status] || payment.status || '—'}
		</ElTag>
	],
	['支付方式', paymentProviders[payment.provider] || payment.provider],
	['支付类型', paymentScenes[payment.scene] || payment.scene],
	['应付金额', money(payment.requestedAmountCents)],
	['确认收款金额', payment.receivedAmountCents === null ? '尚未确认' : money(payment.receivedAmountCents)],
	['已退款金额', money(payment.refundedAmountCents)],
	['计入订单付款', payment.accepted ? '已计入' : '未计入'],
	['创建时间', formatDateTime(payment.createdAt)],
	['收款时间', formatDateTime(payment.succeededAt)],
	['关闭时间', formatDateTime(payment.closedAt)]
];
export const refundFacts = (refund: OrderRefund): Facts => [
	['退款申请编号', refund.id],
	[
		'退款状态',
		<ElTag
			type={
				refund.status === 'succeeded'
					? 'success'
					: refund.status === 'failed'
						? 'danger'
						: refund.status === 'rejected'
							? 'info'
							: 'warning'
			}
		>
			{refundStatusLabels[refund.status] || refund.status || '—'}
		</ElTag>
	],
	['原支付记录编号', refund.paymentId],
	['申请来源', refund.source === 'customer' ? '客户申请' : '系统退款'],
	['申请退款金额', money(refund.amountCents)],
	['申请时间', formatDateTime(refund.createdAt)]
];
export const itemTableConfig = (): TBaseTableConfig => ({
	columns: [
		{
			attrs: {
				label: '商品名称',
				minWidth: 180,
				render: ({ row: item }: { row: OrderItem }) => (
					<>
						{item.coverImageUrl && (
							<img class="management-image" alt={item.productName} src={publicImageUrl(item.coverImageUrl)} />
						)}
						<strong>{item.productName}</strong>
					</>
				)
			}
		},
		{ attrs: { prop: 'variantName', label: '规格名称', minWidth: 120 } },
		{ attrs: { prop: 'variantId', label: '规格编号', minWidth: 100 } },
		{ attrs: { prop: 'quantity', label: '数量', width: 80 } },
		{ attrs: { label: '商品单价', minWidth: 110, render: ({ row }: { row: OrderItem }) => money(row.unitPriceCents) } },
		{ attrs: { label: '优惠后单价', minWidth: 110, render: ({ row }: { row: OrderItem }) => money(row.payableUnitPriceCents) } },
		{ attrs: { label: '原价小计', minWidth: 110, render: ({ row }: { row: OrderItem }) => money(row.originalCents) } },
		{ attrs: { label: '优惠金额', minWidth: 110, render: ({ row }: { row: OrderItem }) => '− ' + money(row.discountCents) } },
		{ attrs: { label: '商品小计', minWidth: 110, render: ({ row }: { row: OrderItem }) => money(row.subtotalCents) } }
	]
});

export interface OrderDetailOptions {
	canRead: boolean;
	canPayments: boolean;
	canRefunds: boolean;
	loading: boolean;
}

export function detailSchema(options: OrderDetailOptions): TSearchSchema<OrderDetail> {
	const visible = (order: OrderDetail) => options.canRead && !options.loading && !!order.id;
	return {
		formItems: [
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'status',
						type: 'custom',
						detailRender: (order) => (
							<div class="management-record">
								{!options.canRead ? (
									<section>
										<ElEmpty description="暂无查看权限" />
									</section>
								) : options.loading ? (
									<section>
										<ElSkeleton rows={10} animated />
									</section>
								) : !order.id ? (
									<section>
										<ElEmpty description="暂无数据" />
									</section>
								) : null}
							</div>
						)
					}
				]
			},
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'orderFacts',
						type: 'custom',
						detailRender: (order) =>
							visible(order) && (
								<section class="mb-20">
									<ElDivider>订单信息</ElDivider>
									<ElDescriptions border column={1} class="record-facts">
										{orderFacts(order).map(([label, value]) => (
											<ElDescriptionsItem key={label} label={label}>
												{value ?? '—'}
											</ElDescriptionsItem>
										))}
									</ElDescriptions>
								</section>
							)
					}
				]
			},
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'shipping',
						type: 'custom',
						detailRender: (order) =>
							visible(order) && (
								<>
									<section class="mb-20">
										<ElDivider>收货信息</ElDivider>
										<ElDescriptions border column={1} class="record-facts">
											{[
												['收货人', order.deliveryAddress.recipientName],
												['联系电话', order.deliveryAddress.recipientPhone],
												['楼栋', order.deliveryAddress.buildingName],
												['房间', order.deliveryAddress.room || (order.contactVisible ? '未填写' : '已隐藏')],
												['订单备注', order.contactVisible ? order.customerNote || '未填写' : '已隐藏'],
												['预计送达开始时间', formatDateTime(order.etaStart)],
												['预计送达截止时间', formatDateTime(order.etaEnd)]
											].map(([label, value]) => (
												<ElDescriptionsItem key={label} label={label}>
													{value ?? '—'}
												</ElDescriptionsItem>
											))}
										</ElDescriptions>
										{!order.contactVisible && <ElTag type="info">部分联系信息已隐藏</ElTag>}
									</section>
									<section class="mb-20">
										<ElDivider>配送信息</ElDivider>
										{order.delivery ? (
											<ElDescriptions border column={1} class="record-facts">
												{deliveryFacts(order.delivery).map(([label, value]) => (
													<ElDescriptionsItem key={label} label={label}>
														{value ?? '—'}
													</ElDescriptionsItem>
												))}
											</ElDescriptions>
										) : (
											<p class="management-muted">尚无配送任务</p>
										)}
									</section>
								</>
							)
					}
				]
			},
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'items',
						type: 'custom',
						detailRender: (order) =>
							visible(order) && (
								<section class="mb-20">
									<ElDivider>商品明细</ElDivider>
									{groupItems(order.items).map((member) => (
										<section class="orders-member" key={member.id}>
											<ElDescriptions border column={1} class="record-facts">
												{[
													['选购人', member.nickname],
													['客户编号', member.id]
												].map(([label, value]) => (
													<ElDescriptionsItem key={label} label={label}>
														{value ?? '—'}
													</ElDescriptionsItem>
												))}
											</ElDescriptions>
											<BaseTable embedded rowKey="id" tableActions={[]} data={member.items} tableConfig={itemTableConfig} />
										</section>
									))}
									<ElDivider>金额信息</ElDivider>
									<ElDescriptions border column={1} class="record-facts">
										{[
											['商品总金额', money(order.money.itemsAmountCents)],
											['优惠金额', money(order.money.discountCents)],
											['配送费', money(order.money.deliveryFeeCents)],
											['应付金额', money(order.money.totalCents)]
										].map(([label, value]) => (
											<ElDescriptionsItem key={label} label={label}>
												{value ?? '—'}
											</ElDescriptionsItem>
										))}
									</ElDescriptions>
									{order.money.itemsAmountCents - order.money.discountCents + order.money.deliveryFeeCents !==
										order.money.totalCents && <ElAlert title="订单金额不一致，请核查原订单。" type="error" closable={false} />}
								</section>
							)
					}
				]
			},
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'times',
						type: 'custom',
						detailRender: (order) =>
							visible(order) && (
								<section class="mb-20">
									<ElDivider>订单时间</ElDivider>
									<ElDescriptions border column={1} class="record-facts">
										{timeFacts(order).map(([label, value]) => (
											<ElDescriptionsItem key={label} label={label}>
												{value ?? '—'}
											</ElDescriptionsItem>
										))}
									</ElDescriptions>
								</section>
							)
					}
				]
			},
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'payments',
						type: 'custom',
						detailRender: (order) =>
							visible(order) &&
							options.canPayments &&
							order.payments !== undefined && (
								<section class="mb-20">
									<ElDivider>付款记录</ElDivider>
									{order.payments.length === 0 ? (
										<p class="management-muted">暂无付款记录</p>
									) : (
										order.payments.map((payment) => (
											<section class="orders-member" key={payment.id}>
												<ElDescriptions border column={1} class="record-facts">
													{paymentFacts(payment).map(([label, value]) => (
														<ElDescriptionsItem key={label} label={label}>
															{value ?? '—'}
														</ElDescriptionsItem>
													))}
												</ElDescriptions>
											</section>
										))
									)}
								</section>
							)
					}
				]
			},
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'refunds',
						type: 'custom',
						detailRender: (order) =>
							visible(order) &&
							options.canRefunds &&
							order.refunds !== undefined && (
								<section class="mb-20">
									<ElDivider>退款记录</ElDivider>
									{order.refunds.length === 0 ? (
										<p class="management-muted">暂无退款申请</p>
									) : (
										order.refunds.map((refund) => (
											<section class="orders-member" key={refund.id}>
												<ElDescriptions border column={1} class="record-facts">
													{refundFacts(refund).map(([label, value]) => (
														<ElDescriptionsItem key={label} label={label}>
															{value ?? '—'}
														</ElDescriptionsItem>
													))}
												</ElDescriptions>
											</section>
										))
									)}
								</section>
							)
					}
				]
			}
		]
	};
}
