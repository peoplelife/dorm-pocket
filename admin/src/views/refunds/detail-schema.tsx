import type { VNodeChild } from 'vue';
import { ElButton, ElDivider, ElTag, ElDescriptions, ElDescriptionsItem, ElEmpty, ElSkeleton } from 'element-plus';
import { BaseTable, type TBaseTableConfig, type TSearchSchema } from '@/components/base/BaseTable';

import { formatDateTime } from '@/utils/time';
import type { IGetV1AdminRefundRequestsByIdRes as RefundDetail } from '@/api';

function centsToYuan(value: number | null | undefined): string {
	if (value == null) return '';
	if (!Number.isSafeInteger(value)) return '—';
	const cents = BigInt(value);
	const absolute = cents < 0n ? -cents : cents;
	return `${cents < 0n ? '-' : ''}${absolute / 100n}.${String(absolute % 100n).padStart(2, '0')}`;
}

const refundStates: Record<string, string> = {
	pending_review: '待审核',
	approved: '已批准，待处理',
	processing: '处理中',
	succeeded: '退款已到账',
	rejected: '已拒绝',
	failed: '处理失败',
	created: '已创建'
};
const orderStates: Record<string, string> = {
	pending_payment: '待付款',
	processing: '处理中',
	completed: '已完成',
	closed: '已关闭'
};
const deliveryStates: Record<string, string> = {
	preparing: '待备货',
	delivering: '配送中',
	delivered: '已送达',
	stopped: '已停止'
};
const paymentStates: Record<string, string> = {
	created: '待付款',
	processing: '处理中',
	succeeded: '支付成功',
	closed: '已关闭'
};
const fundingSources: Record<string, string> = { real: '真实渠道', simulated: '模拟资金', unverified: '来源待核实' };
const paymentProviders: Record<string, string> = { wechat: '微信支付', alipay: '支付宝' };
const paymentProviderName = (value: string) => paymentProviders[value] || value;
const paymentScenes: Record<string, string> = {
	wechat_h5: '微信网页支付',
	wechat_app: '微信 App 支付',
	alipay_wap: '支付宝网页支付',
	alipay_app: '支付宝 App 支付'
};
const paymentSceneName = (value: string) => paymentScenes[value] || value;
const formatMoney = (value: number | null | undefined) => (value == null ? '—' : `¥${centsToYuan(value)}`);
const formatTime = (value: string | null | undefined) => (value ? formatDateTime(value) : '—');

const refundOperatorName = (value: string | null | undefined) => {
	if (!value) return '—';
	if (/^admin:[1-9][0-9]*$/.test(value)) return `后台人员（账号编号：${value.slice(6)}）`;
	if (value === 'system' || value === 'system:refund-reconciliation') return '系统自动处理';
	if (value === 'system:legacy') return '历史记录（来源未记录）';
	return value;
};

export const refundFacts = (detail: RefundDetail): [string, VNodeChild][] => [
	['退款申请编号', detail.request.id],
	[
		'退款状态',
		<ElTag
			type={
				detail.request.status === 'succeeded'
					? 'success'
					: detail.request.status === 'failed'
						? 'danger'
						: detail.request.status === 'rejected'
							? 'info'
							: 'warning'
			}
		>
			{refundStates[detail.request.status || ''] || detail.request.status || '—'}
		</ElTag>
	],
	['申请来源', { customer: '客户申请', system: '系统退款' }[detail.request.source] || detail.request.source],
	['付款客户编号', detail.request.customerId],
	['申请客户编号', detail.request.requestedByCustomerId],
	['申请退款金额', formatMoney(detail.request.amountCents)],
	['已退款金额', formatMoney(detail.request.refundedAmountCents)],
	['申请原因', detail.request.reason],
	['申请时间', formatTime(detail.request.createdAt)],
	['更新时间', formatTime(detail.request.updatedAt)]
];

export const reviewFacts = (detail: RefundDetail): [string, VNodeChild][] => [
	['审核意见', detail.request.reviewNote],
	['审核人', refundOperatorName(detail.request.handledBy)],
	['审核时间', formatTime(detail.request.reviewedAt)]
];

export const orderFacts = (detail: RefundDetail): [string, VNodeChild][] => [
	['订单编号', detail.request.orderId],
	[
		'订单状态',
		<ElTag
			type={
				detail.orderLifecycleStatus === 'completed' ? 'success' : detail.orderLifecycleStatus === 'closed' ? 'info' : 'warning'
			}
		>
			{orderStates[detail.orderLifecycleStatus || ''] || detail.orderLifecycleStatus || '—'}
		</ElTag>
	],
	[
		'配送状态',
		<ElTag
			type={detail.delivery?.status === 'delivered' ? 'success' : detail.delivery?.status === 'stopped' ? 'info' : 'warning'}
		>
			{deliveryStates[detail.delivery?.status || ''] || detail.delivery?.status || '—'}
		</ElTag>
	],
	['开始配送时间', formatTime(detail.delivery?.startedAt)],
	['送达时间', formatTime(detail.delivery?.deliveredAt)],
	['停止配送时间', formatTime(detail.delivery?.stoppedAt)]
];

