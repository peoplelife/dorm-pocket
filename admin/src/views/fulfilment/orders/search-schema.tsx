import type { TSearchSchema } from '@/components/base/BaseTable';

import { deliveryPhases } from '../delivery/search-schema';
function queryText(value: unknown) {
	return typeof value === 'string' ? value : '';
}

export const orderPhases = [
	['pending_payment', '待付款'],
	['processing', '处理中'],
	['completed', '已完成'],
	['closed', '已关闭']
];
const paymentPhases = [
	['none', '无付款记录'],
	['created', '支付已创建'],
	['processing', '支付处理中'],
	['succeeded', '支付成功'],
	['closed', '支付已关闭']
];
const refundPhases = [
	['none', '无退款记录'],
	['pending_review', '待审核'],
	['approved', '已批准'],
	['processing', '退款处理中'],
	['succeeded', '退款成功'],
	['rejected', '已驳回'],
	['failed', '退款失败']
];

export const searchSchema = (values: Record<string, unknown> = {}): TSearchSchema => ({
	attrs: { labelPosition: 'top' },
	formItems: [
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '订单号' },
			fields: [
				{
					prop: 'orderNo',
					type: 'input',
					defaultValue: queryText(values.orderNo),
					attrs: { 'aria-label': '订单号', placeholder: '订单号', maxlength: 40, clearable: true }
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '付款客户编号' },
			fields: [
				{
					prop: 'payerCustomerId',
					type: 'input',
					defaultValue: queryText(values.payerCustomerId),
					attrs: { 'aria-label': '付款客户编号', placeholder: '输入付款客户编号', clearable: true }
				}
			]
		},
		{
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label: '订单类型' },
			fields: [
				{
					prop: 'type',
					type: 'select',
					defaultValue: queryText(values.type),
					attrs: {
						'aria-label': '订单类型',
						placeholder: '订单类型',
						clearable: true,
						options: [
							{ value: '', label: '全部订单类型' },
							{ value: 'single', label: '普通订单' },
							{ value: 'group', label: '拼单订单' }
						]
					}
				}
			]
		},
		...(
			[
				['lifecycleStatus', '订单状态', orderPhases],
				['deliveryStatus', '配送状态', [['none', '无配送任务'], ...deliveryPhases]],
				['paymentStatus', '付款状态', paymentPhases],
				['refundStatus', '退款状态', refundPhases]
			] as [string, string, string[][]][]
		).map(([prop, label, options]) => ({
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label },
			fields: [
				{
					prop,
					type: 'select' as const,
					defaultValue: queryText(values[prop]),
					attrs: {
						'aria-label': label,
						placeholder: label,
						clearable: true,
						options: [
							{ value: '', label: `全部${label}` },
							...options.map(([value, optionLabel]) => ({ value, label: optionLabel }))
						]
					}
				}
			]
		})),
		...(
			[
				['createdFrom', '创建起始时间'],
				['createdTo', '创建结束时间']
			] as const
		).map(([prop, label]) => ({
			col: { xs: 24, sm: 12, lg: 6 },
			attrs: { label },
			fields: [
				{
					prop,
					type: 'date' as const,
					defaultValue: queryText(values[prop]),
					attrs: { 'aria-label': label, type: 'datetime', valueFormat: 'YYYY-MM-DDTHH:mm' }
				}
			]
		}))
	]
});
