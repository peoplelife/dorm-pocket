import type { VNodeChild } from 'vue';
import { ElButton, ElDivider, ElTag, ElDescriptions, ElDescriptionsItem, ElEmpty, ElSkeleton } from 'element-plus';
import { BaseTable } from '@/components/base';
import type { TBaseTableConfig, TSearchSchema } from '@/components/base/BaseTable';

import type { IGetV1AdminPaymentsByIdRes as PaymentDetail } from '@/api';

import { formatDateTime } from '@/utils/time';
import type { IGetV1AdminPaymentsRes } from '@/api';

type PaymentSummary = IGetV1AdminPaymentsRes['list'][number];

function centsToYuan(value: number | null | undefined): string {
	if (value == null) return '';
	if (!Number.isSafeInteger(value)) return '—';
	const cents = BigInt(value);
	const absolute = cents < 0n ? -cents : cents;
	return `${cents < 0n ? '-' : ''}${absolute / 100n}.${String(absolute % 100n).padStart(2, '0')}`;
}

const paymentStates: Record<string, string> = {
	created: '待付款',
	processing: '处理中',
	succeeded: '支付成功',
	closed: '已关闭'
};
const refundStates: Record<string, string> = {
	pending_review: '待审核',
	approved: '已批准，待处理',
	processing: '处理中',
	succeeded: '退款已到账',
	rejected: '已拒绝',
	failed: '处理失败'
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

export const paymentFacts = (payment: PaymentSummary): [string, VNodeChild][] => [
	['支付记录编号', payment.id],
	['支付单号', payment.merchantPaymentNo],
	['订单编号', payment.orderId],
	['付款客户编号', payment.payerCustomerId],
	[
		'支付状态',
		<ElTag type={payment.status === 'succeeded' ? 'success' : payment.status === 'closed' ? 'info' : 'warning'}>
			{paymentStates[payment.status || ''] || payment.status || '—'}
		</ElTag>
	],
	[
		'资金来源',
		<ElTag type={payment.fundingSource === 'real' ? 'success' : 'info'}>
			{fundingSources[payment.fundingSource] || '来源待核实'}
		</ElTag>
	],
	['计入订单付款', payment.accepted ? '已计入' : '未计入'],
	['支付方式', paymentProviderName(payment.provider)],
	['支付类型', paymentSceneName(payment.scene)],
	['支付渠道流水号', payment.providerTransactionNo]
];

export const paymentAmountFacts = (payment: PaymentSummary): [string, VNodeChild][] => [
	['应付金额', formatMoney(payment.requestedAmountCents)],
	['确认收款金额', formatMoney(payment.receivedAmountCents)],
	['已退款金额', formatMoney(payment.refundedAmountCents)],
	['处理中退款金额', formatMoney(payment.inFlightRefundAmountCents)]
];

export const paymentTimeFacts = (payment: PaymentSummary): [string, VNodeChild][] => [
	['创建时间', formatTime(payment.createdAt)],
	['付款截止时间', formatTime(payment.expiresAt)],
	['确认收款时间', formatTime(payment.succeededAt)],
	['关闭时间', formatTime(payment.closedAt)],
	['更新时间', formatTime(payment.updatedAt)]
];

export const refundsConfig = (open: (id: string) => void, canRead: boolean): TBaseTableConfig => ({
	attrs: { emptyText: '暂无退款申请' },
	columns: [
		{ attrs: { prop: 'id', label: '退款申请编号', minWidth: 150 } },
		{
			attrs: {
				label: '退款状态',
				minWidth: 150,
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
		{ attrs: { label: '申请退款金额', minWidth: 130, render: ({ row }) => formatMoney(row.amountCents) } },
		...(canRead
			? [
					{
						attrs: {
							label: '详情',
							width: 90,
							render: ({ row }) => (
								<ElButton link type="primary" onClick={() => open(row.id)}>
									查看
								</ElButton>
							)
						}
					}
				]
			: [])
	]
});

interface DetailOptions {
	allowed: boolean;
	loading: boolean;
	canRefund: boolean;
	openRefund: (id: string) => void;
}

export function detailSchema(options: DetailOptions): TSearchSchema<PaymentDetail> {
	const visible = (data: PaymentDetail) => options.allowed && !options.loading && !!data.payment;
	return {
		formItems: [
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'header',
						type: 'custom',
						detailRender: (data) =>
							!options.allowed ? (
								<section>
									<ElEmpty description="暂无查看权限" />
								</section>
							) : options.loading ? (
								<section>
									<ElSkeleton animated rows={6} />
								</section>
							) : !data.payment ? (
								<section>
									<ElEmpty description="暂无数据" />
								</section>
							) : (
								data.payment && data.safetyNote && <p class="record-note">{data.safetyNote}</p>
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
						detailRender: (data) =>
							visible(data) && (
								<>
									<ElDivider>支付信息</ElDivider>
									<ElDescriptions border column={1} class="record-facts">
										{paymentFacts(data.payment).map(([label, value]) => (
											<ElDescriptionsItem key={label} label={label}>
												{value ?? '—'}
											</ElDescriptionsItem>
										))}
									</ElDescriptions>
									<ElDivider>金额信息</ElDivider>
									<ElDescriptions border column={1} class="record-facts">
										{paymentAmountFacts(data.payment).map(([label, value]) => (
											<ElDescriptionsItem key={label} label={label}>
												{value ?? '—'}
											</ElDescriptionsItem>
										))}
									</ElDescriptions>
									<ElDivider>时间信息</ElDivider>
									<ElDescriptions border column={1} class="record-facts">
										{paymentTimeFacts(data.payment).map(([label, value]) => (
											<ElDescriptionsItem key={label} label={label}>
												{value ?? '—'}
											</ElDescriptionsItem>
										))}
									</ElDescriptions>
								</>
							)
					}
				]
			},
			{
				col: { span: 24 },
				fields: [
					{
						prop: 'refundRequests',
						type: 'custom',
						detailRender: (data) =>
							visible(data) && (
								<>
									<ElDivider>关联退款申请</ElDivider>
									<BaseTable
										embedded
										rowKey="id"
										tableActions={[]}
										data={data.refundRequests}
										tableConfig={() => refundsConfig(options.openRefund, options.canRefund)}
									/>
								</>
							)
					}
				]
			}
		]
	};
}