export const paymentFacts = (detail: RefundDetail): [string, VNodeChild][] => [
	['支付记录编号', detail.payment.id],
	['支付单号', detail.payment.merchantPaymentNo],
	[
		'支付状态',
		<ElTag type={detail.payment.status === 'succeeded' ? 'success' : detail.payment.status === 'closed' ? 'info' : 'warning'}>
			{paymentStates[detail.payment.status || ''] || detail.payment.status || '—'}
		</ElTag>
	],
	['支付方式', paymentProviderName(detail.payment.provider)],
	['支付类型', paymentSceneName(detail.payment.scene)],
	[
		'资金来源',
		<ElTag type={detail.payment.fundingSource === 'real' ? 'success' : 'info'}>
			{fundingSources[detail.payment.fundingSource] || '来源待核实'}
		</ElTag>
	],
	['确认收款金额', formatMoney(detail.payment.receivedAmountCents)],
	['处理中退款金额', formatMoney(detail.payment.inFlightRefundAmountCents)]
];

export const transactionsConfig: TBaseTableConfig = {
	attrs: { emptyText: '暂无退款记录' },
	columns: [
		{ attrs: { prop: 'merchantRefundNo', label: '退款单号', minWidth: 190 } },
		{ attrs: { prop: 'providerRefundNo', label: '退款渠道流水号', minWidth: 160 } },
		{ attrs: { label: '首次发起人', minWidth: 210, render: ({ row }) => refundOperatorName(row.initiatedBy) } },
		{ attrs: { label: '退款金额', width: 110, render: ({ row }) => formatMoney(row.amountCents) } },
		{
			attrs: {
				label: '退款状态',
				minWidth: 130,
				render: ({ row }) => (
					<ElTag
						type={
							row.status === 'succeeded'
								? 'success'
								: row.status === 'failed'
									? 'danger'
									: row.status === 'rejected'
										? 'info'
										: 'warning'
						}
					>
						{refundStates[row.status || ''] || row.status || '—'}
					</ElTag>
				)
			}
		},
		{ attrs: { prop: 'failureCode', label: '退款失败代码', minWidth: 130 } },
		{ attrs: { label: '更新时间', minWidth: 180, render: ({ row }) => formatTime(row.updatedAt) } }
	]
};

export interface RefundDetailOptions {
	allowed: boolean;
	canOrder: boolean;
	loading: boolean;
	onOrder: (id: string) => void | Promise<void>;
}

export function detailSchema(options: RefundDetailOptions): TSearchSchema<RefundDetail> {
	const visible = (detail: RefundDetail) => options.allowed && !options.loading && !!detail.request;
	return {
		formItems: [
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'request',
						type: 'custom',
						detailRender: (detail) =>
							!options.allowed ? (
								<section>
									<ElEmpty description="暂无查看权限" />
								</section>
							) : options.loading ? (
								<section>
									<ElSkeleton animated rows={6} />
								</section>
							) : !detail.request ? (
								<section>
									<ElEmpty description="暂无数据" />
								</section>
							) : (
								detail.request && (
									<section class="mb-20">
										<ElDivider>申请信息</ElDivider>
										<ElDescriptions border column={1} class="record-facts">
											{refundFacts(detail).map(([label, value]) => (
												<ElDescriptionsItem key={label} label={label}>
													{value ?? '—'}
												</ElDescriptionsItem>
											))}
										</ElDescriptions>
										<ElDivider>审核信息</ElDivider>
										<ElDescriptions border column={1} class="record-facts">
											{reviewFacts(detail).map(([label, value]) => (
												<ElDescriptionsItem key={label} label={label}>
													{value ?? '—'}
												</ElDescriptionsItem>
											))}
										</ElDescriptions>
										<ElDivider>关联订单</ElDivider>
										<div class="management-actions">
											{options.canOrder && (
												<ElButton onClick={() => options.onOrder(detail.request.orderId)}>查看订单详情</ElButton>
											)}
										</div>
										<ElDescriptions border column={1} class="record-facts">
											{orderFacts(detail).map(([label, value]) => (
												<ElDescriptionsItem key={label} label={label}>
													{value ?? '—'}
												</ElDescriptionsItem>
											))}
										</ElDescriptions>
									</section>
								)
							)
					}
				]
			},
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'payment',
						type: 'custom',
						detailRender: (detail) =>
							visible(detail) && (
								<section class="mb-20">
									<ElDivider>原付款</ElDivider>
									<ElDescriptions border column={1} class="record-facts">
										{paymentFacts(detail).map(([label, value]) => (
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
						prop: 'transactions',
						type: 'custom',
						detailRender: (detail) =>
							visible(detail) && (
								<section class="mb-20">
									<ElDivider>退款记录</ElDivider>
									<BaseTable
										embedded
										rowKey="id"
										tableActions={[]}
										data={detail.transactions}
										tableConfig={() => transactionsConfig}
									/>
								</section>
							)
					}
				]
			}
		]
	};
}
